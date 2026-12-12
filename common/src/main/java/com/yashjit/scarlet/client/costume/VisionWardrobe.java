package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.network.VisionOutfitPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import com.yashjit.scarlet.player.VisionForm;
import java.util.List;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class VisionWardrobe extends OutfitWardrobe<Outfit> {
    private final VisionForm form;

    public VisionWardrobe(Player player, VisionForm form) { this(form, VisionAppearance.of(player, form)); }

    private VisionWardrobe(VisionForm form, VisionAppearance appearance) {
        super("vision.scarlet." + form.id, switch (form) {
            case MIND -> 0xFFE4BD73;
            case WHITE -> 0xFFA9DDE4;
            case QUEST -> 0xFF7CB89C;
        }, appearance.outfit(), appearance.mask(), null);
        this.form = form;
    }

    @Override List<Outfit> outfits() { return form.outfits; }
    @Override Component headOptionLabel() { return Component.translatable("vision.scarlet.mask"); }
    @Override boolean worn(Player player) { return VisionForm.worn(player) == form; }

    @Override void apply(Outfit outfit, boolean mask) {
        Services.NETWORK.sendToServer(new VisionOutfitPayload(new VisionAppearance(outfit, mask)));
    }

    @Override void preview(AvatarRenderState state, Outfit outfit, boolean mask) {
        ((CostumeRendering.VisionState) state).scarlet$setVisionAppearance(new VisionAppearance(outfit, mask));
    }
}
