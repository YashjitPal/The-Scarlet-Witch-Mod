package com.yashjit.scarlet.player;

import com.yashjit.scarlet.registry.ScarletDataComponents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public enum VisionPower implements StringRepresentable {
    BEAM("beam"), BLAST("blast"), GUARD("guard"), DENSITY("density"), STASIS("stasis"), MINDSPACE("mindspace");

    public final String id;
    VisionPower(String id) { this.id = id; }
    // Previous suits may still carry the old wheel slots in their saved power component.
    @Override public String getSerializedName() {
        return switch (this) { case DENSITY -> "flight"; case GUARD -> "phase"; case STASIS -> "form"; default -> id; };
    }
    public boolean aimable() { return this == BEAM || this == BLAST; }
    public static VisionPower armed(Player p) {
        var power = p.getItemBySlot(EquipmentSlot.CHEST).getOrDefault(ScarletDataComponents.VISION_POWER.get(), BEAM);
        return power.aimable() ? power : BEAM;
    }
    public static boolean human(Player p) {
        return p.getItemBySlot(EquipmentSlot.CHEST).getOrDefault(ScarletDataComponents.VISION_HUMAN.get(), false);
    }
}
