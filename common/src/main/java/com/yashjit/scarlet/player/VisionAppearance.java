package com.yashjit.scarlet.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public record VisionAppearance(Outfit outfit, boolean mask) {
    public enum Outfit implements StringRepresentable {
        MIND("mind_stone_vision_suit", 0xFFE571, 16, 4, 16, 11, 12, 8, 50),
        SYNTHEZOID("synthezoid", 0xF4D679, 14, 5, 18, 10, 12, 8, 50),
        WHITE("white_vision_suit", 0xB9DBFF, 10, 8, 24, 9, 14, 6, 65),
        QUEST("visionquest_suit", 0xFFAE36, 12, 5, 16, 9, 7, 12, 30);

        public final String id;
        public final int color, beamDamage, strength, bonusHealth, blastDamage, blastCooldown, phaseReach, repairTicks;
        Outfit(String id, int color, int beamDamage, int strength, int bonusHealth, int blastDamage,
              int blastCooldown, int phaseReach, int repairTicks) {
            this.id = id;
            this.color = color;
            this.beamDamage = beamDamage;
            this.strength = strength;
            this.bonusHealth = bonusHealth;
            this.blastDamage = blastDamage;
            this.blastCooldown = blastCooldown;
            this.phaseReach = phaseReach;
            this.repairTicks = repairTicks;
        }
        @Override public String getSerializedName() { return id; }
    }

    public static final Codec<VisionAppearance> CODEC = RecordCodecBuilder.create(i -> i.group(
            StringRepresentable.fromEnum(Outfit::values).fieldOf("outfit").forGetter(VisionAppearance::outfit),
            Codec.BOOL.optionalFieldOf("mask", true).forGetter(VisionAppearance::mask)
    ).apply(i, VisionAppearance::new));

    public static VisionAppearance of(Player player, VisionForm form) {
        var saved = player.getItemBySlot(EquipmentSlot.CHEST).get(ScarletDataComponents.VISION_APPEARANCE.get());
        return saved != null && form.outfits.contains(saved.outfit) ? saved : form.defaultAppearance;
    }
}
