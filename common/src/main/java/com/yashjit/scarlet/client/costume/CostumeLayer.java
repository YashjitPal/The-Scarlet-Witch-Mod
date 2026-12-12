package com.yashjit.scarlet.client.costume;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.client.render.ScarletRenderTypes;
import com.yashjit.scarlet.client.hex.Outfits;
import com.yashjit.scarlet.crown.CrownStyle;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.entity.DreamBody;
import com.yashjit.scarlet.magic.WiccanSpells;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.player.AgathaForm;
import com.yashjit.scarlet.player.VisionAppearance;
import com.yashjit.scarlet.player.WandaAppearance;
import com.yashjit.scarlet.player.WiccanOutfit;
import com.yashjit.scarlet.player.SpeedAppearance;
import com.yashjit.scarlet.player.WandaAppearance.Outfit;
import java.util.EnumMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;

/**
 * Draws the costume and cape on players. Both dissolve in and out with the transformation; their tint alpha carries
 * the progress to the dissolve shader.
 */
public final class CostumeLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    private final CostumeModel wide;
    private final CostumeModel slim;
    private final CostumeModel roadWide;
    private final CostumeModel roadSlim;
    private final RoadAttire.Wardrobe attire;
    private final EnumMap<com.yashjit.scarlet.magic.TrialClothing,StorybookAttire> storybook=StorybookAttire.bake();
    private final PlayerCapeModel cape;
    private final DemiurgeRegalia regalia;
    private final EnumMap<WiccanOutfit, WiccanDetails> wiccanDetails;
    private final SpeedGear speedGear;
    private final EnumMap<Outfit, WandaDetails> wanda;
    private final EnumMap<AgathaForm, AgathaLook> agathaWide;
    private final EnumMap<AgathaForm, AgathaLook> agathaSlim;
    private final EnumMap<VisionAppearance.Outfit, VisionLook> visionWide;
    private final EnumMap<VisionAppearance.Outfit, VisionLook> visionSlim;
    private final PlayerModel visionPlayerHead;

    public CostumeLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models) {
        super(parent);
        this.wide = new CostumeModel(models.bakeLayer(CostumeModels.WIDE), false);
        this.slim = new CostumeModel(models.bakeLayer(CostumeModels.SLIM), true);
        this.roadWide = new CostumeModel(models.bakeLayer(CostumeModels.WIDE), false, true);
        this.roadSlim = new CostumeModel(models.bakeLayer(CostumeModels.SLIM), true, true);
        this.attire = RoadAttire.bake(models);
        this.cape = new PlayerCapeModel(models.bakeLayer(CostumeModels.CAPE));
        this.regalia = new DemiurgeRegalia(models.bakeLayer(DemiurgeRegalia.LAYER));
        this.wiccanDetails = WiccanDetails.bake(models);
        this.speedGear = new SpeedGear(models.bakeLayer(SpeedGear.LAYER));
        this.wanda = WandaDetails.bake(models);
        this.agathaWide = AgathaLook.bake(models, false);
        this.agathaSlim = AgathaLook.bake(models, true);
        this.visionWide = VisionLook.bake(models, false);
        this.visionSlim = VisionLook.bake(models, true);
        this.visionPlayerHead = new PlayerModel(models.bakeLayer(VisionLook.PLAYER_HEAD), false);
        FirstPersonCostume.bake(models);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(state.id);
        Player illusion = entity instanceof net.minecraft.world.entity.decoration.Mannequin ? com.yashjit.scarlet.client.fx.AgathaFx.doubleOf(state.id) : null;
        if (state.isInvisible || !(entity instanceof Player || entity instanceof DreamBody || illusion != null)) {
            return;
        }
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean isSlim = state.skin.model() == PlayerModelType.SLIM;
        if (entity instanceof Player player) {
            var trial=com.yashjit.scarlet.magic.TrialClothing.visibleOn(player);
            if (trial!=com.yashjit.scarlet.magic.TrialClothing.NONE) {
                collector.submitModel(isSlim ? slim : wide,state,poseStack,RenderTypes.armorCutoutNoCull(CostumeRendering.trialTexture(trial,isSlim)),
                        light,LivingEntityRenderer.getOverlayCoords(state,0),-1,null,state.outlineColor);
                var details=storybook.get(trial);
                if(details!=null) collector.submitModel(details,state,poseStack,RenderTypes.armorCutoutNoCull(details.texture),
                        light,LivingEntityRenderer.getOverlayCoords(state,0),-1,null,state.outlineColor);
                return;
            }
        }
        {
            Player player = entity instanceof Player wearer ? wearer : null;
            var appearance = ((CostumeRendering.VisionState) state).scarlet$visionAppearance();
            boolean phased = player != null && com.yashjit.scarlet.player.VisionPhase.active(player);
            int bodyTint = phased ? ARGB.white(.40F) : -1;
            if (phased && appearance==null && com.yashjit.scarlet.player.VisionPower.human(player)) {
                collector.submitModel(getParentModel(),state,poseStack,RenderTypes.entityTranslucent(state.skin.body().texturePath()),
                        light,LivingEntityRenderer.getOverlayCoords(state,0),bodyTint,null,state.outlineColor);
                return;
            }
            if (player != null && player == minecraft.player) {
                com.yashjit.scarlet.client.fx.MindspacePassage.submitFace(poseStack, collector, getParentModel(), player,
                        appearance != null && appearance.mask());
            }
            if (appearance != null) {
                VisionLook look = (isSlim ? visionSlim : visionWide).get(appearance.outfit());
                int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
                float assembly = player == null ? -1 : com.yashjit.scarlet.client.fx.VisionFx.assembly(player,appearance,partialTick);
                if (assembly >= 0) {
                    look.setupAnim(state);
                    var material = look.material(state.skin.body().texturePath(),light,overlay,bodyTint,appearance.outfit().color,phased);
                    poseStack.pushPose();
                    getParentModel().root().translateAndRotate(poseStack);
                    (isSlim ? VisionAssembly.SLIM : VisionAssembly.WIDE).body(poseStack,collector,getParentModel(),look,
                            material,appearance.mask(),assembly);
                    poseStack.popPose();
                    return;
                }
                collector.submitModel(look, state, poseStack, phased ? RenderTypes.entityTranslucent(look.texture) : RenderTypes.armorCutoutNoCull(look.texture),
                        light, overlay, bodyTint, null, state.outlineColor);
                if (appearance.mask()) {
                    int glow = (int)(202 + 25 * Mth.sin(state.ageInTicks * 0.085F));
                    collector.submitModel(look, state, poseStack, RenderTypes.eyes(look.lightMap),
                            LightCoordsUtil.FULL_BRIGHT, overlay, ARGB.color(255, glow, glow, glow), null, 0);
                } else {
                    collector.submitModel(visionPlayerHead, state, poseStack, RenderTypes.entityTranslucent(state.skin.body().texturePath()),
                            light, overlay, bodyTint, null, state.outlineColor);
                }
                return;
            }
        }
        if (entity instanceof Player player) {
            var road = ((RoadWardrobe.State) state).scarlet$roadAppearance();
            if (road != null) {
                collector.submitModel(isSlim ? roadSlim : roadWide, state, poseStack,
                        RenderTypes.armorCutoutNoCull(CostumeRendering.roadOutfit(road, isSlim)),
                        light, LivingEntityRenderer.getOverlayCoords(state, 0), -1, null, state.outlineColor);
                var details = attire.get(road.outfit());
                collector.submitModel(details,state,poseStack,RenderTypes.armorCutoutNoCull(details.texture),
                        light,LivingEntityRenderer.getOverlayCoords(state,0),-1,null,state.outlineColor);
                return;
            }
        }
        if (entity instanceof Player runner && ((SpeedLook.Pose) state).scarlet$speedSuit()) {
            var outfit = ((SpeedLook.Pose) state).scarlet$speedAppearance().outfit();
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
            collector.submitModel(isSlim ? slim : wide, state, poseStack, RenderTypes.armorCutoutNoCull(SpeedLook.texture(runner, outfit, isSlim, partialTick)),
                    light, overlay, -1, null, state.outlineColor);
            if (outfit != SpeedAppearance.Outfit.CLASSIC) collector.submitModel(speedGear, state, poseStack,
                    RenderTypes.armorCutoutNoCull(SpeedGear.TEXTURE), light, overlay, -1, null, state.outlineColor);
            return;
        }
        CostumeView view = entity instanceof Player player ? CostumeView.of(player, partialTick) : entity instanceof DreamBody body ? CostumeView.of(body) : null;
        WandaDetails.State wandaState = (WandaDetails.State) state;
        WandaAppearance preview = wandaState.scarlet$preview();
        if (preview != null) view = new CostumeView(CrownStyle.WITCH, 1, 1, true, preview, WiccanOutfit.CLASSIC);
        boolean ascended = entity instanceof Player player && WiccanSpells.ascended(player);
        WiccanOutfit billyPreview = ((WiccanWardrobe.Preview)state).scarlet$wiccanPreview();
        if (billyPreview != null) {
            ascended = billyPreview == WiccanOutfit.DEMIURGE;
            view = new CostumeView(CrownStyle.WICCAN, 1, 1, true, WandaAppearance.DEFAULT, billyPreview);
        }
        CrownStyle style = view != null ? view.style() : entity instanceof Player player ? CrownItem.wornStyle(player) : null;
        WiccanOutfit billy = view != null ? view.wiccan() : style == CrownStyle.WICCAN && entity instanceof Player p
                ? WiccanOutfit.of(p) : WiccanOutfit.CLASSIC;
        var billyEra = style == CrownStyle.WICCAN && billy == WiccanOutfit.CLASSIC && entity instanceof Player wearer
                ? Outfits.wornEra(wearer, partialTick) : null;
        Outfit outfit = view != null ? view.wanda().outfit() : style == CrownStyle.WITCH && entity instanceof Player p
                ? WandaAppearance.of(p).outfit() : Outfit.SCARLET;
        boolean hasCape = (style != CrownStyle.WITCH || outfit == Outfit.SCARLET || outfit == Outfit.HALLOWEEN)
                && (style != CrownStyle.WICCAN || billy != WiccanOutfit.ROAD || ascended);
        if (style != null && hasCape && (billyEra == null || ascended) && !state.chestEquipment.has(DataComponents.GLIDER)) {
            MagicCloak.submit(cape, state, poseStack, collector, style, outfit, billy, ascended, view == null ? 0 : view.progress(),
                    entity instanceof Player player ? player : null, partialTick, minecraft.level.getRainLevel(partialTick), light,
                    LivingEntityRenderer.getOverlayCoords(state, 0));
        }
        if (view == null) {
            Player player = entity instanceof Player wearer ? wearer : illusion;
            if (player != null && AgathaForm.worn(player)) {
                if (illusion != null) com.yashjit.scarlet.client.fx.ManifestationFx.face(poseStack, collector, getParentModel(), illusion, partialTick);
                AgathaForm form = AgathaForm.of(player);
                ((AgathaLook.Pose)state).scarlet$setAgathaHair(AgathaForm.styledHair(player));
                AgathaLook model = (isSlim ? agathaSlim : agathaWide).get(form);
                int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
                collector.submitModel(model, state, poseStack, RenderTypes.armorCutoutNoCull(model.texture),
                        light, overlay, -1, null, state.outlineColor);
                if (form == AgathaForm.FINALE) {
                    float casting = com.yashjit.scarlet.client.magic.MagicVisuals.casting(player, partialTick);
                    int shine = (int) (92 + 22 * Mth.sin(state.ageInTicks * 0.075F) + 132 * casting);
                    collector.submitModel(model, state, poseStack, RenderTypes.eyes(AgathaLook.EMBROIDERY), LightCoordsUtil.FULL_BRIGHT,
                            overlay, ARGB.color(255, shine, shine, shine), null, 0);
                }
            }
            return;
        }
        int tint = ARGB.white(view.progress());
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        if (ascended) regalia.submit(getParentModel(), view, poseStack, collector, light, overlay);
        poseStack.pushPose();
        if (ascended && view.transforming() && view.suited() && entity instanceof Player p
                && com.yashjit.scarlet.platform.Services.PLAYER_DATA.get(p).suited()) {
            collector.submitModel(isSlim ? slim : wide, state, poseStack, ScarletRenderTypes.costume(view, isSlim, false, billyEra),
                    light, overlay, -1, null, state.outlineColor);
            poseStack.scale(1.006F, 1.003F, 1.006F);
        }
        collector.submitModel(isSlim ? slim : wide, state, poseStack, ScarletRenderTypes.costume(view, isSlim, ascended, billyEra),
                light, overlay, tint, null, state.outlineColor);
        WiccanDetails details = wiccanDetails.get(billy);
        if (style == CrownStyle.WICCAN && !ascended && details != null)
            collector.submitModel(details, state, poseStack, WiccanDetails.material(), light, overlay, tint, null, state.outlineColor);
        if (style == CrownStyle.WITCH && (outfit != Outfit.SCARLET || view.wanda().hair())) {
            wandaState.scarlet$setWandaHair(view.wanda().hair());
            WandaDetails wandaLook = wanda.get(outfit);
            collector.submitModel(wandaLook, state, poseStack, wandaLook.material(), light, overlay, tint, null, state.outlineColor);
        }
        if (entity instanceof Player p && view.hexMantle(p)) {
            poseStack.scale(1.008F, 1.004F, 1.008F);
            collector.submitModel(isSlim ? slim : wide, state, poseStack, ScarletRenderTypes.hexMantle(isSlim),
                    light, overlay, tint, null, state.outlineColor);
        }
        poseStack.popPose();
    }
}
