package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.client.render.*;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.network.RoadCastPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Road magic shares the other wheels' world-space texel grid. Each tradition has its own moving silhouette. */
public final class RoadFx {
    private record Mark(RoadCastPayload cast, Spell spell, long born) {}
    private static final List<Mark> marks=new ArrayList<>();
    private static ClientLevel world;
    private static final float TAU=2*Mth.PI;
    private RoadFx() {}

    private static void in(ClientLevel level) {
        if (world!=level) { marks.clear(); world=level; }
    }
    public static void receive(RoadCastPayload cast) {
        in(Minecraft.getInstance().level);
        Spell spell=Spell.byIndex(cast.spell());
        if (world==null || !spell.roadOnly()) return;
        if (marks.size()>=96) marks.removeFirst();
        marks.add(new Mark(cast,spell,world.getGameTime()));
    }

    public static boolean deathVisage(int entity) {
        in(Minecraft.getInstance().level);
        if (world==null) return false;
        long now=world.getGameTime();
        for (var m:marks) if (m.cast.caster()==entity && m.spell==Spell.DEATHS_HARVEST && now-m.born<28) return true;
        return false;
    }

    public static void submit(SubmitNodeCollector nodes, PoseStack poses) {
        var mc=Minecraft.getInstance();
        in(mc.level);
        if (world==null || marks.isEmpty()) return;
        float partial=mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double now=world.getGameTime()+partial;
        var camera=mc.gameRenderer.mainCamera().position();
        marks.removeIf(m -> now-m.born>=28);
        for (var m:marks) {
            var event=m.cast;
            var actor=world.getEntity(event.target());
            Vec3 feet=actor!=null && actor.position().distanceToSqr(event.to())<36 ? actor.getPosition(partial) : event.to();
            if (camera.distanceToSqr(feet)>80*80) continue;
            Vector3f at=feet.subtract(camera).toVector3f();
            Vector3f from=event.from().subtract(camera).toVector3f().add(0,-0.24F,0);
            var witch=RoadWitch.ofSpell(m.spell);
            var ramp=Pixels.Ramp.ofRoad(witch);
            float age=(float)(now-m.born), fade=Math.clamp((28-age)/7,0,1);
            GlowPass.submitPixels(nodes,poses,(pose,buf) -> {
                var ink=PixelSprite.inWorld(pose,at.x,at.y+0.65F,at.z);
                switch(witch) {
                    case ALICE -> fire(ink,ramp,m.spell,from,at,age,fade);
                    case JEN -> brew(ink,ramp,m.spell,from,at,age,fade);
                    case LILIA -> cards(ink,ramp,m.spell,from,at,age,fade);
                    case RIO -> green(ink,ramp,m.spell,from,at,age,fade);
                }
                ink.draw(buf);
            });
        }
    }

    private static Vector3f radial(Vector3f p,float angle,float radius,float y) {
        return new Vector3f(p).add(Mth.cos(angle)*radius,y,Mth.sin(angle)*radius);
    }
    private static void line(PixelSprite s,Vector3f a,Vector3f b,Pixels.Ramp ramp,float fade,int width) {
        s.line(a,b,Glow.withAlpha(ramp.color(5),fade),1,width+1);
        s.line(a,b,Glow.withAlpha(ramp.color(2),fade),2,width);
    }
    private static void spark(PixelSprite s, Vector3f p, Pixels.Ramp ramp,float fade,int size) {
        s.plot(p.x,p.y,p.z,Glow.withAlpha(ramp.color(0),fade),4,size);
    }
    private static final String[] NOTE={"...xx","...xx","...x.","...x.",".xxx.","xxx..",".x..."};
    private static final String[] AEGIS={"...x...","..xxx..","xx...xx","x..x..x",".x.x.x.","..x.x..","...x..."};
    private static final String[] FLASK={"..xxx..","...x...","..x.x..",".x...x.","x.xxx.x","x.xxxxx",".xxxxx."};
    private static final String[] MOON={"...xxx.",".xxx...","xxx....","xxx....",".xxx...","..xxxx.","....xxx"};
    private static final String[] LEAF={"...x...","..xxx..",".xx.xx.","xx.x.xx",".xx.xx.","..xxx..","...x..."};
    private static final String[] BLOOM={"...x...","..xxx..","xx.x.xx",".xxxxx.","xx.x.xx","..xxx..","...x..."};

    /** Draw runs of native-size texels so the glyph retains its silhouette as it turns. */
    private static void stamp(PixelSprite ink,Vector3f center,Vector3f right,Vector3f up,
                              String[] rows,float unit,int color,float alpha) {
        float middle=(rows[0].length()-1)*0.5F;
        for (int y=0;y<rows.length;y++) {
            String row=rows[y];
            for (int x=0;x<row.length();x++) {
                if (row.charAt(x)!='x') continue;
                int end=x;
                while(end+1<row.length() && row.charAt(end+1)=='x') end++;
                var first=new Vector3f(center).fma((x-middle)*unit,right).fma(((rows.length-1)*0.5F-y)*unit,up);
                ink.line(first,new Vector3f(first).fma((end-x)*unit,right),Glow.withAlpha(color,alpha),5,1);
                x=end;
            }
        }
    }
    private static void fire(PixelSprite s,Pixels.Ramp r,Spell spell,Vector3f from,Vector3f at,float age,float fade) {
        if (spell==Spell.EMBER_CHORD) {
            var end=new Vector3f(at).add(0,0.9F,0);
            for(int n=0;n<3;n++) for(int j=0;j<8;j++) {
                float t=Math.clamp((age-j*0.55F)/7,0,1);
                var p=new Vector3f(from).lerp(end,t);
                var q=radial(p,n*TAU/3+t*10,0.16F*Mth.sin(t*Mth.PI),0.08F*Mth.sin(t*12+n));
                spark(s,q,r,fade*(1-j/11F),j<2?3:1);
            }
            for (int i=0;i<3;i++) {
                float t=Math.clamp((age-2*i)/8,0,1);
                var note=new Vector3f(from).lerp(end,t).add(0,0.18F*Mth.sin(t*Mth.PI+i),0);
                if (t>0 && t<1) stamp(s,note,s.right(),s.up(),NOTE,0.07F,r.color(1),fade);
            }
        } else if (spell==Spell.WARDING_VERSE) {
            float lift=Math.min(1,age/6);
            for(int i=0;i<3;i++) {
                var seal=radial(at,i*TAU/3+age*0.055F,0.79F,0.5F+0.65F*lift);
                stamp(s,seal,s.right(),s.up(),AEGIS,0.085F,r.color(1),fade);
            }
        } else if (spell==Spell.CINDER_STEP) {
            for(int i=1;i<=5;i++) {
                float t=i/6F;
                var heel=new Vector3f(at).lerp(from,t);
                heel.y=at.y+0.08F; heel.fma((i%2-0.5F)*0.32F,s.right());
                var tip=new Vector3f(heel).add(0,0.24F+0.19F*Mth.sin(age*0.35F+i),0);
                line(s,heel,tip,r,fade*(1-t*0.5F),2);
            }
        } else if (spell==Spell.COUNTERMELODY || spell==Spell.BALLAD_WARD) {
            for(int i=0;i<8;i++) {
                float angle=i*TAU/8+age*0.035F;
                var note=radial(at,angle,(spell==Spell.BALLAD_WARD?6.8F:4)*Math.min(1,(age+1)/12),0.55F+0.4F*Mth.sin(angle*2));
                stamp(s,note,s.right(),s.up(),NOTE,0.065F,r.color(1),fade);
            }
        }
        int count=switch(spell){case BALLAD_WARD->16;case CINDER_STEP->6;case COUNTERMELODY->8;default->12;};
        float size=switch(spell){case RING_OF_FIRE->5;case BALLAD_WARD->7;case EMBER_CHORD->0.48F;default->0.76F;};
        float grow=Math.min(1,(age+1)/11);
        for(int i=0;i<count;i++){
            float a=i*TAU/count, h=spell==Spell.WARDING_VERSE ? 0.86F : 0.09F;
            var base=radial(at,a,size*grow,h);
            var corner=radial(at,a+0.11F,size*grow,h+0.18F);
            var flame=radial(at,a+0.04F,size*grow*0.96F,h+0.37F+0.13F*Mth.sin(i*4+age*0.45F));
            if (spell==Spell.CINDER_STEP) { base.z+=age*0.035F; }
            if (spell==Spell.COUNTERMELODY) { base.y+=age*0.045F; corner.y+=age*0.045F; flame.y+=age*0.045F; }
            line(s,base,corner,r,fade,2); line(s,corner,flame,r,fade,1);
            if (spell==Spell.BALLAD_WARD || spell==Spell.WARDING_VERSE)
                line(s,base,radial(at,a+TAU/count,size*grow,h),r,fade,1);
            spark(s,flame,r,fade,1);
        }
    }
    private static void brew(PixelSprite s,Pixels.Ramp r,Spell spell,Vector3f from,Vector3f at,float age,float fade) {
        float flight=Math.min(1,age/7);
        var drop=new Vector3f(from).lerp(new Vector3f(at).add(0,0.35F,0),flight);
        drop.y+=0.65F*Mth.sin(flight*Mth.PI);
        if (age<8) {
            float roll=flight*2.1F;
            var up=new Vector3f(s.up()).mul(Mth.cos(roll)).fma(Mth.sin(roll),s.right());
            var side=new Vector3f(s.right()).mul(Mth.cos(roll)).fma(-Mth.sin(roll),s.up());
            stamp(s,drop,side,up,FLASK,0.073F,0xFFE7DD,1);
            spark(s,new Vector3f(drop).fma(-0.10F,up),r,1,2);
            return;
        }
        float t=(age-7)/20;
        if (spell==Spell.HEALING_DRAUGHT || spell==Spell.MOONWATER || spell==Spell.QUICKSILVER) {
            var center=new Vector3f(at).add(0,1.05F+0.35F*t,0);
            if (spell==Spell.MOONWATER) stamp(s,center,s.right(),s.up(),MOON,0.105F,0xE5F0F3,fade);
            for (int i=0;i<3;i++) {
                Vector3f previous=null;
                for (int j=0;j<=7;j++) {
                    float f=j/7F;
                    float angle=i*TAU/3+f*2.2F+age*0.16F;
                    var point=radial(at,angle,0.63F-0.24F*f,
                            spell==Spell.MOONWATER ? 1.9F-f*1.45F-t*0.25F : 0.12F+f+0.55F*t);
                    if (previous!=null) line(s,previous,point,r,fade*(0.4F+f*0.6F),spell==Spell.QUICKSILVER?2:1);
                    previous=point;
                }
            }
            if (spell==Spell.HEALING_DRAUGHT) {
                for(int i=0;i<4;i++) {
                    var cross=radial(at,i*TAU/4+0.6F,0.53F,0.45F+t*1.35F);
                    line(s,new Vector3f(cross).fma(-0.12F,s.right()),new Vector3f(cross).fma(0.12F,s.right()),r,fade,1);
                    line(s,new Vector3f(cross).fma(-0.12F,s.up()),new Vector3f(cross).fma(0.12F,s.up()),r,fade,1);
                }
            }
            return;
        }
        int count=spell==Spell.SLEEPING_MIST ? 17 : 10;
        float reach=switch(spell){case UNBINDING_BATH->6;case SLEEPING_MIST->3;case CAUSTIC_SPLASH->2.5F;default->0.57F;};
        for(int i=0;i<count;i++) {
            float a=i*2.4F+(spell==Spell.QUICKSILVER ? age*0.17F : t);
            float y=switch(spell){case CAUSTIC_SPLASH->0.12F+1.12F*Mth.sin(t*Mth.PI);
                case SLEEPING_MIST->0.36F+i%4*0.15F;case MOONWATER->1.8F*(1-t);default->0.12F+t*(1+i%3*0.32F);};
            var bubble=radial(at,a,reach*(0.2F+0.8F*t)*(0.68F+i%3*0.16F),y);
            if (spell==Spell.CAUSTIC_SPLASH) {
                var tail=radial(at,a,reach*t*0.62F,y*0.65F);
                line(s,tail,bubble,r,fade,2);
            } else if (spell==Spell.SLEEPING_MIST && i%4==0) {
                stamp(s,bubble,s.right(),s.up(),MOON,0.058F,0xDBB5DE,fade);
            } else if (spell==Spell.UNBINDING_BATH) {
                line(s,bubble,radial(at,a+0.24F,reach*t,0.12F),r,fade,1);
            }
            float radius=0.085F+i%3*0.033F;
            var previous=new Vector3f(bubble).fma(radius,s.right());
            for(int j=1;j<=6;j++){
                var next=new Vector3f(bubble).fma(radius*Mth.cos(j*TAU/6),s.right()).fma(radius*Mth.sin(j*TAU/6),s.up());
                line(s,previous,next,r,fade,1); previous=next;
            }
            spark(s,new Vector3f(bubble).fma(radius*0.6F,s.up()),r,fade,1);
        }
    }
    private static void cards(PixelSprite s,Pixels.Ramp r,Spell spell,Vector3f from,Vector3f at,float age,float fade) {
        int count=switch(spell){case ACE_OF_SWORDS,DEATH_REVERSED->1;case THREE_OF_PENTACLES->3;case WHEEL_OF_FORTUNE->8;default->4;};
        for(int i=0;i<count;i++){
            float a=i*TAU/count+age*(spell==Spell.WHEEL_OF_FORTUNE ? 0.19F : 0.055F);
            var c=radial(at,a,count==1 ? 0 : 1.02F,1.34F+0.12F*Mth.sin(a));
            if(count==1) c.fma(0.54F,s.right());
            if(spell==Spell.THREE_OF_PENTACLES || spell==Spell.HIGH_PRIESTESS)
                c=new Vector3f(from).lerp(c,Math.clamp((age-i+1)/6,0,1));
            if(spell==Spell.ACE_OF_SWORDS) c=new Vector3f(from).lerp(c,Math.min(1,age/8));
            if(spell==Spell.REVERSED_TOWER) c.y+=age*0.045F;
            float turn=spell==Spell.DEATH_REVERSED ? Math.min(1,age/14)*Mth.PI : 0.18F*Mth.sin(a);
            var up=new Vector3f(s.up()).mul(Mth.cos(turn)).fma(Mth.sin(turn),s.right());
            var right=new Vector3f(s.right()).mul(Mth.cos(turn)).fma(-Mth.sin(turn),s.up());
            Vector3f top=new Vector3f(c).fma(0.40F,up), bottom=new Vector3f(c).fma(-0.40F,up);
            Vector3f tl=new Vector3f(top).fma(-0.25F,right), tr=new Vector3f(top).fma(0.25F,right);
            Vector3f bl=new Vector3f(bottom).fma(-0.25F,right), br=new Vector3f(bottom).fma(0.25F,right);
            for(int row=1;row<12;row++) {
                float y=row/12F;
                s.line(new Vector3f(tl).lerp(bl,y),new Vector3f(tr).lerp(br,y),Glow.withAlpha(0x403046,fade),0,2);
            }
            line(s,tl,tr,r,fade,1);line(s,tr,br,r,fade,1);line(s,br,bl,r,fade,1);line(s,bl,tl,r,fade,1);
            for(var corner : new Vector3f[]{tl,tr,bl,br}) spark(s,corner,r,fade,1);
            switch(spell) {
                case ACE_OF_SWORDS -> {
                    line(s,top,bottom,r,fade,1);
                    var hilt=new Vector3f(c).fma(-0.11F,up);
                    line(s,new Vector3f(hilt).fma(-0.1F,right),new Vector3f(hilt).fma(0.1F,right),r,fade,1);
                }
                case HIGH_PRIESTESS -> {
                    var pupil=new Vector3f(c).fma(0.035F,up);
                    spark(s,pupil,r,fade,2);
                    line(s,new Vector3f(c).fma(-0.12F,right),new Vector3f(c).fma(0.11F,up),r,fade,1);
                    line(s,new Vector3f(c).fma(0.11F,up),new Vector3f(c).fma(0.12F,right),r,fade,1);
                }
                case THREE_OF_PENTACLES -> {
                    for(int k=0;k<3;k++) spark(s,new Vector3f(c).fma(0.11F*Mth.cos(k*TAU/3),right)
                            .fma(0.11F*Mth.sin(k*TAU/3),up),r,fade,2);
                }
                case REVERSED_TOWER -> {
                    line(s,top,new Vector3f(c).fma(-0.10F,right),r,fade,1);
                    line(s,new Vector3f(c).fma(0.10F,right),bottom,r,fade,1);
                }
                case WHEEL_OF_FORTUNE -> { stamp(s,c,right,up,AEGIS,0.058F,r.color(1),fade); }
                case DEATH_REVERSED -> {
                    line(s,new Vector3f(c).fma(-0.08F,right),new Vector3f(c).fma(0.08F,right),r,fade,3);
                    spark(s,new Vector3f(c).fma(-0.1F,up),r,fade,2);
                }
                default -> throw new IllegalArgumentException(spell.id());
            }
        }
    }
    private static void green(PixelSprite s,Pixels.Ramp r,Spell spell,Vector3f from,Vector3f at,float age,float fade) {
        if(spell==Spell.DEATHS_HARVEST || spell==Spell.GRAVE_BLOOM) {
            for(int i=0;i<7;i++) {
                float t=Math.clamp(age/24,0,1), angle=i*TAU/7+t*0.52F;
                var flower=radial(at,angle,spell==Spell.DEATHS_HARVEST ? 5.7F*(1-t)+0.32F : 4.7F*t,
                        0.18F+0.72F*Mth.sin(Mth.PI*t));
                stamp(s,flower,s.right(),s.up(),spell==Spell.DEATHS_HARVEST?BLOOM:LEAF,0.065F,
                        spell==Spell.DEATHS_HARVEST?0xE5DDB9:0xB294AE,fade);
            }
        }
        if(spell==Spell.THORN_KNIFE || spell==Spell.REAPING_TOUCH) {
            var end=new Vector3f(at).add(0,1,0);
            float t=Math.min(1,age/8);
            var tip=spell==Spell.THORN_KNIFE ? new Vector3f(from).lerp(end,t) : new Vector3f(end).lerp(from,t);
            var tail=spell==Spell.THORN_KNIFE ? new Vector3f(from).lerp(end,Math.max(0,t-0.18F)) : new Vector3f(end).lerp(from,Math.max(0,t-0.18F));
            line(s,tail,tip,r,fade,3); spark(s,tip,r,fade,2);
        }
        float grow=Math.min(1,(age+1)/9);
        float reach=switch(spell){case DEATHS_HARVEST,WILD_GROWTH->6;case GRAVE_BLOOM->5;default->0.48F;};
        if(spell==Spell.DEATHS_HARVEST) grow=1-Math.min(0.9F,age/28);
        for(int i=0;i<7;i++){
            float a=i*TAU/7;
            var root=radial(at,a,reach*grow,0.06F);
            var bend=radial(at,a+0.23F,reach*grow*0.82F,0.26F*grow);
            var tip=radial(at,a+0.5F,reach*grow*0.78F,(spell==Spell.GREEN_BIND ? 1.14F : 0.55F)*grow);
            line(s,root,bend,r,fade,2);line(s,bend,tip,r,fade,2);
            var leaf=radial(tip,a,0.21F,0.10F);
            line(s,tip,leaf,r,fade,2);
            if (spell==Spell.GRAVE_BLOOM || spell==Spell.WILD_GROWTH) {
                for(int k=0;k<4;k++) {var petal=radial(tip,k*TAU/4,0.12F,0.08F);s.plot(petal.x,petal.y,petal.z,
                    Glow.withAlpha(spell==Spell.GRAVE_BLOOM ? 0x885478 : 0xDACCC0,fade),3,2);}
            }
        }
    }
}
