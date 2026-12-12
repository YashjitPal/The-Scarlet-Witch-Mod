package com.yashjit.scarlet.client.costume;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** Textured sections of the actual skin and suit, in each limb's local coordinates. */
final class VisionAssembly {
    static final VisionAssembly WIDE = new VisionAssembly(false), SLIM = new VisionAssembly(true);
    private static final RenderType METAL = RenderTypes.entityCutout(Identifier.withDefaultNamespace("textures/block/iron_block.png"));
    private static final ModelPart HARDWARE = new ModelPart(List.of(new ModelPart.Cube(0,0,-.5F,-.5F,-.5F,1,1,1,
            0,0,0,false,4,2,EnumSet.allOf(Direction.class))),Map.of());

    final Track head, chest, rightArm, leftArm, rightLeg, leftLeg;

    private VisionAssembly(boolean slim) {
        int armWidth = slim ? 3 : 4;
        head = new Track(0,0,32,0,-4,-8,8,8,8,.5F, true, .65F,.35F);
        chest = new Track(16,16,16,32,-4,0,8,12,4,.25F,true,.24F,.38F);
        rightArm = new Track(40,16,40,32,1-armWidth,-2,armWidth,12,4,.25F,false,.23F,.42F);
        leftArm = new Track(32,48,48,48,-1,-2,armWidth,12,4,.25F,false,.26F,.42F);
        rightLeg = new Track(0,16,0,32,-2,0,4,12,4,.25F,false,0,.42F);
        leftLeg = new Track(16,48,0,48,-2,0,4,12,4,.25F,false,.035F,.42F);
    }

    record Material(RenderType skin, RenderType suit, RenderType lights, int light, int overlay, int tint, int accent) {}

    void body(PoseStack poses, SubmitNodeCollector out, PlayerModel skin, VisionLook suit, Material m,
              boolean mask, float progress) {
        rightLeg.draw(poses,out,skin.rightLeg,skin.rightPants,suit.rightLeg,m,progress);
        leftLeg.draw(poses,out,skin.leftLeg,skin.leftPants,suit.leftLeg,m,progress);
        chest.draw(poses,out,skin.body,skin.jacket,suit.body,m,progress);
        rightArm.draw(poses,out,skin.rightArm,skin.rightSleeve,suit.rightArm,m,progress);
        leftArm.draw(poses,out,skin.leftArm,skin.leftSleeve,suit.leftArm,m,progress);
        head.draw(poses,out,skin.head,skin.hat,suit.head,m,mask ? progress : 0);
    }

    private record Section(ModelPart skin, ModelPart overlay, ModelPart suit, float hinge, float sign, float delay) {}

    static final class Track {
        private final Section[] sections = new Section[3];
        private final boolean lateral;
        private final float x, y, depth, width, height, start, duration;

        Track(int u,int v,int outerU,int outerV,int x,int y,int width,int height,int depth,float outerSize,
              boolean lateral,float start,float duration) {
            this.x=x; this.y=y; this.width=width; this.height=height; this.depth=depth;
            this.lateral=lateral; this.start=start; this.duration=duration;
            float[] edges = lateral ? new float[]{0,.375F,.625F,1} : new float[]{0,1/3F,2/3F,1};
            for (int i=0;i<3;i++) {
                float lo=edges[i], hi=edges[i+1];
                var base = clipped(u,v,x,y,width,height,depth,0,64,lo,hi,lateral);
                var outer = clipped(outerU,outerV,x,y,width,height,depth,outerSize,64,lo,hi,lateral);
                var suit = clipped(u,v,x,y,width,height,depth,0,128,lo,hi,lateral);
                var raised = clipped(outerU,outerV,x,y,width,height,depth,outerSize,128,lo,hi,lateral);
                float sign = i == 0 ? -1 : 1;
                float hinge = lateral ? x + (i==0 ? lo : hi)*width : y + hi*height;
                float delay = lateral ? (i==1 ? .49F : i*.05F) : (2-i)*.23F;
                sections[i]=new Section(part(base),part(outer),new ModelPart(List.of(suit,raised),Map.of()),hinge,sign,delay);
            }
        }

        void draw(PoseStack poses,SubmitNodeCollector out,ModelPart skin,ModelPart overlay,ModelPart suit,Material m,float progress) {
            if (!skin.visible) return;
            float t = (progress-start)/duration;
            if (t<=0 || t>=1) {
                boolean seated = t>=1;
                var part = seated ? suit : skin;
                // Snapshot this wearer's pose before the shared player model is posed for the next avatar.
                part.visit(poses,(pose,path,index,cube) -> {
                    ModelPart child=part;
                    if (!child.visible) return;
                    for (var name:path.split("/")) {
                        if (name.isEmpty()) continue;
                        child=child.getChild(name);
                        if (!child.visible) return;
                    }
                    if (child.skipDraw) return;
                    poses.pushPose();
                    poses.last().set(pose);
                    out.submitCustomGeometry(poses,seated ? m.suit : m.skin,(position,vertices) ->
                            cube.compile(position,vertices,m.light,m.overlay,m.tint));
                    if (seated && lateral && y<0) out.submitCustomGeometry(poses,m.lights,(position,vertices) ->
                            cube.compile(position,vertices,LightCoordsUtil.FULL_BRIGHT,m.overlay,m.tint));
                    poses.popPose();
                });
                return;
            }
            poses.pushPose();
            skin.translateAndRotate(poses);
            for (int i=0;i<sections.length;i++) {
                var s=sections[i];
                float seat=Mth.clamp((t-s.delay)/.51F,0,1);
                if (seat<1) {
                    drawPart(out,poses,s.skin,m.skin,m.light,m.overlay,m.tint);
                    if (overlay.visible) drawPart(out,poses,s.overlay,m.skin,m.light,m.overlay,m.tint);
                }
                if (seat<=0) continue;
                float eased=seat*seat*(3-2*seat);
                float open=1-eased;
                poses.pushPose();
                if (lateral) {
                    if (i==1) {
                        // The narrow central latch travels on a straight rail into the breastplate or brow.
                        poses.translate(0,-1.8F*open/16,-1.7F*open/16);
                        pivotScale(poses,x+width*.5F,y+height*.12F,.32F+.68F*eased,.42F+.58F*eased);
                    } else {
                        poses.translate(s.hinge/16,0,-depth/32);
                        poses.rotateDegrees(Axis.YP,-s.sign*52*open);
                        poses.scale(.25F+.75F*eased,1,1);
                        poses.translate(-s.hinge/16,0,depth/32);
                    }
                } else {
                    poses.translate((x+width*.5F)/16,s.hinge/16,0);
                    poses.rotateDegrees(Axis.YP,(i%2==0 ? 22 : -18)*open);
                    poses.scale(1+.23F*open,.13F+.87F*eased,1+.23F*open);
                    poses.translate(-(x+width*.5F)/16,-s.hinge/16,0);
                }
                if (seat<1) {
                    // Clear the wearer's outer skin layer while a shroud is sliding over it.
                    float lift=Math.min(1,open*12);
                    poses.translate(0,0,-.6F*lift/16);
                }
                drawPart(out,poses,s.suit,m.suit,m.light,m.overlay,m.tint);
                if (seat<1) {
                    float cx=lateral ? (i==0 ? x+1.4F : i==2 ? x+width-1.4F : x+width*.5F) : x+width*.5F;
                    float cy=lateral ? y+height*(i==1 ? .19F : .46F) : s.hinge-1.0F;
                    float z=-depth*.5F-.67F;
                    float travel=(float)Math.sin(Math.PI*seat);
                    hardware(poses,out,m,cx,cy,z, lateral && i!=1 ? .72F : width*.65F,.75F,.48F,0xFF485254);
                    hardware(poses,out,m,cx,cy,z-.3F,.47F,.43F,.2F,0xFF000000 | m.accent);
                    if (travel>.1F) hardware(poses,out,m,cx,cy+.55F+travel*.5F,z+.08F,.28F,travel+1,.24F,0xFFAFB4B2);
                }
                poses.popPose();
            }
            poses.popPose();
        }
    }

    private static void pivotScale(PoseStack poses,float x,float y,float sx,float sy) {
        poses.translate(x/16,y/16,0);
        poses.scale(sx,sy,1);
        poses.translate(-x/16,-y/16,0);
    }

    private static void hardware(PoseStack poses,SubmitNodeCollector out,Material m,float x,float y,float z,
                                 float w,float h,float d,int color) {
        poses.pushPose();
        poses.translate(x/16,y/16,z/16);
        poses.scale(w,h,d);
        drawPart(out,poses,HARDWARE,METAL,m.light,m.overlay,color);
        poses.popPose();
    }

    private static void drawPart(SubmitNodeCollector out,PoseStack poses,ModelPart part,RenderType type,int light,int overlay,int tint) {
        out.submitModelPart(part,poses,type,light,overlay,null,tint,0);
    }

    private static ModelPart part(ModelPart.Cube cube) { return new ModelPart(List.of(cube),Map.of()); }

    // Trim a vanilla cuboid along one axis, interpolating its original UVs so pixels meet at the closed joint.
    private static ModelPart.Cube clipped(int u,int v,int x,int y,int w,int h,int d,float grow,int atlasHeight,
                                          float lo,float hi,boolean lateral) {
        var cube=new ModelPart.Cube(u,v,x,y,-d/2F,w,h,d,grow,grow,grow,false,64,atlasHeight,EnumSet.allOf(Direction.class));
        for (var face:cube.polygons) {
            var ring=face.vertices().clone();
            for (int i=0;i<ring.length;i++) {
                var a=ring[i];
                float coord=lateral ? a.x() : a.y();
                float min=(lateral ? x : y)-grow, span=(lateral ? w : h)+2*grow;
                float f=coord<min+span*.5F ? lo : hi;
                float position=min+span*f;
                float tu=a.u(), tv=a.v();
                for (var b:ring) {
                    float along=lateral ? b.x() : b.y();
                    if (along==coord || (lateral ? a.y()!=b.y() : a.x()!=b.x()) || a.z()!=b.z()) continue;
                    float t=(position-coord)/(along-coord);
                    tu=Mth.lerp(t,a.u(),b.u()); tv=Mth.lerp(t,a.v(),b.v());
                    break;
                }
                face.vertices()[i]=new ModelPart.Vertex(lateral ? position : a.x(),lateral ? a.y() : position,a.z(),tu,tv);
            }
        }
        return cube;
    }
}
