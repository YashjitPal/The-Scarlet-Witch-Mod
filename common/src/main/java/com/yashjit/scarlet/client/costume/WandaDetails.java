package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.anim.CastPoseState;
import com.yashjit.scarlet.client.platform.ClientPlatform;
import com.yashjit.scarlet.player.WandaAppearance;
import com.yashjit.scarlet.player.WandaAppearance.Outfit;
import java.util.EnumMap;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public final class WandaDetails extends PlayerModel {
    public interface State {
        @Nullable WandaAppearance scarlet$preview();
        void scarlet$setPreview(WandaAppearance preview);
        boolean scarlet$wandaHair();
        void scarlet$setWandaHair(boolean enabled);
    }

    private static final String DIRECTORY = "textures/entity/costume/wanda/";
    private static final Identifier REVEAL = Scarlet.id(DIRECTORY + "details_reveal.png");
    private final Outfit outfit;
    private final RenderType material;

    private WandaDetails(ModelPart root, Outfit outfit) {
        super(root, false);
        this.outfit = outfit;
        material = RenderTypes.entityCutoutDissolve(Scarlet.id(DIRECTORY + outfit.getSerializedName() + "_details.png"), REVEAL);
    }

    RenderType material() { return material; }

    private static ModelLayerLocation layerId(Outfit outfit) {
        return new ModelLayerLocation(Scarlet.id("wanda/" + outfit.getSerializedName()), "main");
    }

    static void register(ClientPlatform platform) {
        for (Outfit outfit : Outfit.values()) platform.registerLayerDefinition(layerId(outfit), () -> layer(outfit));
    }

    static EnumMap<Outfit, WandaDetails> bake(EntityModelSet models) {
        var looks = new EnumMap<Outfit, WandaDetails>(Outfit.class);
        for (Outfit outfit : Outfit.values()) looks.put(outfit, new WandaDetails(models.bakeLayer(layerId(outfit)), outfit));
        return looks;
    }

    private static LayerDefinition layer(Outfit outfit) {
        var mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        var root = mesh.getRoot().clearRecursively();
        var head = root.getChild("head");
        head.addOrReplaceChild("parting", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.54f)), PartPose.ZERO);
        var body = root.getChild("body");
        for (int side : new int[]{-1, 1}) {
            waves(head, outfit, side);
            var leg = root.getChild(side < 0 ? "right_leg" : "left_leg");
            switch (outfit) {
                case SOKOVIA -> {
                    piece(body, "lapel" + side, 0, 18, 2, 5, 1, side * 2.75f, 0.1f, -2.63f,
                            -0.03f, side * 0.12f, side * 0.23f, 1, 1, 0.48f);
                    piece(leg, "vent", 10, 20, 4, 8, 1, side * 0.34f, -0.5f, 2.54f,
                            0.13f, side * 0.10f, -side * 0.045f, 1.16f, 1, 0.7f);
                    piece(leg, "side_seam", 32, 20, 1, 7, 4, side * 2.48f, -0.52f, 0.55f,
                            0.12f, 0, -side * 0.08f, 0.7f, 1, 1);
                }
                case HALLOWEEN -> {
                    piece(body, "collar" + side, 42, 20, 3, 3, 1, side * 2.8f, -1.95f, 2.02f,
                            0.24f, side * 0.64f, side * 0.30f, 1, 1, 0.65f);
                    piece(body, "clasp" + side, 52, 18, 2, 2, 1, side * 2.65f, 0.75f, -2.66f,
                            0, 0, 0.78f, 0.62f, 0.62f, 0.47f);
                }
                case WUNDAGORE -> {
                    piece(body, "pauldron" + side, 0, 35, 3, 2, 5, side * 3.2f, -0.53f, 0,
                            0, 0, side * 0.16f, 1, 0.65f, 1.04f);
                    piece(body, "rib" + side, 0, 18, 2, 5, 1, side * 2.55f, 3.18f, -2.63f,
                            0, side * 0.07f, side * 0.42f, 0.76f, 1.15f, 0.5f);
                    piece(leg, "tabard", 10, 20, 4, 8, 1, side * 0.2f, -0.7f, -2.71f,
                            -0.10f, side * 0.10f, -side * 0.045f, 1.03f, side < 0 ? 1.02f : 0.78f, 0.7f);
                    var train = piece(body, "train" + side, 10, 20, 4, 8, 1, side * 2.25f, 11.15f, 2.75f,
                            0.27f, side * 0.3f, -side * 0.13f, 1.14f, 0.85f, 0.78f);
                    piece(train, "hem", 22, 20, 4, 4, 1, 0, 7.76f, 0, 0.14f, 0, 0, 1, 1, 1);
                }
                case SCARLET -> { }
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void waves(PartDefinition head, Outfit outfit, int side) {
        boolean brushed = outfit == Outfit.HALLOWEEN;
        boolean loose = outfit == Outfit.WUNDAGORE;
        float fall = brushed ? 0.70f : outfit == Outfit.SOKOVIA ? 1.05f : 0.88f;
        // Leave the front plane of the tiara clear. The temple waves turn toward the cheeks below its arms.
        piece(head, "sweep" + side, 52, 0, 3, 3, 2, side * 1.3f, -8.36f, -2.65f,
                0.14f, side * 0.26f, -side * (brushed ? 1.13f : 0.92f), 1.0f, 1.1f, 0.96f);
        var temple = piece(head, "temple" + side, 32, 0, 3, 4, 3, side * 3.95f,
                -6.8f + (side < 0 ? 0.35f : 0), -1.12f, -0.18f, side * 0.16f,
                -side * (brushed ? 0.53f : loose ? 0.32f : 0.14f), brushed ? 0.95f : 0.78f, 0.93f, 0.82f);
        var bend = piece(temple, "bend", 32, 0, 3, 4, 3, 0, 3.24f, -0.05f,
                -0.31f, side * 0.22f, side * (brushed ? 0.97f : 0.42f), 0.92f, fall, 0.91f);
        piece(bend, "curl", 44, 0, 2, 4, 2, 0, 3.42f, 0, 0.64f, -side * 0.23f,
                -side * (brushed ? 1.12f : 0.63f), 1.08f, brushed ? 0.7f : 1.08f, 1);
        // Two overlapping ribbons per side fill the nape without welding the hair to the shoulders.
        for (int row = 0; row < 2; row++) {
            float x = side * (row == 0 ? 3.55f : 1.18f);
            var wave = piece(head, "back" + side + "_" + row, 32, 0, 3, 4, 3, x,
                    -5.0f - row * 0.32f, row == 0 ? 2.83f : 3.78f,
                    0.16f, 0.09f * side, -side * (loose ? 0.24f : 0.11f), 1.02f, 1, 0.78f);
            var lower = piece(wave, "lower", 32, 0, 3, 4, 3, 0, 3.42f, 0, -0.21f,
                    side * 0.22f, side * (brushed ? 0.72f : 0.32f), 0.92f, fall + row * 0.11f, 0.95f);
            piece(lower, "end", 44, 0, 2, 4, 2, 0, 3.42f, 0, 0.25f, -side * 0.14f,
                    -side * (loose ? 0.78f : 0.51f), 1.15f, brushed ? 0.55f : loose ? 1.45f : 1.02f, 1.02f);
        }
    }

    private static PartDefinition piece(PartDefinition parent, String name, int u, int v, int w, int h, int d,
                                        float x, float y, float z, float pitch, float yaw, float roll,
                                        float sx, float sy, float sz) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(-w / 2f, 0, -d / 2f, w, h, d),
                new PartPose(x, y, z, pitch, yaw, roll, sx, sy, sz));
    }

    @Override public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        head.visible = ((State)state).scarlet$wandaHair();
        float breeze = Mth.sin(state.ageInTicks * 0.072f) * 0.035f;
        float lift = ((CastPoseState)state).scarlet$levitate();
        for (int side = -1; side <= 1; side += 2) {
            var lower = head.getChild("back" + side + "_0").getChild("lower");
            lower.zRot += side * (breeze + 0.16f * lift);
            if (outfit == Outfit.WUNDAGORE) {
                var train = body.getChild("train" + side);
                train.xRot += Math.max(0, Math.max(leftLeg.xRot, rightLeg.xRot)) * 0.65f + 0.32f * lift;
                train.getChild("hem").xRot += 0.13f * lift + side * breeze;
            }
        }
    }
}
