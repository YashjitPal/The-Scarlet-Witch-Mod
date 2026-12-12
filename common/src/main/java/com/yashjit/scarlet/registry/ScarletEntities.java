package com.yashjit.scarlet.registry;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.entity.ChaosBolt;
import com.yashjit.scarlet.entity.DreamBody;
import com.yashjit.scarlet.entity.ParkedCar;
import com.yashjit.scarlet.entity.Seat;
import com.yashjit.scarlet.entity.SalemWitch;
import com.yashjit.scarlet.entity.WundagoreGuardian;
import java.util.EnumMap;
import com.yashjit.scarlet.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;

public final class ScarletEntities {
    public static final EnumMap<com.yashjit.scarlet.entity.StarkAI.Identity,Supplier<EntityType<com.yashjit.scarlet.entity.StarkAI>>> STARK_AI =
            new EnumMap<>(com.yashjit.scarlet.entity.StarkAI.Identity.class);
    static {
        for (var identity : com.yashjit.scarlet.entity.StarkAI.Identity.values()) {
            STARK_AI.put(identity,register("mindspace_"+identity.id,EntityType.Builder.<com.yashjit.scarlet.entity.StarkAI>of(
                    (type,world) -> new com.yashjit.scarlet.entity.StarkAI(type,world,identity),MobCategory.CREATURE)
                    .noSummon().noLootTable().fireImmune().sized(.6F,1.8F).eyeHeight(1.62F).clientTrackingRange(8)));
        }
    }
    public static final Supplier<EntityType<com.yashjit.scarlet.magic.TrialBesom>> TRIAL_BESOM = register("trial_besom",
            EntityType.Builder.of(com.yashjit.scarlet.magic.TrialBesom::new,MobCategory.MISC)
                    .noSummon().noLootTable().sized(.65F,.32F).clientTrackingRange(8).updateInterval(1));
    public static final Supplier<EntityType<com.yashjit.scarlet.magic.WuCurse>> WU_CURSE = register("wu_curse",
            EntityType.Builder.of(com.yashjit.scarlet.magic.WuCurse::new, MobCategory.MISC)
                    .noSummon().noSave().noLootTable().fireImmune().sized(.85F,1.85F).eyeHeight(1.59F)
                    .clientTrackingRange(8).updateInterval(1));
    public static final Supplier<EntityType<WundagoreGuardian>> WUNDAGORE_GUARDIAN = register("wundagore_guardian",
            EntityType.Builder.of(WundagoreGuardian::new, MobCategory.CREATURE).noLootTable()
                    .sized(1.98F, 3.9F).eyeHeight(3.29F).clientTrackingRange(10));
    public static final EnumMap<SalemWitch.Member, Supplier<EntityType<SalemWitch>>> SALEM = new EnumMap<>(SalemWitch.Member.class);
    static {
        for (var member : SalemWitch.Member.values()) {
            SALEM.put(member, register("salem_" + member.id, EntityType.Builder.<SalemWitch>of(
                    (type, level) -> new SalemWitch(type, level, member), MobCategory.MONSTER)
                    .noLootTable().sized(0.6F, 1.95F).eyeHeight(1.67F).clientTrackingRange(10)));
        }
    }
    public static final Supplier<EntityType<com.yashjit.scarlet.entity.WanderingWitch>> WANDERING_WITCH = register("wandering_witch",
            EntityType.Builder.<com.yashjit.scarlet.entity.WanderingWitch>of(com.yashjit.scarlet.entity.WanderingWitch::new, MobCategory.CREATURE).noLootTable().sized(0.6F,1.95F).eyeHeight(1.67F).clientTrackingRange(10));

    public static final Supplier<EntityType<ChaosBolt>> CHAOS_BOLT = register("chaos_bolt",
            EntityType.Builder.<ChaosBolt>of(ChaosBolt::new, MobCategory.MISC).noLootTable().sized(0.5F, 0.5F).clientTrackingRange(16)
                    .updateInterval(ChaosBolt.SYNC_INTERVAL));
    public static final Supplier<EntityType<ParkedCar>> PARKED_CAR = register("parked_car",
            EntityType.Builder.<ParkedCar>of(ParkedCar::new, MobCategory.MISC).noLootTable().sized(2.2F, 1.6F).clientTrackingRange(10)
                    .updateInterval(3));
    public static final Supplier<EntityType<com.yashjit.scarlet.magic.RoadHatch>> ROAD_HATCH = register("road_hatch",
            EntityType.Builder.of(com.yashjit.scarlet.magic.RoadHatch::new, MobCategory.MISC).noLootTable()
                    .noSummon().sized(com.yashjit.scarlet.magic.RoadHatch.SIZE, 0.13F).clientTrackingRange(8));
    public static final Supplier<EntityType<Seat>> SEAT = register("seat",
            EntityType.Builder.<Seat>of(Seat::new, MobCategory.MISC).noLootTable().noSummon().sized(0.0F, 0.0F)
                    .clientTrackingRange(8).updateInterval(20));
    public static final Supplier<EntityType<com.yashjit.scarlet.entity.TowerLift>> TOWER_LIFT = register("tower_lift",
            EntityType.Builder.of(com.yashjit.scarlet.entity.TowerLift::new, MobCategory.MISC)
                    .noSummon().noLootTable().fireImmune().sized(4.98F,0.22F).clientTrackingRange(8).updateInterval(1));
    public static final Supplier<EntityType<DreamBody>> DREAM_BODY = register("dream_body",
            EntityType.Builder.<DreamBody>of(DreamBody::create, MobCategory.MISC).noLootTable().noSummon().sized(0.7F, 1.6F).eyeHeight(1.33F)
                    .clientTrackingRange(32).updateInterval(20));

    private ScarletEntities() {
    }

    public static void bootstrap() {
        STARK_AI.values().forEach(type -> Services.REGISTRY.registerAttributes(type, com.yashjit.scarlet.entity.StarkAI::attributes));
        Services.REGISTRY.registerAttributes(TRIAL_BESOM, net.minecraft.world.entity.Mob::createMobAttributes);
        Services.REGISTRY.registerAttributes(WU_CURSE, net.minecraft.world.entity.Mob::createMobAttributes);
        Services.REGISTRY.registerAttributes(WUNDAGORE_GUARDIAN, WundagoreGuardian::attributes);
        SALEM.values().forEach(type -> Services.REGISTRY.registerAttributes(type, SalemWitch::attributes));
        Services.REGISTRY.registerAttributes(DREAM_BODY, LivingEntity::createLivingAttributes);
        Services.REGISTRY.registerAttributes(WANDERING_WITCH, com.yashjit.scarlet.entity.WanderingWitch::attributes);
    }

    private static <T extends Entity> Supplier<EntityType<T>> register(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Scarlet.id(name));
        return Services.REGISTRY.register(BuiltInRegistries.ENTITY_TYPE, name, () -> builder.build(key));
    }
}
