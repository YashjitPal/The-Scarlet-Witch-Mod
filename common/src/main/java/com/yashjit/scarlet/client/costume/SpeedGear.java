package com.yashjit.scarlet.client.costume;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.player.SpeedAppearance.Outfit;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

final class SpeedGear extends PlayerModel {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Scarlet.id("speed_gear"), "main");
    static final Identifier TEXTURE = Scarlet.id("textures/entity/costume/speed/gear.png");
    private final ModelPart collar, guard, bag;

    SpeedGear(ModelPart root) {
        super(root, false);
        collar = body.getChild("collar");
        guard = body.getChild("guard");
        bag = body.getChild("bag");
    }

    static LayerDefinition layer() {
        var mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        var body = mesh.getRoot().clearRecursively().getChild("body");
        var collar = body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3, -0.6f, 1.9f, 6, 2, 1), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            collar.addOrReplaceChild("fold" + side, CubeListBuilder.create().texOffs(16, 0)
                    .addBox(-1, 0, -0.5f, 2, 3, 1), PartPose.offsetAndRotation(side * 1.7f, -0.22f, -2.61f, 0, 0, side * 0.43f));
        }
        var guard = body.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(0, 10)
                .addBox(-1.5f, 1, 2.15f, 3, 7, 1), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            guard.addOrReplaceChild("rib" + side, CubeListBuilder.create().texOffs(12, 10)
                    .addBox(-1, 0, -0.5f, 2, 5, 1), PartPose.offsetAndRotation(side * 2.5f, 1.4f, 2.59f, 0, 0, side * 0.22f));
        }
        var bag = body.addOrReplaceChild("bag", CubeListBuilder.create().texOffs(0, 24)
                .addBox(-3.5f, -0.5f, 0, 7, 5, 3), PartPose.offsetAndRotation(0.8f, 6.75f, 2.2f, 0, 0, -0.15f));
        bag.addOrReplaceChild("flap", CubeListBuilder.create().texOffs(24, 24)
                .addBox(-3.5f, -0.7f, 2.69f, 7, 3, 1), PartPose.ZERO);
        bag.addOrReplaceChild("buckle", CubeListBuilder.create().texOffs(42, 24)
                .addBox(0.6f, 0.8f, 3.49f, 2, 2, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        var speed = (SpeedLook.Pose) state;
        Outfit outfit = speed.scarlet$speedAppearance().outfit();
        collar.visible = outfit == Outfit.RELAY;
        guard.visible = outfit == Outfit.SILVERLINE;
        bag.visible = outfit == Outfit.COURIER;
        bag.xRot += speed.scarlet$stride() * (0.06f + 0.05f * net.minecraft.util.Mth.sin(state.walkAnimationPos * 1.35f));
    }
}
