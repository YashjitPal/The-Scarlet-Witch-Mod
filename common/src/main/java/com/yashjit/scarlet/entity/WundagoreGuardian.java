package com.yashjit.scarlet.entity;

import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.crown.CrownStyle;
import com.yashjit.scarlet.world.WundagoreWatch;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class WundagoreGuardian extends PathfinderMob {
    public static final int GUARD_RADIUS = 21;
    public static final int RELEASE_TICK = 30;
    public static final int THROW_TICKS = 43;
    private static final EntityDataAccessor<Long> THROW_START = SynchedEntityData.defineId(
            WundagoreGuardian.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> BOWING = SynchedEntityData.defineId(
            WundagoreGuardian.class, EntityDataSerializers.BOOLEAN);
    private float previousBow, bow;
    private static final double POST_TOLERANCE = 1.75;

    public WundagoreGuardian(EntityType<? extends WundagoreGuardian> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 72).add(Attributes.ARMOR, 10)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, GUARD_RADIUS);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(THROW_START, -1L);
        data.define(BOWING, false);
    }

    public boolean isBowing() { return entityData.get(BOWING); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            previousBow = bow;
            bow = Math.clamp(bow + (isBowing() ? 1F / 18 : -1F / 14), 0, 1);
        }
    }

    public float bowAmount(float partialTick) {
        float t = previousBow + (bow - previousBow) * partialTick;
        return t * t * (3 - 2 * t);
    }

    public float throwAge(float partialTick) {
        long start = entityData.get(THROW_START);
        return start < 0 ? -1 : level().getGameTime() - start + partialTick;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ThrowChaosBall());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.12, false));
        goalSelector.addGoal(3, new BowAtThrone());
        goalSelector.addGoal(4, new ReturnToPost());
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 12));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return target instanceof Player player && !player.isCreative() && !player.isSpectator()
                && level().getDifficulty() != Difficulty.PEACEFUL && CrownItem.wornStyle(player) != CrownStyle.WITCH
                && isWithinHome() && isWithinHome(player.blockPosition()) && super.canAttack(player);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        return target instanceof Player player && canAttack(player) && super.doHurtTarget(level, player);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (!hasHome()) setHomeTo(blockPosition(), GUARD_RADIUS);
        super.customServerAiStep(level);
    }

    @Override
    public boolean canBeLeashed() { return false; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.IRON_GOLEM_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }

    private final class BowAtThrone extends Goal {
        private @Nullable BlockPos post;
        private @Nullable AABB throne;
        private @Nullable Player wanda;

        BowAtThrone() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        private boolean seesWanda(Player player) {
            return throne != null && throne.contains(player.position()) && player.onGround() && player.isAlive()
                    && !player.isSpectator() && CrownItem.wornStyle(player) == CrownStyle.WITCH
                    && getSensing().hasLineOfSight(player);
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || !hasHome() || !getHomePosition().closerToCenterThan(position(), POST_TOLERANCE)) return false;
            if (!getHomePosition().equals(post)) {
                post = getHomePosition();
                throne = WundagoreWatch.throneForPost((ServerLevel) level(), post);
            }
            if (throne == null) return false;
            for (var player : level().players()) {
                if (seesWanda(player)) {
                    wanda = player;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return wanda != null && wanda.level() == level() && getTarget() == null && seesWanda(wanda)
                    && getHomePosition().closerToCenterThan(position(), POST_TOLERANCE);
        }

        @Override
        public void start() {
            getNavigation().stop();
            entityData.set(BOWING, true);
        }

        @Override
        public void tick() {
            if (wanda == null) return;
            lookAt(wanda, 22, 18);
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
        }

        @Override
        public void stop() {
            entityData.set(BOWING, false);
            wanda = null;
        }
    }

    private final class ThrowChaosBall extends Goal {
        private long readyAt;
        private boolean released;

        ThrowChaosBall() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            var target = getTarget();
            return target != null && canAttack(target) && distanceToSqr(target) >= 25
                    && distanceToSqr(target) <= GUARD_RADIUS * GUARD_RADIUS && getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() { getNavigation().stop(); }

        @Override
        public void tick() {
            var target = getTarget();
            if (target == null || !canUse()) return;
            lookAt(target, 35, 30);
            setYBodyRot(getYRot());
            long now = level().getGameTime();
            float age = throwAge(0);
            if (age < 0 && now >= readyAt) {
                entityData.set(THROW_START, now);
                released = false;
                playSound(SoundEvents.BEACON_POWER_SELECT, 0.65F, 0.75F);
            } else if (age >= THROW_TICKS) {
                entityData.set(THROW_START, -1L);
            } else if (age >= RELEASE_TICK && !released) {
                released = true;
                readyAt = now + 44 + random.nextInt(18);
                Vec3 forward = Vec3.directionFromRotation(0, getYRot());
                // The core between the open palms at full extension, scaled from model pixels to blocks.
                Vec3 core = position().add(0, 2.54, 0).add(forward.scale(1.885));
                var clearance = level().clip(new ClipContext(getEyePosition(), core, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, WundagoreGuardian.this));
                if (clearance.getType() == HitResult.Type.MISS) {
                    ChaosBolt.fire(WundagoreGuardian.this, core, target.getBoundingBox().getCenter().subtract(core));
                    playSound(SoundEvents.WIND_CHARGE_THROW, 0.95F, 0.72F);
                }
            }
        }

        @Override
        public void stop() {
            entityData.set(THROW_START, -1L);
        }
    }

    private final class ReturnToPost extends Goal {
        private int repath;

        ReturnToPost() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            return hasHome() && getTarget() == null && !getHomePosition().closerToCenterThan(position(), POST_TOLERANCE);
        }

        @Override
        public void start() { repath = 0; }

        @Override
        public void tick() {
            if (--repath <= 0) {
                var post = getHomePosition();
                getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0, 0.92);
                repath = adjustedTickDelay(15);
            }
        }

        @Override
        public void stop() { getNavigation().stop(); }
    }
}
