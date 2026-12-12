package com.yashjit.scarlet.client.costume;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.Scarlet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

final class DemiurgeRegalia {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Scarlet.id("demiurge_regalia"), "main");
    private static final Identifier TEXTURE = Scarlet.id("textures/entity/costume/demiurge_regalia.png");
    private final ModelPart mantle, diadem;

    DemiurgeRegalia(ModelPart baked) {
        mantle = baked.getChild("mantle");
        diadem = baked.getChild("diadem");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition mantle = mesh.getRoot().addOrReplaceChild("mantle", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition brow = mesh.getRoot().addOrReplaceChild("diadem", CubeListBuilder.create(), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            mantle.addOrReplaceChild("collar_" + side, CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-1.35F, -2.65F, -0.62F, 2.7F, 3.1F, 1.35F),
                    PartPose.offsetAndRotation(side * 2.9F, -0.17F, 2.35F, -0.28F, side * 0.35F, side * 0.32F));
            mantle.addOrReplaceChild("clasp_" + side, CubeListBuilder.create().texOffs(0, 21)
                    .addBox(-0.72F, -0.72F, -0.38F, 1.44F, 1.44F, 0.55F)
                    .texOffs(0, 42).addBox(-0.40F, -0.40F, -0.53F, 0.8F, 0.8F, 0.35F),
                    PartPose.offsetAndRotation(side * 3.12F, 1.23F, -2.85F, 0, side * -0.08F, 0.7854F));
            brow.addOrReplaceChild("pinion_" + side, CubeListBuilder.create().texOffs(0, 20)
                    .addBox(-0.47F, -2.65F, -0.29F, 0.94F, 3.0F, 0.65F)
                    .texOffs(5, 41).addBox(-0.26F, -1.78F, -0.38F, 0.52F, 1.80F, 0.36F),
                    PartPose.offsetAndRotation(side * 2.8F, -6.50F, -4.6F, -0.15F, -side * 0.23F, side * 0.41F));
        }
        brow.addOrReplaceChild("star", CubeListBuilder.create().texOffs(3, 21)
                .addBox(-0.75F, -0.75F, -0.33F, 1.5F, 1.5F, 0.66F)
                .texOffs(2, 41).addBox(-0.48F, -0.48F, -0.46F, 0.96F, 0.96F, 0.36F),
                PartPose.offsetAndRotation(0, -6.5F, -4.63F, 0, 0, 0.7854F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    void submit(PlayerModel model, CostumeView view, PoseStack pose, SubmitNodeCollector collector, int light, int overlay) {
        if (view.progress() < 0.72F) return;
        pose.pushPose();
        model.root().translateAndRotate(pose);
        pose.pushPose();
        model.body.translateAndRotate(pose);
        collector.submitModelPart(mantle, pose, RenderTypes.armorCutoutNoCull(TEXTURE), light, overlay, null);
        pose.popPose();
        if (view.suited() && view.progress() >= 0.84F) {
            model.head.translateAndRotate(pose);
            collector.submitModelPart(diadem, pose, RenderTypes.armorCutoutNoCull(TEXTURE), light, overlay, null);
        }
        pose.popPose();
    }
}
