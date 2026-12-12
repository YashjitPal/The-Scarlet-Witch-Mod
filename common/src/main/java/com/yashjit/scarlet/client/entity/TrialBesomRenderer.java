package com.yashjit.scarlet.client.entity;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.TrialBesom;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public final class TrialBesomRenderer extends MobRenderer<TrialBesom,LivingEntityRenderState,EntityModel<LivingEntityRenderState>> {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(Scarlet.id("trial_besom"),"main");
    public TrialBesomRenderer(EntityRendererProvider.Context ctx) {
        super(ctx,new EntityModel<LivingEntityRenderState>(ctx.bakeLayer(LAYER)){},.23F);
    }
    public LivingEntityRenderState createRenderState() { return new LivingEntityRenderState(); }
    public Identifier getTextureLocation(LivingEntityRenderState s) { return Scarlet.id("textures/entity/trial_besom.png"); }
    public static LayerDefinition layer() {
        var mesh=new MeshDefinition(); var root=mesh.getRoot();
        root.addOrReplaceChild("branch",CubeListBuilder.create().texOffs(0,0).addBox(-1,19,-17,2,2,27)
                .texOffs(0,32).addBox(-2,18,6,4,4,3),PartPose.ZERO);
        for (int i=-3;i<=3;i++) root.addOrReplaceChild("twig"+i,CubeListBuilder.create().texOffs(16,32)
                .addBox(-.8F,0,0,1.6F,1.5F,11-Math.abs(i)),PartPose.offsetAndRotation(i*.45F,20+Math.abs(i)*.3F,8,-.12F,i*.095F,0));
        return LayerDefinition.create(mesh,64,64);
    }
}
