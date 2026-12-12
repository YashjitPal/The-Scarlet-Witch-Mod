package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.player.AgathaForm;
import com.yashjit.scarlet.player.VisionForm;
import com.yashjit.scarlet.player.VisionAppearance;
import org.jspecify.annotations.Nullable;

import com.yashjit.scarlet.client.hex.Outfits;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.entity.DreamBody;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.player.RoadAppearance;
import com.yashjit.scarlet.Scarlet;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CostumeRendering {
    public interface VisionState {
        @Nullable VisionAppearance scarlet$visionAppearance();
        void scarlet$setVisionAppearance(@Nullable VisionAppearance value);
    }

    private CostumeRendering() {
    }

    static Identifier roadOutfit(RoadAppearance appearance, boolean slim) {
        return Scarlet.id("textures/entity/costume/road/" + appearance.texture() + (slim ? "_slim" : "") + ".png");
    }

    static Identifier trialTexture(com.yashjit.scarlet.magic.TrialClothing look, boolean slim) {
        return Scarlet.id("textures/entity/costume/coastal/" + look.name().toLowerCase(java.util.Locale.ROOT) + (slim ? "_slim" : "") + ".png");
    }

    /**
     * Armor stays equipped and keeps protecting; it is only hidden while the costume or an era outfit covers it. Elytra
     * stays visible. Equipped crowns use the vanilla head-item layer with or without a costume.
     */
    public static void hideCoveredEquipment(Avatar entity, AvatarRenderState state, float partialTick) {
        boolean costume;
        boolean outfit;
        VisionForm vision = entity instanceof Player wearer ? VisionForm.worn(wearer) : null;
        ((VisionState)state).scarlet$setVisionAppearance(null);
        ((RoadWardrobe.State)state).scarlet$setRoadAppearance(null);
        if (entity instanceof Player player) {
            if (com.yashjit.scarlet.magic.TrialClothing.visibleOn(player)!=com.yashjit.scarlet.magic.TrialClothing.NONE) {
                state.headEquipment=state.chestEquipment=state.legsEquipment=state.feetEquipment=ItemStack.EMPTY;
                state.headItem.clear();
                state.showCape=false;
                return;
            }
            boolean agatha = AgathaForm.worn(player);
            if (vision != null) {
                var appearance = VisionAppearance.of(player, vision);
                if (!com.yashjit.scarlet.player.VisionPower.human(player)
                        || com.yashjit.scarlet.client.fx.VisionFx.assembly(player,appearance,partialTick) >= 0) {
                    ((VisionState)state).scarlet$setVisionAppearance(appearance);
                }
                state.headEquipment = ItemStack.EMPTY;
                state.headItem.clear();
            }
            if (agatha) {
                AgathaLook.pinBrooch(state);
            }
            var road = RoadAppearance.worn(player);
            ((RoadWardrobe.State)state).scarlet$setRoadAppearance(road);
            if (road!=null) {
                if (road.outfit().witch == RoadWitch.RIO) RioProps.thirdPerson(player,state);
                state.headEquipment=ItemStack.EMPTY;
                state.headItem.clear();
            }
            CostumeView view = CostumeView.of(player, partialTick);
            if (CrownItem.isWearingCrown(player)) state.showCape = false;
            costume = vision != null || agatha || road!=null || SpeedLook.dressed(player) || view != null;
            outfit = !costume && Outfits.wearing(player, partialTick);
        } else if (entity instanceof DreamBody body) {
            if (body.mindspace()) {
                ((VisionState)state).scarlet$setVisionAppearance(body.appearance());
                state.headEquipment = ItemStack.EMPTY;
                state.headItem.clear();
            }
            costume = body.mindspace() || CostumeView.of(body) != null;
            outfit = false;
        } else {
            return;
        }
        if (!costume && !outfit) {
            return;
        }
        if (!state.chestEquipment.has(DataComponents.GLIDER)) {
            state.chestEquipment = ItemStack.EMPTY;
        }
        state.legsEquipment = ItemStack.EMPTY;
        state.feetEquipment = ItemStack.EMPTY;
        if (outfit && !(state.headEquipment.getItem() instanceof CrownItem)) {
            state.headEquipment = ItemStack.EMPTY;
        }
        state.showCape = false;
    }
}
