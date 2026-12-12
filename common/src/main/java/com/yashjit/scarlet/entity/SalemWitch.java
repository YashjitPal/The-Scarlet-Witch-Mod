package com.yashjit.scarlet.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** The type fixes the member's identity; the saved coven identifies her travelling party. */
public final class SalemWitch extends Monster {
    public enum Member {
        VERTIGO, COYOTE, CROW, FOX, OWL, RAT, SNAKE;
        public final String id = name().toLowerCase(Locale.ROOT);
    }

    public final Member member;
    private UUID coven;

    public SalemWitch(EntityType<? extends SalemWitch> type, Level level, Member member) {
        super(type, level);
        this.member = member;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 28);
    }

    public UUID coven() { return coven; }
    void join(UUID group) { coven = group; }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (coven != null) out.store("SalemCoven", UUIDUtil.CODEC, coven);
    }

    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        coven = in.read("SalemCoven", UUIDUtil.CODEC).orElse(null);
    }

    @Override public boolean canAttack(LivingEntity target) {
        return !(target instanceof SalemWitch) && super.canAttack(target);
    }

    private List<SalemWitch> nearby(double range) {
        return level().getEntitiesOfClass(SalemWitch.class, getBoundingBox().inflate(range), SalemWitch::isAlive);
    }

    @Override protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (coven == null) {
            // A newly egged/summoned member can join a local group with a vacancy for her identity.
            var neighbors = nearby(24);
            coven = neighbors.stream().filter(w -> w.coven != null && neighbors.stream().noneMatch(
                            other -> other.member == member && w.coven.equals(other.coven)))
                    .min(Comparator.comparingDouble(this::distanceToSqr)).map(w -> w.coven).orElseGet(UUID::randomUUID);
        }
        if (getTarget() != null && (tickCount + getId()) % 20 == 0) {
            for (var sister : nearby(24)) {
                if (coven.equals(sister.coven) && sister.getTarget() == null && sister.canAttack(getTarget()))
                    sister.setTarget(getTarget());
            }
        }
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(2, new Regroup());
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.82));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, SalemWitch.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WanderingWitch.class, true));
    }

    private final class Regroup extends Goal {
        private SalemWitch leader;
        private int repath;

        Regroup() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override public boolean canUse() {
            if (coven == null || getTarget() != null || (tickCount + getId()) % 5 != 0) return false;
            leader = nearby(48).stream().filter(w -> coven.equals(w.coven))
                    .min(Comparator.comparing((SalemWitch w) -> w.member).thenComparing(SalemWitch::getUUID)).orElse(null);
            return leader != null && leader != SalemWitch.this && distanceToSqr(leader) > 36;
        }

        @Override public boolean canContinueToUse() {
            return leader != null && leader.isAlive() && getTarget() == null && distanceToSqr(leader) > 12;
        }

        @Override public void start() { repath = 0; }
        @Override public void tick() {
            if (--repath > 0) return;
            repath = adjustedTickDelay(12);
            double angle = member.ordinal() * Math.PI / 3;
            Vec3 slot = leader.position().add(1.9 * Math.cos(angle), 0, 1.9 * Math.sin(angle));
            if (!getNavigation().moveTo(slot.x, slot.y, slot.z, 1.08)) getNavigation().moveTo(leader, 1.08);
        }
        @Override public void stop() { leader = null; getNavigation().stop(); }
    }
}
