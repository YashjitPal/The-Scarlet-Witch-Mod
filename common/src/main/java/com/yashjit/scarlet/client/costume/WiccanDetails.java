package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.platform.ClientPlatform;
import com.yashjit.scarlet.player.WiccanOutfit;
import java.util.EnumMap;
import java.util.List;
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

final class WiccanDetails extends PlayerModel {
    private static final List<WiccanOutfit> STYLES = List.of(WiccanOutfit.ROAD, WiccanOutfit.ASGARDIAN, WiccanOutfit.STARFIELD);
    private static final Identifier TEXTURE = Scarlet.id("textures/entity/costume/wiccan/details.png");
    private static final Identifier REVEAL = Scarlet.id("textures/entity/costume/wiccan/details_reveal.png");
    private final WiccanOutfit outfit;

    private WiccanDetails(ModelPart root, WiccanOutfit outfit) {
        super(root, false);
        this.outfit = outfit;
    }

    static RenderType material() { return RenderTypes.entityCutoutDissolve(TEXTURE, REVEAL); }

    private static ModelLayerLocation location(WiccanOutfit outfit) {
        return new ModelLayerLocation(Scarlet.id("wiccan/" + outfit.getSerializedName()), "main");
    }

    static void register(ClientPlatform platform) {
        for (var outfit : STYLES) platform.registerLayerDefinition(location(outfit), () -> layer(outfit));
    }

    static EnumMap<WiccanOutfit, WiccanDetails> bake(EntityModelSet models) {
        var result = new EnumMap<WiccanOutfit, WiccanDetails>(WiccanOutfit.class);
        for (var outfit : STYLES) result.put(outfit, new WiccanDetails(models.bakeLayer(location(outfit)), outfit));
        return result;
    }

    private static LayerDefinition layer(WiccanOutfit outfit) {
        var mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        var body = mesh.getRoot().clearRecursively().getChild("body");
        switch (outfit) {
            case ROAD -> {
                part(body, "notebook", 0, 0, 4, 5, 1, -2.65f, 8.8f, 2.73f, 0.08f, -0.35f, -0.13f);
                part(body, "charm", 12, 0, 1, 2, 1, 0.45f, 3, -2.62f, -0.05f, 0, 0.31f);
            }
            case ASGARDIAN -> {
                for (int side : new int[]{-1, 1}) {
                    part(body, "brooch" + side, 16, 0, 3, 3, 1, side * 2.55f, 1.1f, -2.82f, 0, side * 0.1f, 0);
                    part(body, "scarf_fold" + side, 28, 0, 4, 3, 2, side * 1.85f, -0.5f, 0.95f, 0.18f, side * 0.4f, side * 0.15f);
                }
            }
            case STARFIELD -> {
                var knot = part(body, "knot", 42, 0, 3, 3, 2, 3.18f, 8.1f, -1.99f, 0, 0.26f, -0.19f);
                part(knot, "silk", 0, 12, 3, 7, 1, 0.08f, 2.25f, -0.17f, -0.19f, -0.21f, -0.13f);
                part(knot, "ribbon", 10, 12, 2, 5, 1, -1.0f, 2.15f, -0.45f, -0.21f, 0.12f, 0.3f);
            }
            default -> throw new IllegalArgumentException(outfit.toString());
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static PartDefinition part(PartDefinition parent, String name, int u, int v, int w, int h, int d,
                                       float x, float y, float z, float pitch, float yaw, float roll) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(-w / 2f, 0, -d / 2f, w, h, d),
                PartPose.offsetAndRotation(x, y, z, pitch, yaw, roll));
    }

    @Override public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        if (outfit == WiccanOutfit.STARFIELD) {
            var knot = body.getChild("knot");
            float step = Math.max(0, leftLeg.xRot);
            knot.getChild("silk").xRot -= 0.55f * step;
            knot.getChild("ribbon").zRot += 0.11f * step + 0.04f * Mth.sin(state.ageInTicks * 0.08f);
        }
    }
}
