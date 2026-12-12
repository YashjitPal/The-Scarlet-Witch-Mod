package com.yashjit.scarlet.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.entity.StarkAI;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

public final class StarkAIRenderer extends MobRenderer<StarkAI,HumanoidRenderState,HumanoidModel<HumanoidRenderState>> {
    private final Identifier skin;
    private final StarkAI.Identity identity;
    public StarkAIRenderer(EntityRendererProvider.Context ctx,StarkAI.Identity identity) {
        super(ctx,new HumanoidModel<>(wardrobe(identity).bakeRoot()),.37F);
        this.identity=identity;
        skin=Scarlet.id("textures/entity/mindspace/"+identity.id+".png");
    }
    private static LayerDefinition wardrobe(StarkAI.Identity id) {
        var mesh=PlayerModel.createMesh(CubeDeformation.NONE,false);
        var head=mesh.getRoot().getChild("head");
        var body=mesh.getRoot().getChild("body");
        switch (id) {
            case JARVIS -> body.addOrReplaceChild("tie",CubeListBuilder.create().texOffs(64,0)
                    .addBox(-.65F,.5F,-2.3F,1.3F,4,.35F),PartPose.ZERO);
            case FRIDAY -> {
                head.addOrReplaceChild("waves",CubeListBuilder.create().texOffs(64,0)
                        .addBox(-4.25F,-3,1,1.6F,5.3F,3.4F).addBox(2.65F,-3,1,1.6F,5.3F,3.4F)
                        .addBox(-3.5F,-2,3.4F,7,4,1.2F),PartPose.ZERO);
                body.addOrReplaceChild("belt",CubeListBuilder.create().texOffs(64,20)
                        .addBox(-4.1F,7.3F,-2.15F,8.2F,1.1F,4.3F).texOffs(100,0)
                        .addBox(-.95F,7.2F,-2.35F,1.9F,1.3F,.24F),PartPose.ZERO);
            }
            case EDITH -> {
                var goggles=CubeListBuilder.create().texOffs(64,0).addBox(-4.15F,-6.7F,-4.1F,8.3F,1.6F,8.2F);
                for (float x : new float[]{-3.5F,.4F}) goggles.texOffs(64,20).addBox(x,-7.35F,-4.55F,3.1F,2.4F,.8F)
                        .texOffs(100,0).addBox(x+.4F,-6.95F,-4.66F,2.3F,1.5F,.3F);
                head.addOrReplaceChild("goggles",goggles,PartPose.ZERO);
                head.addOrReplaceChild("pinned_hair",CubeListBuilder.create().texOffs(100,30)
                        .addBox(-2.5F,-4.4F,3.65F,5,3.8F,2.3F)
                        .addBox(-3.98F,-4.5F,-3.9F,.85F,3.9F,1.4F),PartPose.ZERO);
                body.addOrReplaceChild("rig",CubeListBuilder.create().texOffs(64,0)
                        .addBox(-3.7F,0,-2.36F,1.6F,9,.5F).addBox(2.1F,0,-2.36F,1.6F,9,.5F)
                        .texOffs(64,20).addBox(-3.85F,4,-2.67F,1.9F,1.55F,.45F)
                        .addBox(2,4,-2.67F,1.9F,1.55F,.45F),PartPose.ZERO);
                body.addOrReplaceChild("neckerchief",CubeListBuilder.create().texOffs(64,44)
                        .addBox(-2.5F,-.4F,-2.25F,5,1.35F,3.5F).addBox(.2F,.7F,-2.5F,1.7F,1.9F,.45F),PartPose.ZERO);
            }
            case DUM_E,U -> body.addOrReplaceChild("tool_roll",CubeListBuilder.create().texOffs(64,0)
                    .addBox(2.7F,8.2F,-1.7F,2,3.3F,2.6F).texOffs(64,20)
                    .addBox(3.3F,6.7F,-.6F,.55F,2,1),PartPose.ZERO);
            case ULTRON -> {
                head.addOrReplaceChild("hat",CubeListBuilder.create().texOffs(64,0)
                        .addBox(-4.85F,-6.25F,-4.8F,9.7F,.75F,9.6F)
                        .addBox(-4.08F,-9.1F,-3.9F,8.16F,3.1F,7.8F),PartPose.ZERO);
                head.addOrReplaceChild("beard",CubeListBuilder.create().texOffs(64,20)
                        .addBox(-3.4F,-1.55F,-4.25F,6.8F,2.85F,2)
                        .addBox(-2.65F,1,-4.1F,5.3F,1.55F,1.9F)
                        .addBox(-1.7F,2.3F,-3.7F,3.4F,1.1F,1.5F),PartPose.ZERO);
                var spectacles=CubeListBuilder.create().texOffs(100,30)
                        .addBox(-.85F,-3.95F,-4.17F,1.7F,.35F,.27F);
                for (float x : new float[]{-3.55F,.55F}) {
                    spectacles.addBox(x+.45F,-4.65F,-4.19F,2.1F,.35F,.27F)
                            .addBox(x+.45F,-2.55F,-4.19F,2.1F,.35F,.27F)
                            .addBox(x,-4.35F,-4.19F,.38F,1.9F,.27F)
                            .addBox(x+2.62F,-4.35F,-4.19F,.38F,1.9F,.27F);
                }
                head.addOrReplaceChild("spectacles",spectacles,PartPose.ZERO);
            }
        }
        return LayerDefinition.create(mesh,128,64);
    }
    @Override protected void scale(HumanoidRenderState state,PoseStack poses) {
        if (identity==StarkAI.Identity.DUM_E) poses.scale(1.15F,1.04F,1.13F);
        if (identity==StarkAI.Identity.U) poses.scale(.93F,.96F,.93F);
    }
    @Override public HumanoidRenderState createRenderState() { return new HumanoidRenderState(); }
    @Override public boolean shouldRender(StarkAI ai,net.minecraft.client.renderer.culling.Frustum frustum,
                                          double x,double y,double z,float partial) {
        return !com.yashjit.scarlet.client.fx.MindspaceStorm.missingFrame(ai.getId()) && super.shouldRender(ai,frustum,x,y,z,partial);
    }
    @Override public Identifier getTextureLocation(HumanoidRenderState state) { return skin; }
    @Override public void extractRenderState(StarkAI ai,HumanoidRenderState state,float partial) {
        super.extractRenderState(ai,state,partial);
        state.speedValue=1;
    }
}
