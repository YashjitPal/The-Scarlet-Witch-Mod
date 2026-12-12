package com.yashjit.scarlet.client.fx;

import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.client.render.Pixels;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

final class CovenSpellFx {
    private static final float P = Pixels.SIZE;
    private static final float TURN = 2 * Mth.PI;
    private static final String[] WARD = {
            "  rrrrr  ", " rrlllrr ", "rrglllgrr", "rgg.l.ggr",
            "rgg...ggr", "r.g...g.r", "r..g.g..r", " r..g..r ", " rggg..r ",
            "  rg.gr  ", "   rgr   ", "    r    "
    };

    private CovenSpellFx() {}

    private static float unit(float value) { return Math.clamp(value,0,1); }
    private static void dot(PixelSprite s, Vector3f point, int color, int priority, int size) {
        s.plot(point.x,point.y,point.z,color,priority,size);
    }

    static void shield(PixelSprite s, Vector3f hit, Vector3f normal, float age, Pixels.Ramp ramp) {
        if (normal.lengthSquared()<0.01F) normal.set(s.right()).cross(s.up()).normalize();
        Vector3f right = Math.abs(normal.y)>0.94F ? new Vector3f(1,0,0) : new Vector3f(0,1,0).cross(normal).normalize();
        Vector3f up = new Vector3f(normal).cross(right).normalize();
        for (int pane=-1; pane<=1; pane++) {
            int side = Math.abs(pane);
            float phase = age-side*1.5F;
            if (phase<0) continue;
            float spread = unit((phase+1)/3);
            float shatter = unit((phase-7)/7);
            float fade = unit((16-age)/4);
            var center = new Vector3f(hit).fma(0.09F,normal)
                    .fma(pane*(0.29F+0.18F*spread+0.12F*shatter),right)
                    .fma(side*(0.07F-0.14F*shatter),up);
            float scale = side==0 ? P : P*0.76F;
            for (int y=0; y<WARD.length; y++) {
                String row=WARD[y];
                for (int x=0; x<row.length(); x++) {
                    char cell=row.charAt(x);
                    if (cell==' ') continue;
                    float dx=(x-4)*scale, dy=(5.5F-y)*scale;
                    int fragment = x <= (y<5 ? 4 : 3) ? -1 : 1;
                    var pixel=new Vector3f(center).fma(dx*spread+fragment*shatter*0.12F,right)
                            .fma(dy*(0.7F+0.3F*spread)-shatter*shatter*(fragment+2)*0.055F,up)
                            .fma(-Math.abs(dx)*0.28F-side*0.07F,normal);
                    boolean crack=side==0 && phase>2 && y<phase*1.6F && x==(y<4 ? 4 : y<7 ? 3 : 4);
                    int step=crack ? 0 : cell=='r' ? 5 : cell=='l' ? 1 : cell=='g' ? 3 : 4;
                    if (phase<3 && y<6) step=Math.max(0,step-2);
                    float alpha=cell=='.' && !crack ? 0.27F : 1;
                    dot(s,pixel,Glow.withAlpha(ramp.color(step),alpha*fade),crack ? 4 : cell=='.' ? 1 : 2,1);
                }
            }
        }
        if (age<5) {
            float flash=1-age/5;
            s.line(new Vector3f(hit).fma(-0.22F*flash,right),new Vector3f(hit).fma(0.22F*flash,right),ramp.opaque(0),5,1);
            s.line(new Vector3f(hit).fma(-0.27F*flash,up),new Vector3f(hit).fma(0.27F*flash,up),ramp.opaque(1),5,1);
        }
    }

    private static Vector3f radial(Vector3f center, float angle, float radius, float height) {
        return new Vector3f(center).add(Mth.cos(angle)*radius,height,Mth.sin(angle)*radius);
    }

    static void roots(PixelSprite s, Vector3f caster, Vector3f feet, float age, int duration) {
        float towards = (float)Math.atan2(caster.z-feet.z,caster.x-feet.x);
        float fade = unit((duration-age)/5);
        for (int i=0;i<4;i++) {
            float phase = age-i*1.25F;
            if (phase<0) continue;
            float open = unit((phase+1)/10)*unit((duration-age-i*0.4F)/7);
            float angle = towards+i*TURN/4;
            float height=i%2==0 ? 0.69F : 0.44F;
            Vector3f start=radial(feet,angle-0.36F,0.81F-i*0.045F,0.03F);
            Vector3f knuckle=radial(feet,angle,0.41F,0.09F);
            Vector3f coil=radial(feet,angle+0.65F,0.28F,height*0.46F);
            Vector3f tip=radial(feet,angle+1.35F,0.32F,height);
            bark(s,start,knuckle,unit(open*3),fade);
            bark(s,knuckle,coil,unit(open*3-1),fade);
            bark(s,coil,tip,unit(open*3-2),fade);
            if (open>0.72F) {
                float leaf=unit((open-0.72F)/0.28F);
                var mid=radial(coil,angle-0.5F,leaf*0.19F,leaf*0.14F);
                var end=radial(coil,angle-0.55F,leaf*0.34F,leaf*0.25F);
                s.line(coil,mid,Glow.withAlpha(0x365747,fade),3,3);
                s.line(mid,end,Glow.withAlpha(0x78A75A,fade),4,2);
                s.line(new Vector3f(mid).add(0,P,0),end,Glow.withAlpha(0xC3D689,fade),5,1);
            }
        }
    }

    private static void bark(PixelSprite s, Vector3f from, Vector3f to, float t, float fade) {
        if (t<=0) return;
        var tip=new Vector3f(from).lerp(to,t);
        s.line(from,tip,Glow.withAlpha(0x503A31,fade),1,3);
        s.line(from,tip,Glow.withAlpha(0x926E49,fade),2,1);
        if (t<1) dot(s,tip,Glow.withAlpha(0xC6D990,fade),4,2);
    }

    static void oath(PixelSprite s, Vector3f floor, Vector3f clasp, float age, Pixels.Ramp ramp) {
        for (int i=0;i<4;i++) {
            float phase = age-i*5;
            if (phase<0 || phase>19) continue;
            float a=i*TURN/4;
            Vector3f wick=radial(floor,a,2,0.48F);
            Vector3f last=wick;
            float head=unit(phase/13);
            float tail=unit((phase-6)/13);
            for (int j=0;j<=9;j++) {
                float t=Mth.lerp(j/9F,tail,head);
                float arc=Mth.sin(Mth.PI*t);
                var point=new Vector3f(wick).lerp(clasp,t).add(-Mth.sin(a)*arc*0.29F,arc*0.55F,Mth.cos(a)*arc*0.29F);
                if (j>0) {
                    s.line(last,point,Glow.withAlpha(ramp.color(5),unit((19-phase)/3)),1,2);
                    s.line(last,point,Glow.withAlpha(ramp.color(j>5 ? 1 : 3),unit((19-phase)/3)),2,1);
                }
                last=point;
            }
            if (phase<=13) dot(s,last,ramp.opaque(0),4,2);
            if (phase<5) {
                var flare=new Vector3f(wick).add(0,P,0);
                s.line(wick,new Vector3f(flare).add(0,(1-phase/5)*0.18F,0),ramp.opaque(1),3,2);
            }
        }
        if (age>=13) {
            float pulse=age<28 ? 1-((age-13)%5)/5 : unit((36-age)/8);
            float r=P*(1+2*pulse);
            var top=new Vector3f(clasp).fma(r,s.up());
            var base=new Vector3f(clasp).fma(-r,s.up());
            for (int side : new int[]{-1,1}) {
                var edge=new Vector3f(clasp).fma(side*r,s.right());
                s.line(top,edge,Glow.withAlpha(ramp.color(2),pulse),2,1);
                s.line(edge,base,Glow.withAlpha(ramp.color(4),pulse),2,1);
            }
            dot(s,clasp,Glow.withAlpha(ramp.color(0),unit((36-age)/6)),4,2);
        }
    }
}
