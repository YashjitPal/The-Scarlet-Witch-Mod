package com.yashjit.scarlet.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.client.render.Pixels;
import com.yashjit.scarlet.entity.WundagoreGuardian;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class WundagoreGuardianRenderer extends MobRenderer<WundagoreGuardian, WundagoreGuardianRenderer.State, WundagoreGuardianRenderer.Model> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Scarlet.id("wundagore_guardian"), "main");
    private static final Identifier SKIN = Scarlet.id("textures/entity/wundagore_guardian.png");

    public WundagoreGuardianRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(LAYER)), 1.04F);
        addLayer(new ChargingBolt(this));
    }

    public static final class State extends LivingEntityRenderState {
        float strike;
        boolean aggressive;
        float throwAge;
        float bow;
        int orbSeed;
    }

    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State state) { return SKIN; }

    @Override
    public void extractRenderState(WundagoreGuardian guardian, State state, float partialTick) {
        super.extractRenderState(guardian, state, partialTick);
        state.strike = guardian.getSwingAnimation(partialTick);
        state.aggressive = guardian.isAggressive();
        state.throwAge = guardian.throwAge(partialTick);
        state.bow = guardian.bowAmount(partialTick);
        state.orbSeed = guardian.getId();
    }

    @Override
    protected void scale(State state, PoseStack pose) {
        pose.scale(1.18F, 1.13F, 1.16F);
    }

    private static final class ChargingBolt extends RenderLayer<State, Model> {
        ChargingBolt(WundagoreGuardianRenderer renderer) { super(renderer); }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yaw, float pitch) {
            float age = state.throwAge;
            if (state.isInvisible || age < 4 || age >= WundagoreGuardian.RELEASE_TICK) return;
            var model = getParentModel();
            model.setupAnim(state);
            pose.pushPose();
            model.root().translateAndRotate(pose);
            model.torso.translateAndRotate(pose);
            Vector3f core = corePosition(thrust(age));
            pose.translate(core.x / 16, core.y / 16, core.z / 16);
            float radius = 1 + 4.3F * ease(age, 4, 23) + 0.5F * thrust(age);
            float phase = age * 0.38F + state.orbSeed;
            GlowPass.submitPixels(collector, pose, (p, buffer) -> {
                var sprite = new PixelSprite(p, 0, 0, 0, Pixels.SIZE * 0.72F);
                int extent = Mth.ceil(radius + 1);
                for (int x = -extent; x < extent; x++) {
                    for (int y = -extent; y < extent; y++) {
                        float dx = x + 0.5F, dy = y + 0.5F;
                        float r = Mth.sqrt(dx * dx + dy * dy) / radius;
                        float curl = Mth.cos((float) Math.atan2(dy, dx) * 2 + 5 * r - phase);
                        if (r > 0.93F + 0.12F * curl) continue;
                        float heat = 1 - r + 0.20F * curl;
                        int shade = heat > 0.79F ? Pixels.HOT : heat > 0.56F ? Pixels.PINK
                                : heat > 0.32F ? Pixels.BRIGHT : heat > 0.12F ? Pixels.SCARLET : Pixels.CRIMSON;
                        sprite.cell(x, y, Pixels.opaque(shade), 1);
                    }
                }
                sprite.draw(buffer);
            });
            pose.popPose();
        }
    }

    private static float ease(float time, float from, float to) {
        float t = Math.clamp((time - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float thrust(float age) {
        return ease(age, WundagoreGuardian.RELEASE_TICK - 5, WundagoreGuardian.RELEASE_TICK);
    }

    // Torso-local model pixels. Both palms orbit this point until they push the bolt forward.
    private static Vector3f corePosition(float push) {
        return new Vector3f(-1.3F * (1 - push), -8, -12.5F - 13.5F * push);
    }

    public static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var torso = root.addOrReplaceChild("torso", CubeListBuilder.create()
                .texOffs(0,0).addBox(-9,-15,-5,18,14,10)
                .texOffs(0,28).addBox(-6,-3,-4,12,9,8), PartPose.offset(0,-4,0));
        var head = torso.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(64,0).addBox(-5,-9,-5,10,9,9)
                .texOffs(98,48).addBox(-3,-3,-6,6,3,2), PartPose.offset(0,-14,-2));
        root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(0,28).addBox(-7,-1,-4,14,6,9), PartPose.ZERO);
        for (int side : new int[]{-1,1}) {
            String name = side < 0 ? "right" : "left";
            for (int rib=0; rib<3; rib++) {
                part(torso, name+"_rib_"+rib, 67,76, side*(5-rib*.55F), -12+rib*4, -4.7F,
                        10-rib*2,3,4, 0,0,-side*0.34F);
            }
            part(head,name+"_brow",67,76,side*2.8F,-5.8F,-5.3F,6,2,3,0,0,-side*.28F);
            part(head,name+"_eye",103,61,side*2.6F,-4.9F,-5.3F,2,1,1,0,0,-side*.25F);
            part(head,name+"_fang",109,68,side*2,-2.6F,-6.4F,1,2,1,-.1F,0,0);
            for (int fin=0;fin<3;fin++) {
                part(head,name+"_crest_"+fin,65,88,side*(2.9F+fin*.9F),-8.1F+fin*2.7F,-1+fin,
                        3,7-fin,5,-.40F,0,side*(.42F+fin*.16F));
                part(head,name+"_tip_"+fin,95,86,side*(4.4F+fin*1.1F),-10.8F+fin*3.2F,fin,
                        2,4-fin,3,-.45F,0,side*.6F);
            }
            var arm = torso.addOrReplaceChild(name+"_arm", CubeListBuilder.create()
                    .texOffs(52,26).addBox(-5,-2,-5,10,8,10)
                    .texOffs(4,50).addBox(-3,4,-3.5F,6,9,7), PartPose.offset(side*11,-14,0));
            part(arm,"pauldron",53,27,side*1.5F,-2,0,10,5,10,0,0,-side*.22F);
            var forearm = arm.addOrReplaceChild("forearm",CubeListBuilder.create()
                    .texOffs(33,50).addBox(-4.5F,-1,-4,9,10,8),PartPose.offset(0,12,0));
            var hand = forearm.addOrReplaceChild("hand",CubeListBuilder.create()
                    .texOffs(0,28).addBox(-3,-1,-3.5F,6,4,7),PartPose.offset(0,9,0));
            for (int claw=0;claw<3;claw++)
                part(hand,"claw_"+claw,95,86,-2.2F+2.2F*claw,4,-2,1.5F,4,2,-.28F,0,0);
            var leg = root.addOrReplaceChild(name+"_leg", CubeListBuilder.create()
                    .texOffs(0,74).addBox(-4,0,-4,8,10,8),PartPose.offset(side*5.4F,2,0));
            part(leg,"knee",67,76,0,10,-3,6,5,4,-.20F,0,0);
            var shin = leg.addOrReplaceChild("shin", CubeListBuilder.create()
                    .texOffs(34,75).addBox(-3.5F,-1,-3.5F,7,11,7), PartPose.offset(0,10,0));
            var foot = shin.addOrReplaceChild("foot", CubeListBuilder.create()
                    .texOffs(0,97).addBox(-4,-2,-6,8,4,10), PartPose.offset(0,10,0));
            for (int toe=0;toe<3;toe++)
                part(foot,"toe_"+toe,95,86,-2.5F+toe*2.5F,1,-6.0F,2,2,3,0,0,0);
        }
        return LayerDefinition.create(mesh,128,128);
    }

    private static void part(PartDefinition parent, String name, int u, int v, float x, float y, float z,
                             float w, float h, float d, float pitch, float yaw, float roll) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u,v).addBox(-w/2,-h/2,-d/2,w,h,d),
                PartPose.offsetAndRotation(x,y,z,pitch,yaw,roll));
    }

    static final class Model extends EntityModel<State> {
        private final ModelPart torso, head, rightArm, leftArm, rightLeg, leftLeg;
        Model(ModelPart root) {
            super(root);
            torso = root.getChild("torso");
            head = torso.getChild("head");
            rightArm = torso.getChild("right_arm");
            leftArm = torso.getChild("left_arm");
            rightLeg = root.getChild("right_leg");
            leftLeg = root.getChild("left_leg");
        }
        @Override public void setupAnim(State s) {
            super.setupAnim(s);
            float stride = Mth.cos(s.walkAnimationPos*.47F)*Math.min(1,s.walkAnimationSpeed);
            float breath = Mth.sin(s.ageInTicks*.067F);
            float strike = Mth.sin((float)Math.PI * Mth.sqrt(s.strike));
            torso.xRot = .085F + .016F*breath + (s.aggressive ? .08F : 0);
            torso.xScale = 1.07F;
            torso.yRot = .08F*stride - .34F*strike;
            head.xRot = -.06F + s.xRot*Mth.DEG_TO_RAD*.64F;
            head.yRot = s.yRot*Mth.DEG_TO_RAD*.77F;
            rightLeg.xRot = .56F*stride; leftLeg.xRot = -.56F*stride;
            rightArm.xRot = -.17F - .37F*stride - 1.6F*strike;
            leftArm.xRot = -.17F + .37F*stride + .23F*strike;
            rightArm.zRot = .115F; leftArm.zRot = -.115F;
            rightArm.getChild("forearm").xRot = -.21F - .02F*breath - .30F*strike;
            leftArm.getChild("forearm").xRot = -.21F - .02F*breath;
            if (s.bow > 0 && s.throwAge < 0) kneel(s.bow);
            if (s.throwAge < 0) return;
            float weight = ease(s.throwAge, 0, 5) * (1 - ease(s.throwAge, WundagoreGuardian.RELEASE_TICK + 3, WundagoreGuardian.THROW_TICKS));
            float push = thrust(s.throwAge);
            float turn = Mth.TWO_PI * ease(s.throwAge, 5, WundagoreGuardian.RELEASE_TICK - 7);
            torso.xRot = Mth.lerp(weight, torso.xRot, -0.07F * (1 - push));
            torso.yRot = Mth.lerp(weight, torso.yRot, -0.09F * Mth.sin(turn));
            head.xRot += 0.12F * weight * (1 - push);
            rightLeg.xRot += weight * (0.12F - 0.22F * push);
            leftLeg.xRot -= weight * (0.10F - 0.18F * push);
            rollHand(rightArm, -1, turn, push, weight);
            rollHand(leftArm, 1, turn, push, weight);
        }

        private void kneel(float weight) {
            // Fold the front thigh while keeping its shin vertical and sole flat.
            // Lower the hips by the height lost at the front knee.
            float thigh = 1.40F * weight;
            float drop = 10 * (1 - Mth.cos(thigh));
            root().getChild("hips").y += drop;
            rightLeg.y += drop;
            leftLeg.y += drop;
            rightLeg.xRot = -thigh;
            rightLeg.getChild("shin").xRot = thigh;
            leftLeg.xRot = -0.12F * weight;
            leftLeg.getChild("shin").xRot = 1.72F * weight;
            leftLeg.getChild("shin").getChild("foot").xRot = -0.63F * weight;
            torso.y += drop;
            torso.xRot = Mth.lerp(weight, torso.xRot, 1.00F);
            torso.yRot *= 1 - weight;
            head.xRot = Mth.lerp(weight, head.xRot, 0.35F);
            head.yRot *= 1 - weight;
            rightArm.xRot = Mth.lerp(weight, rightArm.xRot, -0.84F);
            leftArm.xRot = Mth.lerp(weight, leftArm.xRot, -1.13F);
            rightArm.getChild("forearm").xRot -= 0.32F * weight;
            leftArm.getChild("forearm").xRot -= 0.12F * weight;
        }

        private static void rollHand(ModelPart arm, int side, float turn, float push, float weight) {
            var forearm = arm.getChild("forearm");
            var hand = forearm.getChild("hand");
            // Opposite points on a tilted circle. At the end of the roll the right claw covers the core
            // from above and the left cups it from below. Both open towards the target on release.
            var outward = new Vector3f(0.8F * Mth.sin(turn), Mth.cos(turn), 0.6F * Mth.sin(turn)).mul(side);
            var fingers = new Vector3f(-side, 0, -0.30F);
            fingers.fma(-fingers.dot(outward), outward).normalize();
            var wrist = corePosition(0).fma(5.9F, outward).fma(-2.8F, fingers);
            wrist.lerp(new Vector3f(side * 6.4F, -8, -19.2F), push);

            var palmRotation = handRotation(fingers, outward);
            var releaseNormal = new Vector3f(side * 0.35F, -0.15F, 1).normalize();
            var releaseFingers = new Vector3f(-side, -0.2F, 0);
            releaseFingers.fma(-releaseFingers.dot(releaseNormal), releaseNormal).normalize();
            palmRotation.slerp(handRotation(releaseFingers, releaseNormal), push);

            // Solve the shoulder and elbow to reach the wrist, keeping the elbows out past the ribs.
            var reach = wrist.sub(arm.x, arm.y, arm.z);
            float distance = Math.min(reach.length(), 20.99F);
            reach.normalize();
            var bend = new Vector3f(side, 0.55F, 0);
            bend.fma(-bend.dot(reach), reach).normalize();
            float along = (12 * 12 - 9 * 9 + distance * distance) / (2 * distance);
            var elbow = new Vector3f(reach).mul(along).fma(Mth.sqrt(12 * 12 - along * along), bend);
            var lower = reach.mul(distance).sub(elbow).normalize();
            var upperRotation = new Quaternionf().rotationTo(0, 1, 0, elbow.x / 12, elbow.y / 12, elbow.z / 12);
            var lowerRotation = new Quaternionf().rotationTo(0, 1, 0, lower.x, lower.y, lower.z);
            blendRotation(arm, upperRotation, weight);
            blendRotation(forearm, upperRotation.conjugate().mul(lowerRotation), weight);
            blendRotation(hand, lowerRotation.conjugate().mul(palmRotation), weight);
        }

        private static Quaternionf handRotation(Vector3f fingers, Vector3f outward) {
            return new Matrix3f().setColumn(0, fingers.cross(outward, new Vector3f()))
                    .setColumn(1, fingers).setColumn(2, outward).getNormalizedRotation(new Quaternionf());
        }

        private static void blendRotation(ModelPart part, Quaternionf rotation, float weight) {
            var angles = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot)
                    .slerp(rotation, weight).getEulerAnglesZYX(new Vector3f());
            part.setRotation(angles.x, angles.y, angles.z);
        }
    }
}
