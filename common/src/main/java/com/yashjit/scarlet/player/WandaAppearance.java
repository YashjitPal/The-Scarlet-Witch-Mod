package com.yashjit.scarlet.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.crown.CrownStyle;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

public record WandaAppearance(Outfit outfit, boolean hair) {
    public enum Outfit implements StringRepresentable {
        SCARLET("scarlet"), SOKOVIA("sokovia"), HALLOWEEN("halloween"), WUNDAGORE("wundagore");

        private final String id;

        Outfit(String id) { this.id = id; }

        @Override public String getSerializedName() { return id; }
        public String label() { return "wanda.scarlet.outfit." + id; }
    }

    public static final WandaAppearance DEFAULT = new WandaAppearance(Outfit.SCARLET, false);
    public static final Codec<WandaAppearance> CODEC = RecordCodecBuilder.create(i -> i.group(
            StringRepresentable.fromEnum(Outfit::values).fieldOf("outfit").forGetter(WandaAppearance::outfit),
            Codec.BOOL.optionalFieldOf("hair", false).forGetter(WandaAppearance::hair)
    ).apply(i, WandaAppearance::new));

    public static boolean worn(LivingEntity entity) {
        return !entity.isSpectator() && CrownItem.wornStyle(entity) == CrownStyle.WITCH;
    }

    public static WandaAppearance of(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).getOrDefault(ScarletDataComponents.WANDA_APPEARANCE.get(), DEFAULT);
    }
}
