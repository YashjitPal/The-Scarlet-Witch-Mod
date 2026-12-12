package com.yashjit.scarlet.client.entity;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.WuCurse;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class WuCurseRenderer extends MobRenderer<WuCurse,WuCurseRenderer.State,WuCurseRenderer.Model> {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(Scarlet.id("wu_curse"),"main");
    private static final Identifier SKIN=Scarlet.id("textures/entity/wu_curse.png");
    public WuCurseRenderer(EntityRendererProvider.Context context) { super(context,new Model(context.bakeLayer(LAYER)),.42F); }
    public static final class State extends LivingEntityRenderState { int poseId,wounds; }
    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State state) { return SKIN; }
    @Override protected int getBlockLightLevel(WuCurse curse,net.minecraft.core.BlockPos pos) {
        return Math.max(super.getBlockLightLevel(curse,pos),curse.flightPose()==WuCurse.BANISH ? 15 : 11);
    }
    @Override public void extractRenderState(WuCurse curse,State state,float partial) {
        super.extractRenderState(curse,state,partial);
        state.poseId=curse.flightPose();
        state.wounds=curse.wounds();
    }
    private static PartDefinition piece(PartDefinition parent,String name,int u,int v,float x,float y,float z,
            float w,float h,float d,float pitch,float roll) {
        return parent.addOrReplaceChild(name,CubeListBuilder.create().texOffs(u,v).addBox(-w/2,0,-d/2,w,h,d),
                PartPose.offsetAndRotation(x,y,z,pitch,0,roll));
    }
    public static LayerDefinition layer() {
        var mesh=new MeshDefinition();
        var body=mesh.getRoot().addOrReplaceChild("body",CubeListBuilder.create()
                .texOffs(32,0).addBox(-4.5F,-10,-3,9,8,6).texOffs(32,17).addBox(-2.8F,-3,-2.2F,5.6F,6,4.4F)
                .texOffs(54,18).addBox(-3.5F,2,-2.4F,7,4,5),PartPose.offset(0,9,0));
        var head=body.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-8,-4,8,8,7)
                .texOffs(66,0).addBox(-1,-4,-5,2,3,2).texOffs(0,18).addBox(-4.4F,-8.6F,-3.6F,8.8F,2.4F,8)
                .texOffs(0,32).addBox(-4.2F,-7,2.2F,8.4F,14,2.5F),PartPose.offset(0,-10,-1));
        piece(head,"jaw",74,0,0,-1.4F,-3,5.8F,2.3F,3.5F,.16F,0);
        for (int s:new int[]{-1,1}) {
            String side=s<0?"r":"l";
            piece(head,side+"lock",0,32,s*3.9F,-6.8F,-1,2.1F,13,3,-.11F,-s*.07F);
            piece(head,side+"strand",12,33,s*3.1F,-7.4F,-3.8F,1.4F,8.3F,1.3F,-.08F,s*.12F);
            for (int i=0;i<3;i++) piece(body,side+"rib"+i,40,32,s*(2.6F-i*.22F),-7+i*1.7F,-2.9F,
                    3.6F,1.1F,1.0F,0,-s*.18F);
            var arm=piece(body,side+"arm",64,32,s*4.2F,-9.5F,0,3,8,3,-.17F,-s*.95F);
            var wrist=piece(arm,"forearm",78,32,0,7.1F,0,2.2F,9,2.2F,.28F,-s*1.2F);
            piece(wrist,"hook",94,32,0,8,0,1.2F,3,1.4F,-.48F,s*.35F);
            // The membrane has its own wrist pivot, so folding it never stretches the painted fingers.
            var wing=body.addOrReplaceChild(side+"wing",CubeListBuilder.create().mirror(s<0)
                    .texOffs(0,64).addBox(s<0?-25:0,-12,-.4F,25,25,1),
                    PartPose.offset(s*17,-10.7F,-.8F));
            piece(wing,"spar",64,43,s*.5F,0,0,1.4F,18,1.5F,0,-s*2.12F);
            var thigh=piece(body,side+"thigh",62,48,s*2.25F,4,-.5F,3.6F,8,4,-.69F,-s*.26F);
            var shin=piece(thigh,"shin",79,49,0,7,0,2.5F,8,2.5F,1.16F,0);
            piece(shin,"foot",92,49,0,7,-.5F,2.5F,2.5F,4,.2F,0);
        }
        return LayerDefinition.create(mesh,128,128);
    }
    static final class Model extends EntityModel<State> {
        final ModelPart body,head;
        final ModelPart[] wings,arms;
        Model(ModelPart root) {
            super(root);
            body=root.getChild("body"); head=body.getChild("head");
            wings=new ModelPart[]{body.getChild("rwing"),body.getChild("lwing")};
            arms=new ModelPart[]{body.getChild("rarm"),body.getChild("larm")};
        }
        @Override public void setupAnim(State state) {
            super.setupAnim(state);
            float beat=Mth.sin(state.ageInTicks*(.17F+state.wounds*.017F));
            boolean dive=state.poseId==WuCurse.DIVE, warn=state.poseId==WuCurse.WARN;
            boolean reel=state.poseId==WuCurse.RECOIL || state.poseId==WuCurse.BANISH;
            body.xRot=dive?.84F:reel?-.24F:.22F;
            head.xRot=-body.xRot+.06F*beat;
            body.zRot=reel?.08F*Mth.sin(state.ageInTicks*.6F):0;
            head.getChild("jaw").xRot=warn || reel ? .58F:.19F+.07F*beat;
            for (int i=0;i<2;i++) {
                int s=2*i-1;
                float lift=warn?-.22F:dive?.1F:beat*.26F;
                arms[i].zRot+=s*lift;
                // Track the wrist as the whole arm lifts.
                float angle=-s*.95F+s*lift;
                wings[i].x=s*4.2F-7.1F*Mth.sin(angle)-8.6F*Mth.sin(angle-s*1.2F);
                wings[i].y=-9.5F+7.1F*Mth.cos(angle)+8.6F*Mth.cos(angle-s*1.2F);
                wings[i].zRot=s*(lift+(reel?-.19F:0));
                wings[i].yRot=-s*(dive?.98F:warn?.65F:.17F+.13F*beat);
            }
        }
    }
}
