package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.magic.WiccanSpells;
import com.yashjit.scarlet.network.WiccanOutfitPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.WiccanOutfit;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class WiccanWardrobe extends OutfitWardrobe<WiccanOutfit> {
    public interface Preview {
        @Nullable WiccanOutfit scarlet$wiccanPreview();
        void scarlet$setWiccanPreview(WiccanOutfit outfit);
    }

    public WiccanWardrobe(Player player) {
        super("wiccan.scarlet", 0xFF799ED7, WiccanSpells.ascended(player) ? WiccanOutfit.DEMIURGE : WiccanOutfit.of(player), false,
                new EyeGlowOption(player));
    }

    @Override boolean hasHairOption() { return false; }
    @Override void configureButton(WiccanOutfit outfit, Button button) {
        if (outfit == WiccanOutfit.DEMIURGE) button.setTooltip(Tooltip.create(Component.translatable("wiccan.scarlet.preview_demiurge")));
    }
    @Override boolean worn(Player player) { return !player.isSpectator() && CrownItem.isWiccan(player); }

    @Override void apply(WiccanOutfit outfit, boolean hair) {
        if (outfit != WiccanOutfit.DEMIURGE) Services.NETWORK.sendToServer(new WiccanOutfitPayload(outfit));
    }

    @Override void preview(AvatarRenderState state, WiccanOutfit outfit, boolean hair) {
        ((Preview)state).scarlet$setWiccanPreview(outfit);
    }
}
