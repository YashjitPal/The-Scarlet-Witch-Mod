package com.yashjit.scarlet.client.costume;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.platform.ClientPlatform;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import java.util.EnumMap;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

final class VisionLook extends PlayerModel {
    final Identifier texture;
    final Identifier lightMap;
    private final ModelPart mantle;
    private final ModelPart fold;
    private final ModelPart hem;

    static final ModelLayerLocation PLAYER_HEAD = new ModelLayerLocation(Scarlet.id("vision_player_head"), "main");

    private VisionLook(EntityModelSet models, Outfit outfit, boolean slim) {
        super(models.bakeLayer(layerId(outfit, slim)), slim);
        String path = "textures/entity/costume/vision/" + outfit.id;
        texture = Scarlet.id(path + (slim ? "_slim" : "") + ".png");
        lightMap = Scarlet.id(path + "_light.png");
        mantle = body.getChild("mantle");
        fold = mantle.getChild("fold");
        hem = fold.getChild("hem");
        pleats(mantle, 0);
        pleats(fold, 1);
        pleats(hem, 2);
    }

    private static ModelLayerLocation layerId(Outfit outfit, boolean slim) {
        return new ModelLayerLocation(Scarlet.id(outfit.id + (slim ? "_slim" : "")), "main");
    }

    VisionAssembly.Material material(Identifier skin, int light, int overlay, int tint, int accent, boolean phased) {
        return new VisionAssembly.Material(net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(skin),
                phased ? net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture)
                        : net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(texture),
                net.minecraft.client.renderer.rendertype.RenderTypes.eyes(lightMap),light,overlay,tint,accent);
    }

    static void register(ClientPlatform platform) {
        platform.registerLayerDefinition(PLAYER_HEAD, () -> {
            var mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
            mesh.getRoot().retainPartsAndChildren(java.util.Set.of("head"));
            return LayerDefinition.create(mesh, 64, 64);
        });
        for (Outfit outfit : Outfit.values()) {
            platform.registerLayerDefinition(layerId(outfit, false), () -> layer(outfit, false));
            platform.registerLayerDefinition(layerId(outfit, true), () -> layer(outfit, true));
        }
    }

    static EnumMap<Outfit, VisionLook> bake(EntityModelSet models, boolean slim) {
        var looks = new EnumMap<Outfit, VisionLook>(Outfit.class);
        for (Outfit outfit : Outfit.values()) looks.put(outfit, new VisionLook(models, outfit, slim));
        return looks;
    }

    private static LayerDefinition layer(Outfit outfit, boolean slim) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        boolean quest = outfit == Outfit.QUEST;
        boolean white = outfit == Outfit.WHITE;
        if (outfit == Outfit.SYNTHEZOID) synthezoid(root, slim);
        for (int side : new int[]{-1, 1}) {
            if (quest) {
                PartDefinition arm = root.getChild(side < 0 ? "right_arm" : "left_arm");
                float center = side * (slim ? 0.5F : 1.0F);
                plate(arm, "cuff", 20, 72, 4, 3, 4, center, 6.67F, 0,
                        0, 0, 0, slim ? 0.90F : 1.15F, 1.22F, 1.15F);
                plate(body, "collar_" + side, 50, 72, 2, 3, 3, side * 3.89F, -0.35F, 2.27F,
                        -0.28F, side * 0.37F, side * 0.32F, 0.43F, 0.94F, 0.99F);
            }
            if (white) {
                plate(body, "chest_inlay_" + side, 56, 64, 1, 4, 1, side * 1.65F, 2.29F, -2.28F,
                        0, 0, side * 0.82F, 0.48F, 0.82F, 0.20F);
            }
        }
        if (quest) plate(body, "chest_diamond", 40, 64, 2, 2, 1, 0, 3.30F, -2.31F,
                0, 0, Mth.PI / 4, 0.90F, 0.90F, 0.26F);
        PartDefinition mantle = cape(body, "mantle", 84, 0.15F, 2.30F);
        PartDefinition fold = cape(mantle, "fold", 94, 7.0F, 0);
        cape(fold, "hem", 104, 7.0F, 0);
        return LayerDefinition.create(mesh, 64, 128);
    }

    private static PartDefinition cape(PartDefinition parent, String name, int v, float y, float z) {
        CubeListBuilder strips = CubeListBuilder.create();
        for (int i = 0; i < 7; i++) {
            strips.texOffs(i * 7, v).addBox(-7 + i * 2, 0, 0, 2, 7, 1);
        }
        return parent.addOrReplaceChild(name, strips, PartPose.offset(0, y, z));
    }

    private static void synthezoid(PartDefinition root, boolean slim) {
        var head = root.getChild("head");
        var body = root.getChild("body");
        plate(head, "bezel", 0, 64, 2, 2, 1, 0, -6.32F, -4.06F,
                0, 0, Mth.PI / 4, 0.66F, 0.66F, 0.19F);
        plate(head, "inset", 10, 64, 2, 2, 1, 0, -6.32F, -4.20F,
                0, 0, Mth.PI / 4, 0.51F, 0.51F, 0.19F);
        for (int side : new int[]{-1, 1}) {
            var arm = root.getChild(side < 0 ? "right_arm" : "left_arm");
            plate(head, "temple_" + side, 18, 64, 1, 3, 5, side * 4.04F, -4.47F, 0.40F,
                    -0.17F, 0, 0, 0.26F, 0.62F, 0.74F);
            plate(arm, "cuff", 20, 72, 4, 3, 4, side * (slim ? 0.5F : 1.0F), 6.67F, 0,
                    0, 0, 0, slim ? 0.80F : 1.05F, 1.02F, 1.06F);
            plate(body, "clasp_" + side, 36, 72, 2, 3, 1, side * 2.03F, 0.95F, -2.07F,
                    0, 0, side * 0.93F, 0.52F, 0.98F, 0.29F);
            plate(body, "clasp_flute_" + side, 45, 72, 1, 3, 1, side * 0.43F, 3.03F, -2.12F,
                    0, 0, side * 0.19F, 0.35F, 0.69F, 0.26F);
        }
        plate(body, "clasp_point", 45, 72, 1, 3, 1, 0, 3.70F, -2.16F,
                0, 0, 0, 0.43F, 0.89F, 0.30F);
    }

    // Adjacent strips share a fold line. Its width and relief continue across each animated joint.
    private static void pleats(ModelPart panel, int row) {
        panel.visit(new PoseStack(), (pose, path, index, cube) -> {
            if (!path.isEmpty()) return;
            for (int i = 0; i < cube.polygons.length; i++) {
                ModelPart.Vertex[] vertices = cube.polygons[i].vertices();
                for (int j = 0; j < vertices.length; j++) {
                    var v = vertices[j];
                    float t = (row + v.y() / 7) / 3;
                    float u = v.x() / 7;
                    int edge = Math.round((v.x() + 7) * 0.5F);
                    float pleat = (edge % 2 == 0 ? 0.16F : 0.92F) * (0.48F + t);
                    float z = v.z() * 0.18F + pleat - u * u * (0.28F + 0.52F * t);
                    vertices[j] = new ModelPart.Vertex(u * (4.9F + 3.2F * t), v.y(), z, v.u(), v.v());
                }
                var a = vertices[0]; var b = vertices[1]; var c = vertices[2];
                Vector3f normal = new Vector3f(b.x()-a.x(), b.y()-a.y(), b.z()-a.z())
                        .cross(c.x()-a.x(), c.y()-a.y(), c.z()-a.z()).normalize();
                cube.polygons[i] = new ModelPart.Polygon(vertices, normal);
            }
        });
    }

    private static void plate(PartDefinition parent, String name, int u, int v, int w, int h, int d,
                              float x, float y, float z, float pitch, float yaw, float roll, float sx, float sy, float sz) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(-w / 2F, -h / 2F, -d / 2F, w, h, d),
                new PartPose(x, y, z, pitch, yaw, roll, sx, sy, sz));
    }

    @Override
    public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        var appearance = ((CostumeRendering.VisionState) state).scarlet$visionAppearance();
        head.visible = appearance != null && appearance.mask();
        // These layers carry the suit's own eyes, mouth and armor, independent of skin settings.
        hat.visible = jacket.visible = leftSleeve.visible = rightSleeve.visible = true;
        leftPants.visible = rightPants.visible = true;
        float breeze = state.ageInTicks * 0.078F;
        float walk = Math.max(0, Math.max(rightLeg.xRot, leftLeg.xRot));
        float lift = Math.clamp(state.capeLean * 0.012F + state.capeFlap * 0.005F, 0, 0.88F);
        float sway = Math.clamp(state.capeLean2 * 0.005F, -0.30F, 0.30F);
        mantle.xRot = 0.14F + Math.max(walk * 0.56F, lift) + (state.isCrouching ? 0.28F : 0);
        mantle.yRot = sway * 0.45F;
        fold.xRot = 0.065F + lift * 0.12F + Mth.sin(breeze) * 0.025F;
        fold.zRot = sway * 0.23F;
        hem.xRot = 0.055F + Mth.sin(breeze - 0.8F) * (0.036F + 0.055F * lift);
        hem.yRot = sway * 0.49F;
    }
}
