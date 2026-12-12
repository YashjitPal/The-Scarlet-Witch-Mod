package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.network.WandaOutfitPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.WandaAppearance;
import com.yashjit.scarlet.player.WandaAppearance.Outfit;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;

public final class WandaWardrobe extends OutfitWardrobe<Outfit> {
    public WandaWardrobe(Player player) { this(WandaAppearance.of(player), new EyeGlowOption(player)); }

    private WandaWardrobe(WandaAppearance appearance, EyeGlowOption eyes) {
        super("wanda.scarlet", 0xFFC36B72, appearance.outfit(), appearance.hair(), eyes);
    }

    @Override boolean worn(Player player) { return WandaAppearance.worn(player); }

    @Override void apply(Outfit outfit, boolean hair) {
        Services.NETWORK.sendToServer(new WandaOutfitPayload(new WandaAppearance(outfit, hair)));
    }

    @Override void preview(AvatarRenderState state, Outfit outfit, boolean hair) {
        ((WandaDetails.State) state).scarlet$setPreview(new WandaAppearance(outfit, hair));
    }
}
