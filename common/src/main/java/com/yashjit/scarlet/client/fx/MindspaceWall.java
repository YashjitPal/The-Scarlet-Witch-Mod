package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.player.Mindspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

public final class MindspaceWall {
    private static final Identifier SURFACE = Scarlet.id("textures/environment/mindspace_wall.png");
    private static final int SECTORS = 96, ROWS = 26;
    private static final float HEIGHT = Mindspace.TOP - Mindspace.BOTTOM;
    private static final float[] X = new float[SECTORS+1], Z = new float[SECTORS+1];
    static {
        for (int i=0; i<SECTORS; i++) {
            double angle = i * (Math.PI * 2 / SECTORS);
            X[i] = (float)Math.sin(angle);
            Z[i] = (float)Math.cos(angle);
        }
        X[SECTORS] = X[0];
        Z[SECTORS] = Z[0];
    }

    private MindspaceWall() {}

    public static void submit(SubmitNodeCollector collector, PoseStack stack) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.level.dimension() != Mindspace.LEVEL) return;
        Vec3 eye = mc.gameRenderer.mainCamera().position();
        float cx = (float)(Mindspace.cell(mc.player.getX())-eye.x);
        float cz = (float)(Mindspace.cell(mc.player.getZ())-eye.z);
        float base = (float)(Mindspace.BOTTOM-eye.y);
        float ticks = mc.level.getGameTime()%9600 + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        collector.submitCustomGeometry(stack,RenderTypes.entityTranslucentEmissive(SURFACE),(pose,b) -> {
            for (int i=0; i<SECTORS; i++) {
                float x0=cx+X[i]*Mindspace.RADIUS, x1=cx+X[i+1]*Mindspace.RADIUS;
                float z0=cz+Z[i]*Mindspace.RADIUS, z1=cz+Z[i+1]*Mindspace.RADIUS;
                for (int row=0; row<ROWS; row++) {
                    float phase=tear(i,row,ticks);
                    // A few neighboring strips slip sideways in two discrete steps, then register again.
                    float shift = phase<5 ? 11/2048F : phase<9 ? -4/2048F : 0;
                    float u0=i/(float)SECTORS+shift, u1=(i+1)/(float)SECTORS+shift;
                    float v0=1-row/(float)ROWS, v1=1-(row+1)/(float)ROWS;
                    float y0=base+row*HEIGHT/ROWS, y1=base+(row+1)*HEIGHT/ROWS;
                    int lower=edgeTint(row), upper=edgeTint(row+1);
                    vertex(b,pose,x0,y0,z0,u0,v0,lower,i);
                    vertex(b,pose,x0,y1,z0,u0,v1,upper,i);
                    vertex(b,pose,x1,y1,z1,u1,v1,upper,i+1);
                    vertex(b,pose,x1,y0,z1,u1,v0,lower,i+1);
                }
            }
        });
        float storm = MindspaceStorm.strength();
        boolean gentle = com.yashjit.scarlet.config.ScarletClientConfig.get().reduceFlashing;
        GlowPass.submitPixels(collector,stack,(pose,b) -> {
            for (int i=0; i<SECTORS; i++) {
                // Foreground fragments sit slightly inside the membrane, so they separate as you walk along it.
                float r = Mindspace.RADIUS-.45F;
                float x=cx+X[i]*r, z=cz+Z[i]*r, dx=(X[i+1]-X[i])*r, dz=(Z[i+1]-Z[i])*r;
                if (storm>.03F) {
                    int seed = hash(i,11);
                    float surge = gentle ? .65F : .65F+.35F*(float)Math.cos(ticks*.12+i*.19);
                    int blue = Glow.withAlpha(0x65BCE8,storm*.62F);
                    strip(b,pose,x,z,dx,dz,.07F,.087F,base+3,HEIGHT-6,blue);
                    if ((seed&3)==0) {
                        float y=base+7+((seed>>>8)&31);
                        int amber=Glow.withAlpha(0xFFD58D,storm*surge);
                        strip(b,pose,x,z,dx,dz,.35F,.43F,y,HEIGHT*.55F,Glow.withAlpha(0xFFA453,storm*.22F));
                        strip(b,pose,x,z,dx,dz,.38F,.40F,y,HEIGHT*.55F,amber);
                        strip(b,pose,x,z,dx,dz,.38F,.94F,y+12,.12F,amber);
                    }
                    for (int band=1;band<7;band++) {
                        float y=base+band*14;
                        strip(b,pose,x,z,dx,dz,0,1,y,.14F,blue);
                        if ((hash(i/3,band)&3)==0) strip(b,pose,x,z,dx,dz,0,1,y+.5F,.15F,
                                Glow.withAlpha(0xEFB56D,storm*surge*.76F));
                    }
                }
                for (int row=1; row<ROWS-1; row++) {
                    int seed=hash(i,row);
                    float phase=tear(i,row,ticks);
                    float y=base+(row+.23F)*HEIGHT/ROWS;
                    if (phase<14) {
                        float fade=Math.min(1,(14-phase)/5);
                        float offset=(seed&7)*.035F;
                        strip(b,pose,x,z,dx,dz,offset,.96F,y,.13F,Glow.withAlpha(0x63C4FF,.64F*fade));
                        strip(b,pose,x,z,dx,dz,.05F,.49F,y-.26F,.10F,Glow.withAlpha(0x486FEB,.63F*fade));
                    }
                    if ((seed&3)!=0) continue;
                    float travel=((ticks+(seed>>>8)%96)%96)/96;
                    float fade=Math.min(1,Math.min(travel,1-travel)*8);
                    float u=.10F+((seed>>>3)&31)*.023F;
                    float head=y+2.7F-3.3F*travel;
                    strip(b,pose,x,z,dx,dz,u,u+.026F,head+.13F,.69F,Glow.withAlpha(0x378FDA,.39F*fade));
                    strip(b,pose,x,z,dx,dz,u,u+.051F,head,.17F,Glow.withAlpha(0xADF4FF,.74F*fade));
                }
            }
        });
    }

    private static float tear(int sector,int row,float ticks) {
        // Offset the grouping by row so neighboring tears do not outline rectangular panels.
        int shifted=(sector+row*7)%SECTORS;
        int seed=hash(shifted/6,row);
        return (ticks+(seed>>>5)%160+(shifted%6)*2)%160;
    }

    private static int hash(int x,int y) {
        int n=x*0x1f1f1f1f+y*0x45d9f3b;
        n=(n^(n>>>16))*0x45d9f3b;
        return n^(n>>>16);
    }

    private static int edgeTint(int row) {
        float alpha=Math.min(1,Math.min(.35F+row*.4F,(ROWS-row)*.27F));
        return Glow.withAlpha(0xFFFFFF,alpha);
    }

    private static void vertex(VertexConsumer b,PoseStack.Pose pose,float x,float y,float z,float u,float v,int color,int sector) {
        b.addVertex(pose,x,y,z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose,-X[sector],0,-Z[sector]);
    }

    private static void strip(VertexConsumer b,PoseStack.Pose pose,float x,float z,float dx,float dz,
                              float left,float right,float y,float height,int color) {
        float x0=x+dx*left, x1=x+dx*right, z0=z+dz*left, z1=z+dz*right;
        b.addVertex(pose,x0,y,z0).setColor(color);
        b.addVertex(pose,x1,y,z1).setColor(color);
        b.addVertex(pose,x1,y+height,z1).setColor(color);
        b.addVertex(pose,x0,y+height,z0).setColor(color);
    }
}
