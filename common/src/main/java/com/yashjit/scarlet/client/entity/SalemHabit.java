package com.yashjit.scarlet.client.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.model.geom.ModelPart.Polygon;
import net.minecraft.client.model.geom.ModelPart.Vertex;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** Fixed panels baked into the humanoid joints, including their normal lighting and ash overlay. */
final class SalemHabit {
    private SalemHabit() {}

    static ModelPart dress(ModelPart base) {
        var hood = new ArrayList<Cube>();
        // The opening, folded lip and rear crown share vertices around a single hollow hood.
        var opening = outline(3.48F,-7.70F,0.44F,-4.67F);
        var lining = outline(3.53F,-7.52F,0.54F,-3.66F);
        var ridge = outline(5.68F,-10.24F,1.25F,-4.36F);
        var back = outline(5.30F,-9.58F,1.30F,2.80F);
        var nape = outline(3.66F,-7.60F,0.75F,4.65F);
        for (int i=0;i<ridge.length;i++) {
            int j=(i+ridge.length-1)%ridge.length;
            panel(hood,lining[i],lining[j],opening[j],opening[i], 84,3,89,8);
            panel(hood,opening[i],opening[j],ridge[j],ridge[i], 90,2,98,8);
            panel(hood,ridge[i],ridge[j],back[j],back[i], 98,1,106,13);
            panel(hood,back[i],back[j],nape[j],nape[i], 103,2,111,8);
            panel(hood,nape[i],nape[j],new Vector3f(nape[j]).lerp(new Vector3f(0,-3,5.1F),0.99F),
                    new Vector3f(nape[i]).lerp(new Vector3f(0,-3,5.1F),0.99F), 98,1,106,9);
        }
        // The veil follows the temples and falls slightly forward below the eyes.
        float[] x = {-3.58F,-2.68F,-1.34F,1.34F,2.68F,3.58F};
        float[] z = {-3.60F,-3.88F,-4.02F,-4.02F,-3.88F,-3.60F};
        int[] u = {64,66,69,75,78,80};
        for (int i=0;i<x.length-1;i++) {
            var cheek = new Vector3f(x[i],-3.95F,z[i]-0.12F);
            var nextCheek = new Vector3f(x[i+1],-3.95F,z[i+1]-0.12F);
            panel(hood,new Vector3f(x[i],-7.5F,z[i]),new Vector3f(x[i+1],-7.5F,z[i+1]),
                    nextCheek,cheek,u[i],0,u[i+1],8);
            panel(hood,cheek,nextCheek,new Vector3f(x[i+1],0.34F,z[i+1]-0.28F),
                    new Vector3f(x[i],0.34F,z[i]-0.28F),u[i],8,u[i+1],16);
        }
        var head=new ModelPart(hood,Map.of("hat",new ModelPart(List.of(),Map.of()),"underhood",base.getChild("head")));

        var mantle = new ArrayList<Cube>();
        var neck = ring(3.25F,2.70F,-0.85F,0.10F,0);
        var shoulder = ring(7.66F,4.03F,1.7F,0.15F,0);
        var wrap = ring(7.38F,4.46F,4.85F,0.18F,0);
        var edge = ring(6.83F,3.90F,5.38F,0.24F,0);
        for (int i=0;i<wrap.length;i++) {
            float bias = 0.20F*wrap[i].x + 0.9F*Math.max(0,-wrap[i].z/4.46F);
            wrap[i].y+=bias;
            edge[i].y+=bias;
        }
        band(mantle,neck,shoulder,64,20,5);
        band(mantle,shoulder,wrap,64,26,8);
        band(mantle,wrap,edge,64,36,3);

        var skirt = new ArrayList<Cube>();
        var belt = ring(4.17F,2.84F,0,0.04F,0);
        var hip = ring(4.87F,3.38F,3.3F,0.25F,0.14F);
        var knees = ring(6.04F,4.01F,8.7F,0.53F,0.34F);
        var hem = ring(7.22F,4.90F,14.1F,0.78F,0.55F);
        for (int i=0;i<hem.length;i++) hem[i].y+= (i%2)*0.32F+0.25F*hem[i].z/4.90F;
        band(skirt,belt,hip,64,42,6);
        band(skirt,hip,knees,64,48,11);
        band(skirt,knees,hem,64,59,13);
        var liningHem=ring(6.79F,4.46F,13.78F,0.7F,0.55F);
        band(skirt,hem,liningHem,64,72,2);
        var gown = new ModelPart(skirt,Map.of());
        gown.setInitialPose(PartPose.offset(0,9.25F,0));
        gown.resetPose();
        var torso = new ModelPart(mantle,Map.of("bodice",base.getChild("body"),"skirt",gown));
        return new ModelPart(List.of(),Map.of("head",head,"body",torso,
                "left_arm",base.getChild("left_arm"),"right_arm",base.getChild("right_arm"),
                "left_leg",base.getChild("left_leg"),"right_leg",base.getChild("right_leg")));
    }

    private static Vector3f[] outline(float width,float top,float bottom,float z) {
        float mid=bottom-top;
        return new Vector3f[]{new Vector3f(-width*0.055F,top+0.06F,z-0.12F),new Vector3f(width*0.075F,top,z-0.12F),
                new Vector3f(width*0.52F,top+mid*0.18F,z),new Vector3f(width*0.84F,top+mid*0.41F,z),
                new Vector3f(width,top+mid*0.67F,z+0.12F),new Vector3f(width*0.95F,bottom,z+0.24F),
                new Vector3f(width*0.50F,bottom+0.38F,z+0.40F),new Vector3f(-width*0.50F,bottom+0.38F,z+0.40F),
                new Vector3f(-width*0.95F,bottom,z+0.24F),new Vector3f(-width,top+mid*0.67F,z+0.12F),
                new Vector3f(-width*0.84F,top+mid*0.41F,z),new Vector3f(-width*0.52F,top+mid*0.18F,z)};
    }

    private static Vector3f[] ring(float width,float depth,float y,float fold,float sweep) {
        var row = new Vector3f[24];
        for(int i=0;i<row.length;i++) {
            double a=i*Math.PI*2/row.length;
            float inset=(i%2)*fold;
            row[i]=new Vector3f((width-inset)*(float)Math.sin(a),y,sweep-(depth-inset)*(float)Math.cos(a));
        }
        return row;
    }

    private static void band(List<Cube> pieces,Vector3f[] upper,Vector3f[] lower,int u,int v,int height) {
        for (int i=0;i<upper.length;i++) {
            int next=(i+1)%upper.length;
            int col=u+(i%12)*4;
            panel(pieces,upper[i],upper[next],lower[next],lower[i],col,v,col+4,v+height);
        }
    }

    private static void panel(List<Cube> pieces,Vector3f a,Vector3f b,Vector3f c,Vector3f d,int u,int v,int u1,int v1) {
        var lo=new Vector3f(a).min(b).min(c).min(d);
        var hi=new Vector3f(a).max(b).max(c).max(d);
        var cube=new Cube(0,0,lo.x,lo.y,lo.z,hi.x-lo.x,hi.y-lo.y,hi.z-lo.z,0,0,0,false,128,128,Set.of(Direction.NORTH));
        var normal=new Vector3f(d).sub(a).cross(new Vector3f(b).sub(a)).normalize();
        cube.polygons[0]=new Polygon(new Vertex[]{vertex(a,u,v),vertex(d,u,v1),vertex(c,u1,v1),vertex(b,u1,v)},normal);
        pieces.add(cube);
    }

    private static Vertex vertex(Vector3f p,int u,int v) { return new Vertex(p.x,p.y,p.z,u/128F,v/128F); }
}
