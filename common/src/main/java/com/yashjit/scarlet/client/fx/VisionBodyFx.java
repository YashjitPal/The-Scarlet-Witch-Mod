package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.client.render.Pixels;
import net.minecraft.world.phys.Vec3;

final class VisionBodyFx {
    private static final double TURN = Math.PI * 2;

    private VisionBodyFx() {}

    private static PixelSprite sprite(PoseStack.Pose pose, Vec3 pivot) {
        return PixelSprite.inWorld(pose, (float)pivot.x, (float)pivot.y, (float)pivot.z);
    }

    private static void line(PixelSprite s, Vec3 a, Vec3 b, int color, int thickness) {
        s.line(a.toVector3f(), b.toVector3f(), color, thickness, thickness);
    }

    private static Vec3 offset(Vec3 at, double yaw, double x, double y, double z) {
        return at.add(x*Math.cos(yaw) - z*Math.sin(yaw), y, x*Math.sin(yaw) + z*Math.cos(yaw));
    }

    private static int core(int rgb, float alpha) {
        return Glow.withAlpha(Glow.mix(rgb, 0xFFFFFF, 0.75F), alpha);
    }

    static void phase(VertexConsumer b, PoseStack.Pose pose, Vec3 from, Vec3 to, double yaw, double height, int rgb, float t) {
        Vec3 travel = to.subtract(from);
        if (travel.lengthSqr() < 0.01) return;
        Vec3 forward = travel.normalize();
        // Stagger slices of the departing silhouette along the actual displacement.
        for (int echo = 0; echo < 3; echo++) {
            float weight = 1 - echo * 0.24F;
            Vec3 feet = from.add(travel.scale(Math.clamp(t * 1.35 - echo * 0.17, 0, 1)));
            PixelSprite s = sprite(pose, feet.add(0, height * 0.5, 0));
            for (int row = 0; row < 15; row++) {
                double y = (row + 0.5) / 15;
                double width = row >= 11 ? 0.25 : row >= 6 ? 0.48 : 0.23;
                Vec3 slice = feet.add(forward.scale((row % 3 - 1) * 0.08 * Math.sin(t*Math.PI)));
                int shade = row % 3 == 0 ? core(rgb, weight*(1-t)) : Glow.withAlpha(rgb, weight*(1-t)*0.65F);
                double depth = row >= 11 ? 0.24 : 0.15;
                Vec3 left = offset(slice, yaw, -width, height*y, depth);
                Vec3 right = offset(slice, yaw, width, height*y, depth);
                line(s, left, right, shade, 1);
                line(s, right, offset(slice, yaw, width, height*y, -depth), shade, 1);
                line(s, left, offset(slice, yaw, -width, height*y, -depth), shade, 1);
                if (row % 4 == 1) line(s, right, right.subtract(forward.scale(0.45*weight)), shade, 1);
            }
            s.draw(b);
        }
    }


    static void prism(VertexConsumer b,PoseStack.Pose pose,Vec3 feet,double h,int rgb,float t,boolean firstPerson) {
        var s=sprite(pose,feet.add(0,h*.5,0));
        float alpha=(float)Math.min(1,Math.min(t*14,(1-t)*12));
        double radius=(.85+.045*Math.sin(TURN*t*3))*(.65+.35*alpha);
        for (int i=0;i<8;i++) {
            double a=TURN*(i/8.0+t*.08);
            var mid=feet.add(radius*Math.cos(a),h*.51,radius*Math.sin(a));
            var edge=feet.add(radius*.84*Math.cos(a+.39),h*.8,radius*.84*Math.sin(a+.39));
            var top=feet.add(radius*.40*Math.cos(a),h*1.13,radius*.40*Math.sin(a));
            var low=feet.add(radius*.76*Math.cos(a+.39),h*.20,radius*.76*Math.sin(a+.39));
            Pixels.quad(b,pose,mid.toVector3f(),edge.toVector3f(),top.toVector3f(),mid.toVector3f(),Glow.withAlpha(rgb,alpha*(firstPerson?.035F:.10F)));
            line(s,mid,edge,Glow.withAlpha(rgb,alpha*.58F),1);
            line(s,edge,top,core(rgb,alpha*.55F),1);
            line(s,mid,low,Glow.withAlpha(rgb,alpha*.42F),1);
        }
        s.draw(b);
    }

    static void lattice(VertexConsumer b,PoseStack.Pose pose,Vec3 feet,double width,double height,int rgb,float t) {
        var s=sprite(pose,feet.add(0,height*.5,0));
        float alpha=(float)Math.min(1,Math.min(t*18,(1-t)*10));
        double r=(.25+width*.58)*(1+.22*(1-alpha));
        for (int j=0;j<3;j++) for (int i=0;i<6;i++) {
            double angle=TURN*(i/6.0+t*.24+j/18.0);
            double y=height*(.12+j*.34);
            var a=feet.add(r*Math.cos(angle),y,r*Math.sin(angle));
            var c=feet.add(r*Math.cos(angle+.85),y,r*Math.sin(angle+.85));
            line(s,a,c,core(rgb,alpha*.84F),1);
            if (j<2) line(s,a,feet.add(r*Math.cos(angle+.35),y+height*.34,r*Math.sin(angle+.35)),Glow.withAlpha(rgb,alpha*.6F),1);
        }
        s.draw(b);
    }

    static void trail(VertexConsumer b,PoseStack.Pose pose,Vec3 from,Vec3 feet,double yaw,int rgb,float t) {
        var s=sprite(pose,feet);
        for (int side : new int[]{-1,1}) for (int i=0;i<3;i++) {
            double y=.3+i*.36;
            var a=offset(from,yaw,side*(.23+i*.055),y,-.13);
            var c=offset(feet,yaw,side*(.23+i*.055),y+.06,-.13);
            line(s,a.lerp(c,t*.7),c,core(rgb,(1-t)*.8F),1);
        }
        s.draw(b);
    }

    static void punch(VertexConsumer b, PoseStack.Pose pose, Vec3 at, Vec3 toward, int rgb, float t) {
        if (toward.lengthSqr() < 0.5) return;
        Vec3 hub = at.subtract(toward.scale(0.09));
        PixelSprite s = sprite(pose, hub);
        Vec3 right = toward.cross(Math.abs(toward.y) > 0.9 ? new Vec3(1,0,0) : new Vec3(0,1,0)).normalize();
        Vec3 up = right.cross(toward);
        double radius = 0.09 + 0.63*(1-(1-t)*(1-t));
        for (int i = 0; i < 8; i++) {
            double a = TURN*i/8;
            Vec3 radial = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
            Vec3 tangent = up.scale(Math.cos(a)).subtract(right.scale(Math.sin(a)));
            Vec3 rim = hub.add(radial.scale(radius));
            line(s, rim.subtract(tangent.scale(radius*0.30)), rim.add(tangent.scale(radius*0.30)),
                    Glow.withAlpha(rgb, 1-t*t), 2);
            if (i%2 == 0) {
                Vec3 chip = rim.add(radial.scale(0.14+t*0.18)).subtract(toward.scale(t*0.19));
                line(s, chip, chip.add(radial.scale(0.11)), core(rgb, 1-t), 1);
            }
            if (t < 0.45) line(s, hub, hub.add(radial.scale(radius*0.66)), core(rgb, 1-t*2), 2);
        }
        s.draw(b);
    }

    static void flightPulse(VertexConsumer b, PoseStack.Pose pose, Vec3 feet, int rgb, float t, boolean land) {
        PixelSprite s = sprite(pose, feet);
        for (int i = 0; i < 8; i++) {
            double a = i*TURN/8;
            Vec3 radial = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 tangent = new Vec3(-radial.z, 0, radial.x);
            double radius = land ? 0.22+1.20*t : 0.85-0.48*t;
            double y = land ? 0.08+0.30*(1-t)*(1-t) : 0.10+0.60*t*t;
            Vec3 p = feet.add(radial.scale(radius)).add(0, y, 0);
            Vec3 elbow = p.subtract(radial.scale(0.12)).add(0, land ? 0.04 : 0.10, 0);
            int edge = Glow.withAlpha(rgb, 1-t*t);
            line(s, p.add(tangent.scale(0.19)), elbow, edge, 2);
            line(s, elbow, p.subtract(tangent.scale(0.19)), core(rgb, 1-t*t), 1);
            Vec3 rim = feet.add(radial.scale(0.32+0.95*t)).add(0, 0.085, 0);
            line(s, rim.subtract(tangent.scale(0.13)), rim.add(tangent.scale(0.13)), edge, 1);
        }
        s.draw(b);
    }

    static void density(VertexConsumer b, PoseStack.Pose pose, Vec3 feet, int rgb, float t) {
        var pixels=sprite(pose,feet);
        double expansion=1-(1-t)*(1-t)*(1-t);
        for (int band=0;band<2;band++) {
            double radius=Math.max(.12,4.5*expansion-band*.42);
            for (int i=0;i<48;i++) {
                double a=TURN*i/48;
                double c=a+TURN/48*.90;
                double y=.20+band*.16+.13*Math.sin(Math.PI*t);
                var start=feet.add(radius*Math.cos(a),y,radius*Math.sin(a));
                var end=feet.add(radius*Math.cos(c),y,radius*Math.sin(c));
                line(pixels,start,end,band==0 ? core(rgb,1-t) : Glow.withAlpha(rgb,.72F*(1-t)),band==0 ? 2 : 1);
                if (band==0 && i%4==0) line(pixels,start,start.add(.18*Math.cos(a),.32*(1-t),.18*Math.sin(a)),core(rgb,1-t),1);
            }
        }
        pixels.draw(b);
    }

    static void hover(VertexConsumer b, PoseStack.Pose pose, Vec3 feet, double yaw, Vec3 motion, int rgb, double now, float alpha) {
        PixelSprite s = sprite(pose, feet);
        Vec3 wake = motion.lengthSqr() > 0.25 ? motion.normalize().scale(0.5) : motion;
        for (int band = 0; band < 3; band++) {
            double age = (now/24 + band/3.0)%1;
            Vec3 center = feet.subtract(wake.scale(age*2)).add(0, -0.04-0.57*age, 0);
            double span = 0.14 + 0.17*age;
            for (int side = -1; side <= 1; side += 2) {
                Vec3 tip = offset(center, yaw, side*(0.16+span), -0.04, 0);
                int color = Glow.withAlpha(rgb, (float)(Math.sin(age*Math.PI)*0.8*alpha));
                line(s, offset(center,yaw,side*0.16,0,span), tip, color, 1);
                line(s, tip, offset(center,yaw,side*0.16,0,-span), color, 1);
            }
        }
        s.draw(b);
    }

    static void repair(VertexConsumer b, PoseStack.Pose pose, Vec3 feet, double yaw, double height, int rgb, float t) {
        PixelSprite s = sprite(pose, feet.add(0, height*0.59, 0));
        // Surface traces run in from both shoulders and solder the central chest seam.
        for (int face = 0; face < 2; face++) {
            double angle = yaw + face*Math.PI;
            Vec3 hub = offset(feet, angle, 0, height*0.58, 0.22);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 outer = offset(feet, angle, side*0.43, height*0.75, 0.22);
                Vec3 bend = offset(feet, angle, side*0.19, height*0.75, 0.22);
                Vec3 elbow = offset(feet, angle, side*0.10, height*0.58, 0.22);
                Vec3[] path = {outer, bend, elbow, hub};
                for (int i = 0; i < 3; i++) {
                    double end = Math.clamp(4*t-i, 0, 1);
                    if (end == 0) continue;
                    Vec3 tip = path[i].lerp(path[i+1], end);
                    line(s, path[i], tip, Glow.withAlpha(rgb, 1-t*t), 1);
                    if (end < 1) s.plot((float)tip.x,(float)tip.y,(float)tip.z,core(rgb,1),3,2);
                }
            }
            if (t > 0.60F) {
                float alpha = (float)Math.sin(Math.PI*(t-0.60)/0.40);
                line(s, hub.add(0,-0.095,0),hub.add(0,0.095,0),core(rgb,alpha),2);
            }
        }
        s.draw(b);
    }
}
