package com.yashjit.scarlet.magic;

import com.google.common.base.Suppliers;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class Incantations {
    private static final Supplier<Block> GLUE = Services.REGISTRY.register(BuiltInRegistries.BLOCK, "reality_glue",
            () -> new RealityGlueBlock(BlockBehaviour.Properties.of().noCollision().noOcclusion().noLootTable()
                    .instabreak().lightLevel(state -> 5).sound(SoundType.HONEY_BLOCK).pushReaction(PushReaction.POPPED)
                    .setId(ResourceKey.create(Registries.BLOCK, Scarlet.id("reality_glue")))));
    private static final Supplier<Holder<MobEffect>> STILLNESS = effect("stillness",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x63CBFF) {});
    static final Supplier<Holder<MobEffect>> SLUMBER = effect("slumber",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0xB7B8FF, ParticleTypes.END_ROD) {});

    private Incantations() {}

    public static void bootstrap() {}

    private static Supplier<Holder<MobEffect>> effect(String id, Supplier<MobEffect> factory) {
        var registered = Services.REGISTRY.register(BuiltInRegistries.MOB_EFFECT, id, factory);
        return Suppliers.memoize(() -> BuiltInRegistries.MOB_EFFECT.wrapAsHolder(registered.get()));
    }

    static boolean cast(ServerPlayer caster, Spell spell) {
        HitResult hit = SpellCasts.aim(caster, 16, target -> target instanceof LivingEntity
                && target.isPickable() && target.isAlive() && !target.isSpectator());
        LivingEntity target = hit instanceof EntityHitResult entityHit ? (LivingEntity) entityHit.getEntity() : null;
        switch (spell) {
            case MEND -> {
                if (target == null || target.getHealth() >= target.getMaxHealth()) return WiccanMagic.tip(caster, "mend_target");
                float before = target.getHealth();
                target.heal(8);
                if (target.getHealth() <= before) return WiccanMagic.tip(caster, "mend_target");
                caster.level().sendParticles(ParticleTypes.HEART, target.getX(), target.getY(0.8), target.getZ(), 4, 0.25, 0.18, 0.25, 0);
            }
            case GROUND_INTO_GLUE -> {
                BlockPos floor;
                if (target != null && target.onGround()) floor = target.getOnPos();
                else if (hit instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK && block.getDirection() == Direction.UP)
                    floor = block.getBlockPos();
                else return WiccanMagic.tip(caster, "glue_target");
                if (!coatGround(caster, floor)) return WiccanMagic.tip(caster, "glue_target");
            }
            case STOP_MOVING, GO_TO_SLEEP -> {
                if (!(target instanceof Mob mob) || caster.isAlliedTo(mob) || mob instanceof OwnableEntity pet && pet.getOwner() == caster)
                    return WiccanMagic.tip(caster, "mob_target");
                boolean sleep = spell == Spell.GO_TO_SLEEP;
                var effect = new MobEffectInstance(sleep ? SLUMBER.get() : STILLNESS.get(), sleep ? 200 : 60);
                if (!mob.addEffect(effect, caster)) return WiccanMagic.tip(caster, "resisted");
                if (sleep) mob.setTarget(null);
            }
            default -> { return false; }
        }
        var line = Component.translatable("wiccan.recites", caster.getDisplayName(), Component.translatable("wiccan.words." + spell.id()))
                .withColor(0xA2DEFF);
        for (ServerPlayer listener : caster.level().players()) {
            if (caster.distanceToSqr(listener) <= 32 * 32) listener.sendSystemMessage(line);
        }
        return true;
    }

    private static boolean coatGround(ServerPlayer caster, BlockPos floor) {
        var level = caster.level();
        var glue = GLUE.get();
        if (!glue.defaultBlockState().canSurvive(level, floor.above()) || !WiccanMagic.canEdit(caster, floor.above())) return false;
        boolean placed = false;
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-1, 1, -1), floor.offset(1, 1, 1))) {
            if (level.isEmptyBlock(pos) && WiccanMagic.canEdit(caster, pos) && glue.defaultBlockState().canSurvive(level, pos)
                    && level.setBlock(pos, glue.defaultBlockState(), Block.UPDATE_ALL)) {
                level.scheduleTick(pos.immutable(), glue, 160);
                placed = true;
            }
        }
        return placed;
    }

    public static boolean hold(Mob mob) {
        if (!mob.hasEffect(STILLNESS.get()) && !mob.hasEffect(SLUMBER.get())) return false;
        mob.getNavigation().stop();
        mob.setXxa(0);
        mob.setYya(0);
        mob.setZza(0);
        mob.setJumping(false);
        mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        return true;
    }

    public static void wake(LivingEntity target) {
        if (target instanceof Mob) target.removeEffect(SLUMBER.get());
    }
}
