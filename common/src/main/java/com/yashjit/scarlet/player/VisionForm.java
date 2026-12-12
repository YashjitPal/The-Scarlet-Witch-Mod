package com.yashjit.scarlet.player;

import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

public enum VisionForm {
    MIND(Outfit.MIND, Outfit.SYNTHEZOID), WHITE(Outfit.WHITE), QUEST(Outfit.QUEST);

    public final String id;
    public final List<Outfit> outfits;
    public final VisionAppearance defaultAppearance;

    VisionForm(Outfit... outfits) {
        this.outfits = List.of(outfits);
        this.id = outfits[0].id;
        this.defaultAppearance = new VisionAppearance(outfits[0], true);
    }

    public static @Nullable VisionForm worn(Player player) {
        if (!(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Suit suit) || player.isSpectator()
                || CrownItem.isWearingCrown(player) || Speed.wearsGoggles(player)
                || AgathaForm.worn(player) || RoadWitch.worn(player) != null) return null;
        return suit.form;
    }

    public static final class Suit extends Item {
        public final VisionForm form;

        public Suit(Properties properties, VisionForm form) {
            super(properties);
            this.form = form;
        }
    }
}
