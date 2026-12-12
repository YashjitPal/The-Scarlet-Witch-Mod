package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.mixin.client.RenderTypeInvoker;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.*;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.yashjit.scarlet.magic.TrialCoast;
import com.yashjit.scarlet.network.RoadCoastPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Sky color depends on the ray from the eye, so illumination is continuous across the pocket's faces. */
public final class CoastalSky {
    static final RenderType SKY=RenderTypeInvoker.scarlet$create("scarlet_coastal_sky",
            RenderSetup.builder(RenderPipeline.builder()
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withVertexShader("core/position_color").withFragmentShader("core/position_color")
                    .withVertexBinding(0,DefaultVertexFormat.POSITION_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL,true))
                    .withColorTargetState(ColorTargetState.DEFAULT).withCull(false)
                    .withLocation(Scarlet.id("pipeline/coastal_sky")).build()).createRenderSetup());
    private static BlockPos origin;
    private static ClientLevel lastLevel;

    private CoastalSky() {}
    public static void locate(RoadCoastPayload packet) {
        lastLevel=Minecraft.getInstance().level;
        origin=packet.shore();
    }

    public static void submit(SubmitNodeCollector collector,PoseStack stack) {
        var anchor=origin;
        if (anchor==null || lastLevel!=Minecraft.getInstance().level) return;
        Vec3 camera=Minecraft.getInstance().gameRenderer.mainCamera().position();
        Vec3 base=Vec3.atBottomCenterOf(anchor).subtract(camera);
        if (base.lengthSqr()>160*160) return;
        collector.submitCustomGeometry(stack,SKY,(pose,buffer) -> {
            // Keep the sky on the inward surface. Terrain, windows, people and the house occlude it normally.
            float x=(float)base.x, y=(float)base.y, z=(float)base.z;
            float w=TrialCoast.WIDTH-.52F, top=TrialCoast.HEIGHT-.02F, back=TrialCoast.DEPTH-.52F;
            for (int side : new int[]{-1,1}) {
                panel(pose,buffer,x+side*w,y,z+3, 0,0,back-3, 0,top,0,22,13);
            }
            panel(pose,buffer,x-w,y,z+back,2*w,0,0,0,top,0,40,16);
            panel(pose,buffer,x-w,y+top,z+3,2*w,0,0,0,0,back-3,24,20);
            for (int row=TrialCoast.START;row<3;row++) {
                float width=TrialCoast.width(row)-.52F;
                float bottom=row<1 ? 8 : 0;
                for (int side : new int[]{-1,1}) {
                    panel(pose,buffer,x+side*width,y+bottom,z+row-.5F,0,0,1,0,top-bottom,0,1,9);
                    panel(pose,buffer,x+side*width,y+bottom,z+row+.52F,side*3,0,0,0,top-bottom,0,1,9);
                }
                panel(pose,buffer,x-width,y+top,z+row-.5F,2*width,0,0,0,0,1,9,1);
            }
        });
    }
    private static void panel(PoseStack.Pose pose,VertexConsumer out,float x,float y,float z,
                              float ux,float uy,float uz,float vx,float vy,float vz,int columns,int rows) {
        ux/=columns; uy/=columns; uz/=columns; vx/=rows; vy/=rows; vz/=rows;
        for (int j=0;j<rows;j++) for (int i=0;i<columns;i++) {
            float px=x+i*ux+j*vx, py=y+i*uy+j*vy, pz=z+i*uz+j*vz;
            vertex(pose,out,px,py,pz); vertex(pose,out,px+ux,py+uy,pz+uz);
            vertex(pose,out,px+ux+vx,py+uy+vy,pz+uz+vz); vertex(pose,out,px+vx,py+vy,pz+vz);
        }
    }
    private static void vertex(PoseStack.Pose pose,VertexConsumer out,float x,float y,float z) {
        double angle=Math.atan2(x,z), height=Math.atan2(y,Math.hypot(x,z));
        double glow=Math.exp(-1.8*(angle+.48)*(angle+.48));
        double horizon=Math.exp(-2.8*Math.max(0,height));
        double cloud=Math.max(0,Math.sin(height*22+2*Math.sin(angle*3))+.42*Math.sin(angle*11+height*15)-.45)
                *Math.min(1,Math.max(0,height)*3);
        double sun=Math.clamp((.061-Math.max(Math.abs(angle+.48),Math.abs(height-.21)))*90,0,1);
        int r=(int)Math.clamp(148+75*horizon+28*glow-17*cloud+40*sun,0,255);
        int g=(int)Math.clamp(88+72*horizon+34*glow-18*cloud+72*sun,0,255);
        int b=(int)Math.clamp(83+19*horizon+21*glow-12*cloud+88*sun,0,255);
        out.addVertex(pose,x,y,z).setColor(r,g,b,255);
    }
}
