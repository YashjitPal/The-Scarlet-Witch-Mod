package com.yashjit.scarlet.client.entity;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.client.costume.RoadAttire;
import com.yashjit.scarlet.entity.WanderingWitch;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class WanderingWitchRenderer extends MobRenderer<WanderingWitch,WanderingWitchRenderer.State,HumanoidModel<WanderingWitchRenderer.State>> {
    public static final class State extends HumanoidRenderState {
        Identifier robe;
        Identifier clasp;
        Identifier trialClothes;
        com.yashjit.scarlet.magic.TrialClothing trialLook;
        boolean casting;
        RoadWitch witch;
        com.yashjit.scarlet.player.RioForm rioForm;
    }

    public WanderingWitchRenderer(EntityRendererProvider.Context context) {
        super(context,new HumanoidModel<State>(context.bakeLayer(ModelLayers.PLAYER_SLIM)) {
            @Override public void setupAnim(State state) {
                super.setupAnim(state);
                if (state.witch == RoadWitch.RIO && !state.casting)
                    com.yashjit.scarlet.client.costume.RioProps.poseFlower(this,state);
                if (state.casting) {
                    rightArm.xRot = -1.25F + 0.07F * Mth.sin(state.ageInTicks * 0.24F);
                    leftArm.xRot = -0.88F;
                    rightArm.yRot = -0.24F;
                    leftArm.yRot = 0.36F;
                    leftArm.zRot = -0.20F;
                    if (state.witch == RoadWitch.LILIA) {
                        leftArm.xRot = -1.42F; leftArm.yRot = 0.64F;
                        rightArm.zRot = 0.48F*Mth.sin(state.ageInTicks*0.32F);
                    } else if (state.witch == RoadWitch.JEN) {
                        rightArm.xRot = -1.8F; rightArm.zRot = -0.35F;
                        leftArm.yRot = 0.80F;
                    } else if (state.witch == RoadWitch.ALICE) {
                        leftArm.xRot = -1.32F; leftArm.zRot = -0.7F;
                        rightArm.zRot = 0.56F;
                    }
                }
            }
        },0.42F);
        var attire = RoadAttire.bake(context.getModelSet());
        var storybook=com.yashjit.scarlet.client.costume.StorybookAttire.bake();
        addLayer(new net.minecraft.client.renderer.entity.layers.ItemInHandLayer<>(this));
        addLayer(new RenderLayer<>(this) {
            @Override public void submit(PoseStack poses, SubmitNodeCollector nodes, int light, State state, float yaw, float pitch) {
                if (state.clasp!=null) coloredCutoutModelCopyLayerRender(getParentModel(),state.clasp,poses,nodes,light,state,-1,1);
                if (state.trialClothes!=null) {
                    coloredCutoutModelCopyLayerRender(getParentModel(),state.trialClothes,poses,nodes,light,state,-1,1);
                    var details=storybook.get(state.trialLook);
                    if(details!=null && !state.isInvisible) nodes.submitModel(details,state,poses,
                            net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(details.texture),
                            light,net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(state,0),-1,null,state.outlineColor);
                    return;
                }
                if (state.witch!=null && !state.isInvisible) {
                    var details = attire.get(state.witch,state.rioForm);
                    nodes.submitModel(details,state,poses,net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(details.texture),
                            light,net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(state,0),-1,null,state.outlineColor);
                }
            }
        });
    }

    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State state) { return state.robe; }
    @Override public void extractRenderState(WanderingWitch witch, State state, float partial) {
        super.extractRenderState(witch,state,partial);
        int face = Math.floorMod(witch.getUUID().hashCode(),3);
        String name=(witch.gold() ? "gold_" : "teal_") + witch.tier() + (face==0 ? "" : "_" + face);
        state.robe=Scarlet.id("textures/entity/coven/" + name + ".png");
        if (witch.identity()!=null) {
            String look=witch.identity()==RoadWitch.RIO ? witch.rioForm().texture(com.yashjit.scarlet.client.fx.RoadFx.deathVisage(witch.getId())) : witch.identity().id;
            state.robe=Scarlet.id("textures/entity/road/"+look+"_slim.png");
        }
        state.clasp=witch.recruited() && witch.identity()==null ? Scarlet.id("textures/entity/coven/clasp_"
                +(witch.specialty()==WanderingWitch.Specialty.NATURE ? "nature" : "protection")+".png") : null;
        state.casting=witch.casting();
        state.witch=witch.identity();
        state.rioForm=witch.rioForm();
        state.trialClothes=null;
        state.trialLook=witch.trialClothing();
        if (witch.trialClothing()!=com.yashjit.scarlet.magic.TrialClothing.NONE) {
            var path=state.robe.getPath();
            state.robe=Scarlet.id("textures/entity/costume/coastal/faces/"+path.substring(path.lastIndexOf('/')+1));
            state.trialClothes=Scarlet.id("textures/entity/costume/coastal/"+witch.trialClothing().getSerializedName()+"_slim.png");
            state.clasp=null;
        }
        if (state.witch == RoadWitch.RIO) com.yashjit.scarlet.client.costume.RioProps.thirdPerson(witch,state);
        state.speedValue=1;
    }
}
