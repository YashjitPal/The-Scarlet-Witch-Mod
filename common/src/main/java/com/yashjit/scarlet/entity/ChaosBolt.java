package com.yashjit.scarlet.entity;

import com.yashjit.scarlet.hex.HexRipples;
import com.yashjit.scarlet.magic.Mastery;
import com.yashjit.scarlet.magic.AgathaMagic;
import com.yashjit.scarlet.magic.RoadMagic;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.magic.WiccanSpells;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.player.AgathaForm;
import com.yashjit.scarlet.network.ChaosImpactPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.registry.ScarletDamageTypes;
import com.yashjit.scarlet.registry.ScarletEntities;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A blast of chaos energy: flies straight and fast, hurts what it hits and whatever else is within a block of where it
 * strikes, and bursts on impact. It never breaks blocks.
 */
public class ChaosBolt extends ThrowableProjectile {

    public static final float SPEED = 1.7F;
    public enum Appearance { SCARLET, BLUE, VIOLET, VERDANT, COVEN_TEAL, COVEN_GOLD }
    private static final Appearance[] APPEARANCES = Appearance.values();
    private static final EntityDataAccessor<Integer> APPEARANCE = SynchedEntityData.defineId(ChaosBolt.class, EntityDataSerializers.INT);
    private static final int LIFETIME = 200;
    /**
     * Ticks between word of where it is sent to clients: none once it is in flight. Its flight is a straight line they
     * draw themselves at the server's pace, and word of where it was would only set it back.
     */
    public static final int SYNC_INTERVAL = LIFETIME + 1;
    /** How fast the server is going, against the twenty ticks a second it should: set on a client, for it to fly at that pace. */
    public static DoubleSupplier serverRate = () -> 1.0;
    /** How near where it strikes something must be to be caught in the blast too. */
    private static final double SPLASH = 1.0;
    /** How far off it is seen, as far as it flies before it fizzles out or players are told of it. */
    private static final double SEEN_FROM = 256.0;

    /** Whether what it flew into was hurt, which earns its caster their mastery without the blast around it. */
    private boolean landed;
    private boolean guardianCast;
    private Spell spell = Spell.CHAOS_BOLT;
    private float spellDamage;
    private double remainingRange = Double.POSITIVE_INFINITY;
    /** On a client, where it was first seen, for how far it has flown since. */
    private @Nullable Vec3 firstSeen;

    public ChaosBolt(EntityType<? extends ChaosBolt> type, Level level) {
        super(type, level);
    }

    public Appearance appearance() {
        return APPEARANCES[entityData.get(APPEARANCE)];
    }

    public static ChaosBolt fire(LivingEntity owner, Vec3 from, Vec3 direction) {
        return fire(owner, from, direction, Spell.CHAOS_BOLT);
    }

    public static ChaosBolt fire(LivingEntity owner, Vec3 from, Vec3 direction, Spell spell) {
        ChaosBolt bolt = new ChaosBolt(ScarletEntities.CHAOS_BOLT.get(), owner.level());
        bolt.setOwner(owner);
        bolt.guardianCast = owner instanceof WundagoreGuardian;
        bolt.spell = spell;
        Appearance appearance = Appearance.SCARLET;
        if (spell == Spell.GRAVE_LIGHT) {
            appearance = Appearance.VERDANT;
            bolt.spellDamage = 9.0F;
            bolt.remainingRange = 30;
        } else if (owner instanceof WanderingWitch witch) {
            appearance = witch.gold() ? Appearance.COVEN_GOLD : Appearance.COVEN_TEAL;
        } else if (owner instanceof ServerPlayer player) {
            if (AgathaForm.worn(player)) appearance = Appearance.VIOLET;
            else if (CrownItem.isWiccan(player)) appearance = Appearance.BLUE;
            if (spell == Spell.STARFIRE) {
                boolean divine = WiccanSpells.ascended(player);
                bolt.spellDamage = divine ? 10 : 5 + Mastery.rank(player) * 0.22F;
                bolt.remainingRange = divine ? 38 : 26;
            } else if (spell == Spell.VIOLET_BLAST) {
                bolt.spellDamage = AgathaMagic.violetOrbDamage(player);
                bolt.remainingRange = 28;
            }
        }
        bolt.entityData.set(APPEARANCE, appearance.ordinal());
        bolt.setPos(from);
        bolt.shoot(direction.x, direction.y, direction.z, SPEED, 0.0F);
        owner.level().addFreshEntity(bolt);
        return bolt;
    }

    @Override protected boolean canHitEntity(Entity entity) {
        return permitsTarget(entity) && !(getOwner() instanceof WanderingWitch w && w.companion(entity)) && super.canHitEntity(entity);
    }

    private boolean permitsTarget(Entity target) {
        if (spell == Spell.CHAOS_BOLT) return permitsGuardianHit(target);
        if (!(target instanceof LivingEntity living) || !(getOwner() instanceof LivingEntity caster)) return false;
        if (spell == Spell.VIOLET_BLAST && caster instanceof ServerPlayer player) return AgathaMagic.canAffect(player, living);
        return RoadMagic.enemy(caster, living);
    }

    private boolean permitsGuardianHit(Entity target) {
        if (getOwner() instanceof WundagoreGuardian guard)
            return target instanceof LivingEntity living && guard.canAttack(living);
        return !guardianCast;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(APPEARANCE, Appearance.SCARLET.ordinal());
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    protected float getAirDrag() {
        return 1.0F;
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        firstSeen = position();
    }

    /** On a client, how far it has flown since it was first seen there, as drawn this frame. */
    public double flownSinceSeen(float partialTicks) {
        return firstSeen == null ? (tickCount + partialTicks) * SPEED : getPosition(partialTicks).distanceTo(firstSeen);
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            Vec3 velocity = getDeltaMovement();
            setDeltaMovement(velocity.scale(serverRate.getAsDouble()));
            super.tick();
            setDeltaMovement(velocity);
            return;
        }
        Vec3 from = position();
        double step = getDeltaMovement().length();
        boolean spent = remainingRange <= step;
        if (spent && step > 0) setDeltaMovement(getDeltaMovement().scale(remainingRange / step));
        remainingRange -= step;
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        Vec3 wall = HexRipples.crossing(level, from, position());
        if (wall != null) {
            strikeHex(level, wall);
        } else if (spent || tickCount > LIFETIME || !level.isPositionEntityTicking(BlockPos.containing(position().add(getDeltaMovement())))) {
            // spent, or about to fly on where the world stands still, which would hold it there
            burst(position(), getDeltaMovement().normalize().reverse(), spent, false);
            discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double reach = SEEN_FROM * getViewScale();
        return distance < reach * reach && (tickCount >= 2 || super.shouldRenderAtSqrDistance(distance));
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    /**
     * No chaos blast goes through the wall of a Hex: it bursts on it, and the wall flares red and ripples from where
     * it was struck. Through where its caster has parted the wall, it flies on.
     */
    private void strikeHex(ServerLevel level, Vec3 at) {
        burst(at, getDeltaMovement().normalize().reverse(), false, false);
        HexRipples.ripple(level, at, HexRipples.BLAST);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.7F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 0.7F, 1.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 0.8F);
        discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level && strike(level, hit.getEntity(), getDeltaMovement())) {
            landed = true;
            if (spell == Spell.CHAOS_BOLT && getOwner() instanceof LivingEntity caster) {
                Mastery.grant(caster, 2);
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 normal = result instanceof BlockHitResult block ? block.getDirection().getUnitVec3() : getDeltaMovement().normalize().reverse();
        Entity struck = result instanceof EntityHitResult hit ? hit.getEntity() : null;
        splash(level, result.getLocation(), normal, struck);
        burst(result.getLocation(), normal, struck != null, true);
        discard();
    }

    /**
     * Catches whatever else lives within {@link #SPLASH} of where it struck and the blast can reach, throwing each back
     * from there. Its caster, and whoever is with them, it spares.
     */
    private void splash(ServerLevel level, Vec3 at, Vec3 normal, @Nullable Entity struck) {
        Entity owner = getOwner();
        // seen from just off what it struck, so the very surface it hit hides nothing standing on it
        Vec3 from = at.add(normal.scale(0.1));
        boolean hurt = false;
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(SPLASH), living -> living != struck
                && living != owner && living.isAlive() && !living.isSpectator() && (owner == null || !withCaster(owner, living)))) {
            AABB box = living.getBoundingBox();
            Vec3 nearest = new Vec3(Math.clamp(at.x, box.minX, box.maxX), Math.clamp(at.y, box.minY, box.maxY), Math.clamp(at.z, box.minZ, box.maxZ));
            if (nearest.distanceToSqr(at) > SPLASH * SPLASH || ServerExplosion.getSeenPercent(from, living) <= 0.0F) {
                continue;
            }
            Vec3 away = box.getCenter().subtract(at).multiply(1.0, 0.0, 1.0);
            hurt |= strike(level, living, away.lengthSqr() < 1.0E-4 ? getDeltaMovement() : away);
        }
        if (spell == Spell.CHAOS_BOLT && hurt && !landed && owner instanceof LivingEntity caster) {
            Mastery.grant(caster, 2);
        }
    }

    /**
     * Hurts something the blast reaches, and throws it back the way given.
     *
     * @return whether it was hurt
     */
    private boolean strike(ServerLevel level, Entity target, Vec3 push) {
        if (!permitsTarget(target)) return false;
        Entity owner = getOwner();
        int rank = owner instanceof LivingEntity caster ? Mastery.rank(caster) : 1;
        float damage = spell == Spell.CHAOS_BOLT ? 5.0F + 0.5F * Math.max(0, rank - 1) : spellDamage;
        if (!target.hurtServer(level, ScarletDamageTypes.chaosBolt(level, this, owner), damage)) {
            return false;
        }
        if (target instanceof LivingEntity living) {
            if (spell == Spell.VIOLET_BLAST) AgathaMagic.interrupt(living, level.getGameTime(), 8);
            double resistance = 1.0 - Math.min(1.0, living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            Vec3 shove = push.multiply(1.0, 0.0, 1.0).normalize().scale(0.42 * resistance);
            living.push(shove.x, 0.08 * resistance, shove.z);
            living.syncVelocity = true;
        }
        return true;
    }

    /**
     * Whether something is with the caster: carried by them, carrying them, or their own pet.
     */
    private static boolean withCaster(Entity caster, Entity entity) {
        return caster instanceof WanderingWitch w && w.companion(entity) || entity.isPassengerOfSameVehicle(caster) || entity.hasPassenger(caster) || caster.hasPassenger(entity)
                || entity instanceof OwnableEntity pet && pet.getOwner() == caster;
    }

    private void burst(Vec3 at, Vec3 normal, boolean hitEntity, boolean loud) {
        Entity owner = getOwner();
        if (spell == Spell.CHAOS_BOLT && owner instanceof WanderingWitch witch) witch.fx(com.yashjit.scarlet.network.WitchEffect.Kind.COVEN_BURST, at, 10);
        else Services.NETWORK.sendToTrackingAndSelf(this, new ChaosImpactPayload(at, normal, getDeltaMovement().normalize(), hitEntity,
                owner != null ? owner.getId() : -1, appearance()));
        if (loud) {
            float pitch = 1.2F + random.nextFloat() * 0.25F;
            level().playSound(null, at.x, at.y, at.z, SoundEvents.WIND_CHARGE_BURST, SoundSource.PLAYERS, 0.5F, pitch);
            level().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.55F, pitch * 0.7F);
        }
    }
}
