package com.yashjit.scarlet.client.entity;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.hex.Outfits;
import com.yashjit.scarlet.entity.SalemWitch;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class SalemRenderer extends MobRenderer<SalemWitch, SalemRenderer.State, HumanoidModel<SalemRenderer.State>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Scarlet.id("salem_habit"), "main");
    public static final class State extends HumanoidRenderState {
        Identifier robe;
        boolean hunting;
        float idlePhase;
    }

    public static LayerDefinition habit() {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE,0);
        var root = mesh.getRoot();
        root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0)
                .addBox(-4,-8,-4,8,8,8,new CubeDeformation(-0.47F)),PartPose.ZERO);
        for (String arm : new String[]{"left_arm","right_arm"}) {
            int hand = arm.equals("left_arm") ? 1 : -1;
            root.getChild(arm).addOrReplaceChild("sleeve", CubeListBuilder.create()
                            .texOffs(0,82).addBox(-2.30F,-0.25F,-2.44F,4.6F,5.25F,4.88F)
                            .texOffs(23,82).addBox(-2.55F,4.75F,-2.62F,5.1F,4.8F,5.24F),
                    PartPose.offset(hand,0,0));
        }
        root.getChild("body").addOrReplaceChild("clasp",CubeListBuilder.create().texOffs(52,81)
                .addBox(-1,0,-0.34F,2,2,0.68F),PartPose.offsetAndRotation(0.6F,3.7F,-4.7F,0,0,0.64F));
        return LayerDefinition.create(mesh,128,128);
    }

    public SalemRenderer(EntityRendererProvider.Context context) {
        super(context,new HumanoidModel<State>(SalemHabit.dress(context.bakeLayer(LAYER))) {
            @Override public void setupAnim(State state) {
                super.setupAnim(state);
                float stride = Math.min(1,state.walkAnimationSpeed);
                var skirt=body.getChild("skirt");
                skirt.xRot = 0.012F + stride*(0.055F + 0.032F*Mth.cos(state.walkAnimationPos*0.64F));
                skirt.zRot = 0.011F*Mth.sin(state.ageInTicks*0.08F + state.idlePhase) + stride*0.035F*Mth.sin(state.walkAnimationPos*0.64F);
                leftLeg.xRot *= 0.29F;
                rightLeg.xRot *= 0.29F;
                head.yRot *= 0.62F;
                head.xRot = 0.035F + head.xRot*0.54F;
                float fold = state.hunting ? 0.46F : 1.0F;
                rightArm.xRot = rightArm.xRot*(1-fold) - 0.84F*fold;
                leftArm.xRot = leftArm.xRot*(1-fold) - 0.68F*fold;
                rightArm.zRot -= 0.70F*fold;
                leftArm.zRot += 0.69F*fold;
            }
        },0.4F);
    }
    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State state) { return state.robe; }
    @Override public void extractRenderState(SalemWitch witch, State state, float partial) {
        super.extractRenderState(witch,state,partial);
        var era = Outfits.localEra(witch, partial);
        String period = era == null ? "" : era.getSerializedName() + "/";
        state.robe = Scarlet.id("textures/entity/salem/" + period + witch.member.id + ".png");
        state.hunting = witch.isAggressive();
        state.idlePhase = witch.getId() & 31;
        state.speedValue = 1;
    }
}
