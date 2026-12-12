package com.yashjit.scarlet.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yashjit.scarlet.Scarlet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Cabinetmaker's panels from the lift atlas. The collision deck and raised trim keep their depth. */
enum TowerLiftTrim {
    BACK(0,0,128,80), SIDE(128,0,36,56), DOOR(164,0,40,76), RUG(0,82,96,112),
    LAMP(98,82,64,80), PANEL(0,196,100,22), INDICATOR(102,196,64,18),
    KEY(170,196,18,16), LIT_KEY(190,196,18,16);

    private static final RenderType MATERIAL = RenderTypes.entitySolid(Scarlet.id("textures/entity/tower_lift.png"));
    private final float u0,v0,u1,v1;
    TowerLiftTrim(int x,int y,int w,int h) {
        u0=(x+0.01F)/256; v0=(y+0.01F)/256;
        u1=(x+w-0.01F)/256; v1=(y+h-0.01F)/256;
    }
    void face(PoseStack stack,SubmitNodeCollector collector,int light,float x,float y,float z,
              float width,float height,float yaw,float pitch) {
        stack.pushPose();
        stack.translate(x,y,z);
        stack.rotateDegrees(Axis.YP,yaw);
        stack.rotateDegrees(Axis.XP,pitch);
        float r=width/2, t=height/2;
        collector.submitCustomGeometry(stack,MATERIAL,(p,b) -> {
            vertex(b,p,-r,-t,u0,v1,light);
            vertex(b,p,r,-t,u1,v1,light);
            vertex(b,p,r,t,u1,v0,light);
            vertex(b,p,-r,t,u0,v0,light);
        });
        stack.popPose();
    }
    private static void vertex(VertexConsumer b,PoseStack.Pose p,float x,float y,float u,float v,int light) {
        b.addVertex(p,x,y,0).setColor(-1).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(p,0,0,1);
    }
}
