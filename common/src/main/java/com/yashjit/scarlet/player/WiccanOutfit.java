package com.yashjit.scarlet.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

public enum WiccanOutfit implements StringRepresentable {
    CLASSIC("classic"), ROAD("road"), ASGARDIAN("asgardian"), STARFIELD("starfield"), DEMIURGE("demiurge");

    // Ascension belongs to the spell. Only ordinary outfits can be stored on a crown.
    public static final Codec<WiccanOutfit> CROWN_CODEC = StringRepresentable.fromEnum(WiccanOutfit::values)
            .validate(outfit -> outfit == DEMIURGE ? DataResult.error(() -> "Demiurge requires ascension") : DataResult.success(outfit));
    private final String id;

    WiccanOutfit(String id) { this.id = id; }
    @Override public String getSerializedName() { return id; }

    public static WiccanOutfit of(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).getOrDefault(ScarletDataComponents.WICCAN_OUTFIT.get(), CLASSIC);
    }
}
