package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.*;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.mixin.client.RenderTypeInvoker;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.magic.DivinationValley;
import com.yashjit.scarlet.network.DivinationViewPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class DivinationWeather {
    private static BlockPos castle;
    private static ClientLevel level;
    private static final RenderType SKY=RenderTypeInvoker.scarlet$create("scarlet_divination_sky",
            RenderSetup.builder(RenderPipeline.builder()
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withVertexShader("core/position_tex_color").withFragmentShader(Scarlet.id("core/divination_sky"))
                    .withVertexBinding(0,DefaultVertexFormat.POSITION_TEX_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL,true))
                    .withColorTargetState(ColorTargetState.DEFAULT).withCull(false)
                    .withLocation(Scarlet.id("pipeline/divination_sky")).build()).createRenderSetup());
    private record Wisp(int x,int z,int ground,float width,float height,float phase) {}
    private static final Wisp[] WISPS=makeWisps();
    private DivinationWeather() {}
    public static void locate(DivinationViewPayload msg) { castle=msg.castle(); level=Minecraft.getInstance().level; }
    private static boolean visible(ClientLevel world,Vec3 camera) {
        if(castle==null || level==null || level!=world) return false;
        var eye=camera.subtract(Vec3.atCenterOf(castle));
        return Math.abs(eye.x)<DivinationValley.WIDTH+.35 && eye.y>-15.5 && eye.y<49 &&
                eye.z>=-DivinationValley.LENGTH-8 && eye.z<=DivinationValley.BACK+.35;
    }
    public static boolean fog(net.minecraft.client.renderer.fog.FogData fog,ClientLevel world,Vec3 camera) {
        if(!visible(world,camera)) return false;
        var at=camera.subtract(Vec3.atBottomCenterOf(castle));
        int z=(int)Math.floor(at.z+.5), ground=DivinationValley.floor((int)Math.round(at.x),z);
        if(at.y<ground+1 || z>=-9 && Math.abs(at.x)<10 && z<=10) return false;
        float blend=(float)Math.clamp((z+DivinationValley.LENGTH-4)/14.0,0,1);
        double hollow=.5+.5*Math.cos(z*.050);
        float density=(float)(hollow*Math.clamp((8-(at.y-ground))/5,0,1));
        float view=(float)Math.clamp((z+145)/90.0,0,1);
        float start=13-8*density+16*view, end=102-34*density+72*view;
        fog.environmentalStart+=(start-fog.environmentalStart)*blend;
        fog.environmentalEnd+=(end-fog.environmentalEnd)*blend;
        fog.color.set(fog.color.x+(.36F-fog.color.x)*blend,fog.color.y+(.33F-fog.color.y)*blend,
                fog.color.z+(.205F-fog.color.z)*blend,1);
        return true;
    }
    public static void submit(SubmitNodeCollector collector,PoseStack stack) {
        var mc=Minecraft.getInstance();
        var eye=mc.gameRenderer.mainCamera().position();
        if(!visible(mc.level,eye)) return;
        var base=Vec3.atBottomCenterOf(castle).subtract(eye);
        float daylight=(float)Math.clamp((-base.z+DivinationValley.LENGTH)/26.0,0,1);
        daylight=daylight*daylight*(3-2*daylight);
        final int valleyLight=Math.round(255*daylight);
        // Draw just inside the valley's enclosure. The hill, trees and towers still occlude the sky.
        double west=base.x-DivinationValley.WIDTH-.40, east=base.x+DivinationValley.WIDTH+.40;
        double front=base.z-DivinationValley.LENGTH-9.5, back=base.z+DivinationValley.BACK+.40;
        double top=base.y+49.7, bottom=base.y-15.8;
        double time=level.getGameTime()+mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double reach=mc.options.getEffectiveRenderDistance()*16+12;
        collector.submitCustomGeometry(stack,SKY,(pose,out)->{
            double[] lo={west,bottom,Math.max(-reach,front)},hi={east,top,Math.min(reach,back)};
            for(int axis=0;axis<3;axis++) for(int side=0;side<2;side++) {
                int u=(axis+1)%3,v=(axis+2)%3;
                double[] xyz=new double[3];
                xyz[axis]=side==0?lo[axis]:hi[axis];
                for(int corner=0;corner<4;corner++) {
                    xyz[u]=corner==1 || corner==2?hi[u]:lo[u];
                    xyz[v]=corner>=2?hi[v]:lo[v];
                    // Supply the view ray in world axes, so all six faces share the same cloud field.
                    double depth=Math.max(.001,Math.abs(xyz[axis]));
                    out.addVertex(pose,(float)xyz[0],(float)xyz[1],(float)xyz[2])
                            .setUv((float)(xyz[u]/depth),(float)(xyz[v]/depth))
                            .setColor(axis+(side==0?3:0),valleyLight,0,255);
                }
            }
        });
        GlowPass.submitPixels(collector,stack,(pose,out)->{
            for(var w:WISPS) {
                if(Math.abs(base.z+w.z)<61) mist(pose,out,base,w,time);
            }
        });
    }
    private static Wisp[] makeWisps() {
        var rng=new java.util.Random(1459);
        var wisps=new java.util.ArrayList<Wisp>();
        for(int row=9-DivinationValley.LENGTH;row<-10;row+=4) for(int column=-32;column<=32;column+=6) {
            int x=column+rng.nextInt(5)-2,z=row+rng.nextInt(3);
            wisps.add(new Wisp(x,z,DivinationValley.floor(x,z),5+rng.nextFloat()*5,
                    .95F+rng.nextFloat()*1.15F,rng.nextFloat()*6.28F));
        }
        return wisps.toArray(Wisp[]::new);
    }
    private static void mist(PoseStack.Pose pose,VertexConsumer out,Vec3 base,Wisp w,double tick) {
        double phase=tick*.008+w.phase;
        double x=base.x+w.x+1.6*Math.sin(phase), z=base.z+w.z+.7*Math.cos(phase*.7);
        double distance=Math.hypot(x,z);
        if(distance<.01 || distance>56) return;
        double alpha=Math.clamp((56-distance)/12,0,1)*Math.clamp((distance-1)/4,0,1)*(.31+.08*Math.sin(phase));
        double dx=z/distance*w.width,dz=-x/distance*w.width;
        double y=base.y+w.ground+1.48+.14*Math.cos(phase*.7);
        // Each bank tapers to transparent on all four edges, including at eye level.
        for(int strip=0;strip<4;strip++) {
            double a=(strip-2)*.5,b=a+.5;
            for(int row=-1;row<=0;row++) {
                mistPoint(pose,out,x,y,z,dx,dz,w,a,row,alpha,phase);
                mistPoint(pose,out,x,y,z,dx,dz,w,b,row,alpha,phase);
                mistPoint(pose,out,x,y,z,dx,dz,w,b,row+1,alpha,phase);
                mistPoint(pose,out,x,y,z,dx,dz,w,a,row+1,alpha,phase);
            }
        }
    }
    private static void mistPoint(PoseStack.Pose pose,VertexConsumer out,double x,double y,double z,
                                  double dx,double dz,Wisp w,double u,int v,double alpha,double phase) {
        double shape=1-u*u;
        double height=y+.21*Math.sin(phase+u*3)+v*w.height*(.60+.40*shape);
        int opacity=(int)(255*alpha*shape*(1-Math.abs(v)));
        out.addVertex(pose,(float)(x+dx*u),(float)height,(float)(z+dz*u)).setColor(172,162,117,opacity);
    }
}
