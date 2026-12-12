package com.yashjit.scarlet.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.decor.EngineBearing;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class EngineRenderer implements BlockEntityRenderer<EngineBearing.Bearing,EngineRenderer.State> {
    private static final RenderType SURFACE = RenderTypes.entitySolid(Scarlet.id("textures/entity/mindspace_engine.png"));
    private final ModelPart wheel, rod, piston;

    public EngineRenderer(BlockEntityRendererProvider.Context context) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var hub = root.addOrReplaceChild("wheel",CubeListBuilder.create()
                .texOffs(0,32).addBox(-3,-3,-1,6,6,5)
                .texOffs(0,0).addBox(-2,3,1,4,4,4),PartPose.ZERO);
        for (int i=0;i<16;i++) {
            var segment = CubeListBuilder.create().texOffs(0,32).addBox(-3.3F,13,-2,6.6F,2.6F,4)
                    .texOffs(0,0).addBox(-3.25F,14.5F,1.99F,6.5F,1,0.55F);
            if (i%2==0) segment.texOffs(32,0).addBox(-1,1,-1,2,12,2)
                    .texOffs(0,0).addBox(-1.5F,11,0,3,2,2);
            hub.addOrReplaceChild("rim"+i,segment,PartPose.rotation(0,0,(float)(i*Math.PI/8)));
        }
        root.addOrReplaceChild("rod",CubeListBuilder.create().texOffs(0,0).addBox(-1,0,0,2,17,1.5F)
                .texOffs(0,32).addBox(-2,-2,-.5F,4,4,3),PartPose.ZERO);
        root.addOrReplaceChild("piston",CubeListBuilder.create().texOffs(0,32).addBox(-1,0,0,2,14,2)
                .texOffs(0,0).addBox(-2,-1,-.5F,4,3,3),PartPose.ZERO);
        var parts=LayerDefinition.create(mesh,64,64).bakeRoot();
        wheel=parts.getChild("wheel"); rod=parts.getChild("rod"); piston=parts.getChild("piston");
    }
    public static final class State extends BlockEntityRenderState { float angle; }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(EngineBearing.Bearing bearing,State state,float partial,Vec3 camera,
                                             ModelFeatureRenderer.@Nullable CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(bearing,state,partial,camera,overlay);
        var level=bearing.getLevel();
        state.angle=((level==null ? 0 : level.getGameTime()%72)+partial)*5
                + Math.floorMod(bearing.getBlockPos().getX(),2)*90;
    }
    @Override public void submit(State s,PoseStack poses,SubmitNodeCollector out,CameraRenderState camera) {
        poses.pushPose();
        poses.translate(.5F,.55F,.53F);
        poses.pushPose();
        poses.rotateDegrees(Axis.ZP,s.angle);
        out.submitModelPart(wheel,poses,SURFACE,s.lightCoords,OverlayTexture.NO_OVERLAY,null);
        poses.popPose();
        double theta=Math.toRadians(s.angle);
        double crankX=-5*Math.sin(theta), crankY=5*Math.cos(theta);
        double rise=Math.sqrt(17*17-crankX*crankX);
        poses.pushPose();
        poses.translate(crankX/16,(crankY)/16,.27);
        poses.rotateDegrees(Axis.ZP,(float)Math.toDegrees(Math.atan2(crankX,rise)));
        out.submitModelPart(rod,poses,SURFACE,s.lightCoords,OverlayTexture.NO_OVERLAY,null);
        poses.popPose();
        poses.translate(0,(crankY+rise)/16,.27);
        out.submitModelPart(piston,poses,SURFACE,s.lightCoords,OverlayTexture.NO_OVERLAY,null);
        poses.popPose();
    }
}
