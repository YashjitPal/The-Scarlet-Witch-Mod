package com.yashjit.scarlet.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.RoadHatch;
import com.yashjit.scarlet.magic.RoadClearance;
import com.yashjit.scarlet.magic.RoadFrameCollision;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;

public final class RoadHatchRenderer extends EntityRenderer<RoadHatch, RoadHatchRenderer.State> {
    private static final Identifier LID = Scarlet.id("textures/entity/road_hatch.png");
    private final WeakHashMap<RoadHatch, List<RoadClearance>> disintegrating = new WeakHashMap<>();
    public RoadHatchRenderer(EntityRendererProvider.Context context) { super(context); }

    public static final class State extends EntityRenderState {
        float opening, yaw;
        float age, doorAge;
        List<RoadClearance> cells;
        boolean underside;
    }
    @Override public State createRenderState() { return new State(); }
    static State openFrame(Vec3 center, float yaw, boolean underside, int light) {
        var state = new State();
        state.entityType = com.yashjit.scarlet.registry.ScarletEntities.ROAD_HATCH.get();
        state.x = center.x;
        state.y = center.y;
        state.z = center.z;
        state.yaw = yaw;
        state.opening = 1;
        state.doorAge = 1000;
        state.cells = List.of();
        state.underside = underside;
        state.lightCoords = light;
        return state;
    }
    @Override public void extractRenderState(RoadHatch hatch, State state, float part) {
        super.extractRenderState(hatch, state, part);
        state.underside = hatch.isLandingFrame();
        state.opening = RoadPortalView.visibleOpening(hatch,part);
        state.yaw = hatch.getYRot();
        state.age = hatch.summonAge(part);
        state.doorAge = state.age-hatch.revealTick();
        state.cells = state.doorAge < 0 && !hatch.clearance().isEmpty()
                ? disintegrating.computeIfAbsent(hatch,h -> RoadClearance.unpack(h.clearance())) : List.of();
    }
    @Override protected AABB getBoundingBoxForCulling(RoadHatch hatch, float partialTick) {
        return super.getBoundingBoxForCulling(hatch, partialTick).inflate(5,0,5).expandTowards(0,RoadHatch.SIZE,0);
    }
    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.doorAge < 0) {
            if (!state.cells.isEmpty()) RoadSummon.dissolve(state.cells,state.age,pose,collector,state.lightCoords);
            return;
        }
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, -state.yaw-90);
        int light = state.lightCoords;
        float t = state.opening;
        float forming = Math.clamp(state.doorAge/12,0,1);
        pose.pushPose();
        pose.scale(1,Math.max(0.01F,forming),1);
        if (forming > 0.1F) sill(collector, pose, light, state.underside);
        pose.popPose();
        if (state.underside) {
            pose.popPose();
            return;
        }
        float hinge = (float) RoadHatch.edgeZ(2);
        pose.translate(0, 0.09F, hinge);
        pose.rotateDegrees(Axis.XP, RoadFrameCollision.OPEN_ANGLE * t * t * (3 - 2*t));
        pose.translate(0, 0, -hinge);
        face(collector, pose, light, forming);
        RoadSummon.doorLight(state.doorAge,pose,collector);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    private static void sill(SubmitNodeCollector collector, PoseStack stack, int light, boolean underside) {
        var materials = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        var stone = materials.getParticleMaterial(Blocks.POLISHED_TUFF.defaultBlockState()).sprite();
        var mortar = materials.getParticleMaterial(Blocks.POLISHED_DEEPSLATE.defaultBlockState()).sprite();
        var brick = materials.getParticleMaterial(Blocks.DEEPSLATE_BRICKS.defaultBlockState()).sprite();
        var iron = materials.getParticleMaterial(Blocks.IRON_BLOCK.defaultBlockState()).sprite();
        collector.submitCustomGeometry(stack, RenderTypes.armorCutoutNoCull(stone.atlasLocation()), (pose, buffer) -> {
            for (int edge=0; edge<5; edge++) {
                Vec3 a = new Vec3(RoadHatch.edgeX(edge),0,RoadHatch.edgeZ(edge));
                Vec3 b = new Vec3(RoadHatch.edgeX(edge+1),0,RoadHatch.edgeZ(edge+1));
                // Miter the five corners by scaling both endpoints about the opening's center.
                strip(buffer,pose,mortar,light,a,b,0.985,0.045,1.105,0.045);
                if (underside) {
                    // Back the joints and carry the ceiling into the square shaft walls.
                    strip(buffer,pose,mortar,light,a,b,0.985,0.045,0.985,RoadFrameCollision.BOTTOM);
                    double bottom = RoadFrameCollision.BOTTOM;
                    for (int joint=0;joint<5;joint++) {
                        Vec3 start=a.lerp(b,joint/5.0), end=a.lerp(b,(joint+1)/5.0);
                        for (int course=0;course<6;course++) {
                            double radius=RoadFrameCollision.INNER+course*0.32;
                            strip(buffer,pose,brick,light,start,end,radius,bottom,radius+0.32,bottom);
                        }
                    }
                }
                for (int joint=0; joint<5; joint++) {
                    Vec3 start = a.lerp(b,(joint + 0.012)/5);
                    Vec3 end = a.lerp(b,(joint + 0.988)/5);
                    if (underside) {
                        strip(buffer,pose,stone,light,start,end,0.982,0.050,0.982,RoadFrameCollision.BOTTOM);
                    }
                    strip(buffer,pose,stone,light,start,end,0.982,0.050,1.005,0.096);
                    strip(buffer,pose,stone,light,start,end,1.005,0.096,1.083,0.096);
                    strip(buffer,pose,stone,light,start,end,1.083,0.096,1.105,0.037);
                }
            }
            double hinge = RoadHatch.edgeZ(2);
            for (int side : new int[]{-1,1}) {
                // Iron knuckles span the pivot line and sit in the back course of stone.
                double x=side*1.22;
                for (int i=0;i<8;i++) {
                    double a=i*Math.PI/4, b=(i+1)*Math.PI/4;
                    Vec3 p=new Vec3(x-0.23,0.125+0.11*Math.cos(a),hinge+0.11*Math.sin(a));
                    Vec3 q=new Vec3(x-0.23,0.125+0.11*Math.cos(b),hinge+0.11*Math.sin(b));
                    quad(buffer,pose,iron,light,p,p.add(0.46,0,0),q.add(0.46,0,0),q,0xff868482);
                }
            }
        });
    }

    private static void strip(VertexConsumer buf, PoseStack.Pose pose, TextureAtlasSprite tile, int light, Vec3 a, Vec3 b,
                              double inner, double low, double outer, double high) {
        quad(buf,pose,tile,light,a.scale(inner).add(0,low,0), b.scale(inner).add(0,low,0),
                b.scale(outer).add(0,high,0),a.scale(outer).add(0,high,0),low>high ? 0xffaeaaa5 : -1);
    }

    private static void quad(VertexConsumer buf, PoseStack.Pose pose, TextureAtlasSprite tile, int light,
                             Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        frameVertex(buf,pose,tile,light,a,0,0,color);
        frameVertex(buf,pose,tile,light,b,1,0,color);
        frameVertex(buf,pose,tile,light,c,1,0.38F,color);
        frameVertex(buf,pose,tile,light,d,0,0.38F,color);
    }

    private static void frameVertex(VertexConsumer buf, PoseStack.Pose pose, TextureAtlasSprite tile, int light,
                                    Vec3 p, float u, float v, int color) {
        buf.addVertex(pose,(float)p.x,(float)p.y,(float)p.z).setColor(color).setUv(tile.getU(u),tile.getV(v))
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose,0,1,0);
    }

    private static void face(SubmitNodeCollector collector, PoseStack stack, int light, float forming) {
        collector.submitCustomGeometry(stack, RenderTypes.armorCutoutNoCull(LID),
                (pose, buffer) -> {
                    int tiles = forming>=1 ? 1 : 16;
                    for (int v=0; v<tiles; v++) for (int u=0; u<tiles; u++) {
                        if (tiles>1 && Math.hypot(u-7.5,v-7.5)+(Math.floorMod(u*7+v*19,5)*0.24) > forming*12) continue;
                        float x=u/(float)tiles, z=v/(float)tiles, dx=(u+1)/(float)tiles, dz=(v+1)/(float)tiles;
                        vertex(buffer,pose,x,z,light);
                        vertex(buffer,pose,x,dz,light);
                        vertex(buffer,pose,dx,dz,light);
                        vertex(buffer,pose,dx,z,light);
                    }
                });
    }
    private static void vertex(VertexConsumer buf, PoseStack.Pose pose, float u, float v, int light) {
        buf.addVertex(pose, (u-0.5F)*RoadHatch.SIZE, 0, (v-0.5F)*RoadHatch.SIZE).setColor(-1).setUv(u,v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
