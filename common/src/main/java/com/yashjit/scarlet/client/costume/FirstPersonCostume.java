package com.yashjit.scarlet.client.costume;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.client.anim.CastGestures;
import com.yashjit.scarlet.client.darkhold.CorruptionClient;
import com.yashjit.scarlet.client.fx.ArmMagic;
import com.yashjit.scarlet.client.fx.VisionFx;
import com.yashjit.scarlet.client.hex.Outfits;
import com.yashjit.scarlet.client.magic.MagicVisuals;
import com.yashjit.scarlet.client.render.ScarletRenderTypes;
import com.yashjit.scarlet.magic.WiccanSpells;
import com.yashjit.scarlet.player.AgathaForm;
import com.yashjit.scarlet.player.VisionForm;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.SpeedAppearance;
import java.util.EnumMap;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import org.jspecify.annotations.Nullable;

/**
 * The costume or Hex outfit sleeve, gauntlet and arm magic on your own hands in first person. Uses its own models:
 * parts drawn with {@code submitModelPart} keep whatever pose they hold at draw time, so they must not be shared with
 * other players.
 */
public final class FirstPersonCostume {

    private static @Nullable CostumeModel wide;
    private static @Nullable CostumeModel slim;
    private static EnumMap<AgathaForm, AgathaLook> agathaWide;
    private static EnumMap<AgathaForm, AgathaLook> agathaSlim;
    private static EnumMap<VisionAppearance.Outfit, VisionLook> visionWide;
    private static EnumMap<VisionAppearance.Outfit, VisionLook> visionSlim;

    private FirstPersonCostume() {
    }

    static void bake(EntityModelSet models) {
        wide = new CostumeModel(models.bakeLayer(CostumeModels.WIDE), false);
        slim = new CostumeModel(models.bakeLayer(CostumeModels.SLIM), true);
        agathaWide = AgathaLook.bake(models, false);
        agathaSlim = AgathaLook.bake(models, true);
        visionWide = VisionLook.bake(models, false);
        visionSlim = VisionLook.bake(models, true);
    }

    /**
     * Called right after vanilla submits a first-person arm.
     */
    public static void render(AvatarRenderer<?> renderer, PoseStack poseStack, SubmitNodeCollector collector, int light, ModelPart arm) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || wide == null || slim == null) {
            return;
        }
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean isSlim = player.getSkin().model() == PlayerModelType.SLIM;
        boolean right = arm == renderer.getModel().rightArm;
        HumanoidArm side = right ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
        int blastColor = CastGestures.visionBlastColor(player, side, minecraft.level.getGameTime() + partialTick);
        if (blastColor >= 0) {
            poseStack.pushPose();
            arm.translateAndRotate(poseStack);
            collector.submitCustomGeometry(poseStack, ScarletRenderTypes.pixel(),
                    VisionFx.palm(right, isSlim, MagicVisuals.armIntensity(player, side, partialTick), blastColor));
            poseStack.popPose();
        }
        var trial=com.yashjit.scarlet.magic.TrialClothing.visibleOn(player);
        boolean coastal=trial!=com.yashjit.scarlet.magic.TrialClothing.NONE;
        VisionForm form = coastal ? null : VisionForm.worn(player);
        if (form != null) {
            boolean phased=com.yashjit.scarlet.player.VisionPhase.active(player);
            var appearance = VisionAppearance.of(player,form);
            VisionLook look = (isSlim ? visionSlim : visionWide).get(appearance.outfit());
            ModelPart suitedArm = right ? look.rightArm : look.leftArm;
            float assembly = VisionFx.assembly(player,appearance,partialTick);
            if (assembly >= 0) {
                suitedArm.loadPose(arm.storePose());
                var parts = isSlim ? VisionAssembly.SLIM : VisionAssembly.WIDE;
                var model = renderer.getModel();
                var material = look.material(player.getSkin().body().texturePath(),light,OverlayTexture.NO_OVERLAY,
                        phased ? ARGB.white(.40F) : -1,appearance.outfit().color,phased);
                (right ? parts.rightArm : parts.leftArm).draw(poseStack,collector,arm,right ? model.rightSleeve : model.leftSleeve,
                        suitedArm,material,assembly);
                return;
            }
            if (com.yashjit.scarlet.player.VisionPower.human(player)) {
                if (phased) collector.submitModelPart(arm,poseStack,RenderTypes.entityTranslucent(player.getSkin().body().texturePath()),
                        light,OverlayTexture.NO_OVERLAY,null,ARGB.white(.40F),0);
                return;
            }
            suitedArm.loadPose(arm.storePose());
            collector.submitModelPart(suitedArm, poseStack, phased ? RenderTypes.entityTranslucent(look.texture) : RenderTypes.armorCutoutNoCull(look.texture), light,
                    OverlayTexture.NO_OVERLAY, null, phased ? ARGB.white(.40F) : -1, 0);
            return;
        }
        var road = com.yashjit.scarlet.player.RoadAppearance.worn(player);
        CostumeView view = !coastal && road == null ? CostumeView.of(player, partialTick) : null;
        Identifier outfit = view == null ? Outfits.outfit(player, isSlim, partialTick) : null;
        if (road != null) outfit = CostumeRendering.roadOutfit(road, isSlim);
        if (SpeedLook.dressed(player)) outfit = SpeedLook.texture(player, SpeedAppearance.of(player).outfit(), isSlim, partialTick);
        PlayerModel model = isSlim ? slim : wide;
        if (coastal) outfit=CostumeRendering.trialTexture(trial,isSlim);
        else if (view == null && AgathaForm.worn(player)) {
            AgathaLook agatha = (isSlim ? agathaSlim : agathaWide).get(AgathaForm.of(player));
            model = agatha;
            outfit = agatha.texture;
        }
        if (view != null || outfit != null) {
            ModelPart costumeArm = right ? model.rightArm : model.leftArm;
            costumeArm.loadPose(arm.storePose());
            costumeArm.visible = true;
            (right ? model.rightSleeve : model.leftSleeve).visible = true;
            if (view != null) {
                var billyEra = view.style() == com.yashjit.scarlet.crown.CrownStyle.WICCAN ? Outfits.wornEra(player, partialTick) : null;
                poseStack.pushPose();
                if (WiccanSpells.ascended(player) && view.transforming() && view.suited()
                        && com.yashjit.scarlet.platform.Services.PLAYER_DATA.get(player).suited()) {
                    collector.submitModelPart(costumeArm, poseStack, ScarletRenderTypes.costume(view, isSlim, false, billyEra), light,
                            OverlayTexture.NO_OVERLAY, null, -1, 0);
                    poseStack.scale(1.006F, 1.003F, 1.006F);
                }
                collector.submitModelPart(costumeArm, poseStack, ScarletRenderTypes.costume(view, isSlim, WiccanSpells.ascended(player), billyEra), light,
                        OverlayTexture.NO_OVERLAY, null, ARGB.white(view.progress()), 0);
                if (view.hexMantle(player)) {
                    poseStack.scale(1.008F, 1.004F, 1.008F);
                    collector.submitModelPart(costumeArm, poseStack, ScarletRenderTypes.hexMantle(isSlim), light,
                            OverlayTexture.NO_OVERLAY, null, ARGB.white(view.progress()), 0);
                }
                poseStack.popPose();
            } else {
                collector.submitModelPart(costumeArm, poseStack, RenderTypes.armorCutoutNoCull(outfit), light,
                        OverlayTexture.NO_OVERLAY, null, -1, 0);
            }
        }

        if (blastColor >= 0) return;
        float intensity = MagicVisuals.armIntensity(player, side, partialTick);
        if (com.yashjit.scarlet.crown.CrownItem.isWearingCrown(player))
            intensity *= 1 - 0.63F * MagicVisuals.casting(player, partialTick);
        if (intensity > 0.01F || MagicVisuals.casting(player, partialTick) > 0.04F) {
            float time = (float) (minecraft.level.getGameTime() % 24000L) + partialTick;
            poseStack.pushPose();
            arm.translateAndRotate(poseStack);
            ArmMagic.rings(poseStack, collector, player, right, isSlim, partialTick, true);
            collector.submitCustomGeometry(poseStack, ScarletRenderTypes.pixel(), ArmMagic.arm(right, isSlim, time, intensity,
                    CorruptionClient.darkness(player), CostumeView.handColor(player, view)));
            poseStack.popPose();
        }
    }
}
