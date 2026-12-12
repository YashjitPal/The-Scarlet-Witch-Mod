package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.network.RoadOutfitPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.RoadAppearance;
import com.yashjit.scarlet.player.RoadAppearance.Outfit;
import java.util.List;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class RoadWardrobe extends OutfitWardrobe<Outfit> {
    public interface State {
        @Nullable RoadAppearance scarlet$roadAppearance();
        void scarlet$setRoadAppearance(@Nullable RoadAppearance value);
    }
    private final RoadWitch witch;

    public RoadWardrobe(Player player, RoadWitch witch) {
        this(witch, RoadAppearance.of(player.getOffhandItem(), witch));
    }

    private RoadWardrobe(RoadWitch witch, RoadAppearance look) {
        super("road.scarlet." + witch.id, switch (witch) {
            case JEN -> 0xFFE4ABB7;
            case ALICE -> 0xFFF1A166;
            case LILIA -> 0xFFE2C178;
            case RIO -> 0xFF9BB795;
        }, look.outfit(), look.skull(), null);
        this.witch = witch;
    }

    @Override List<Outfit> outfits() { return Outfit.choices(witch); }
    @Override boolean hasHairOption() { return witch == RoadWitch.RIO; }
    @Override Component headOptionLabel() { return Component.translatable("road.scarlet.rio.skull"); }
    @Override boolean worn(Player player) { return RoadWitch.worn(player) == witch; }
    @Override void apply(Outfit outfit, boolean skull) {
        Services.NETWORK.sendToServer(new RoadOutfitPayload(new RoadAppearance(outfit, skull)));
    }
    @Override void preview(AvatarRenderState state, Outfit outfit, boolean skull) {
        ((State) state).scarlet$setRoadAppearance(new RoadAppearance(outfit, skull));
        state.headEquipment = net.minecraft.world.item.ItemStack.EMPTY;
        state.headItem.clear();
    }
}
