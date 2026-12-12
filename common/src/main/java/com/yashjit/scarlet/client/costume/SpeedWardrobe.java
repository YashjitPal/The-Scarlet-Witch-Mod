package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.network.SpeedOutfitPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.SpeedAppearance;
import com.yashjit.scarlet.player.SpeedAppearance.Outfit;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;

public final class SpeedWardrobe extends OutfitWardrobe<Outfit> {
    public SpeedWardrobe(Player player) { this(SpeedAppearance.of(player)); }

    private SpeedWardrobe(SpeedAppearance appearance) {
        super("speed.scarlet", 0xFF8AC698, appearance.outfit(), appearance.hair(), null);
    }

    @Override boolean worn(Player player) { return SpeedAppearance.worn(player); }

    @Override void apply(Outfit outfit, boolean hair) {
        Services.NETWORK.sendToServer(new SpeedOutfitPayload(new SpeedAppearance(outfit, hair)));
    }

    @Override void preview(AvatarRenderState state, Outfit outfit, boolean hair) {
        var pose = (SpeedLook.Pose) state;
        pose.scarlet$setSpeedAppearance(new SpeedAppearance(outfit, hair));
        pose.scarlet$setSpeed(1, 0, 0, true);
    }
}
