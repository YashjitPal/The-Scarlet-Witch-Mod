package com.yashjit.scarlet.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public record SpeedAppearance(Outfit outfit, boolean hair) {
    public enum Outfit implements StringRepresentable {
        CLASSIC("classic"), RELAY("relay"), SILVERLINE("silverline"), COURIER("courier");

        private final String id;
        Outfit(String id) { this.id = id; }
        @Override public String getSerializedName() { return id; }
    }

    public static final SpeedAppearance DEFAULT = new SpeedAppearance(Outfit.CLASSIC, true);
    public static final Codec<SpeedAppearance> CODEC = RecordCodecBuilder.create(i -> i.group(
            StringRepresentable.fromEnum(Outfit::values).fieldOf("outfit").forGetter(SpeedAppearance::outfit),
            Codec.BOOL.optionalFieldOf("hair", true).forGetter(SpeedAppearance::hair)
    ).apply(i, SpeedAppearance::new));

    public static boolean worn(Player player) {
        return Speed.wearsGoggles(player) && !player.isSpectator();
    }

    public static SpeedAppearance of(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).getOrDefault(ScarletDataComponents.SPEED_APPEARANCE.get(), DEFAULT);
    }
}
