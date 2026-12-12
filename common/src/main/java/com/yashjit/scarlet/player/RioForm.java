package com.yashjit.scarlet.player;

import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import com.yashjit.scarlet.entity.WanderingWitch;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.yashjit.scarlet.Scarlet;

public enum RioForm implements StringRepresentable {
    GREEN("green"), CROWNED("crowned"), VEILED("veiled");

    private static final AttributeModifier VITALITY = new AttributeModifier(Scarlet.id("rio_vitality"), 40, AttributeModifier.Operation.ADD_VALUE);

    public static void updateHealth(Player player) {
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (RoadWitch.worn(player) == RoadWitch.RIO) {
            if (!health.hasModifier(VITALITY.id())) health.addPermanentModifier(VITALITY);
        } else if (health.removeModifier(VITALITY.id()) && player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    public final String id;
    RioForm(String id) { this.id=id; }
    public String getSerializedName() { return id; }
    public static RioForm of(LivingEntity entity) {
        if (entity instanceof Player p && RoadWitch.worn(p)==RoadWitch.RIO)
            return p.getOffhandItem().getOrDefault(ScarletDataComponents.RIO_FORM.get(),GREEN);
        return entity instanceof WanderingWitch witch ? witch.rioForm() : GREEN;
    }
    public static RioForm named(String id) {
        return switch(id) { case "crowned" -> CROWNED; case "veiled" -> VEILED; default -> GREEN; };
    }
    public String texture(boolean harvest) {
        if (this == GREEN) return harvest ? "rio_death" : "rio";
        return this == VEILED || harvest ? "rio_veiled" : "rio_crowned";
    }
}
