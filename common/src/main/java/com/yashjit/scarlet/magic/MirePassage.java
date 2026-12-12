package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.player.AgathaForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

public final class MirePassage {
    private static final DustParticleOptions BLUE=new DustParticleOptions(0x497eff,.85F);
    private static final DustParticleOptions EMBER=new DustParticleOptions(0xdf943f,.75F);
    private record Arrival(long time,boolean compelled) {}
    private final Map<ServerPlayer,Arrival> started=new WeakHashMap<>();
    private final Map<ServerPlayer,Integer> heard=new WeakHashMap<>();

    public static int floor(int z) { return -16+Math.clamp((z+98)/8,0,7); }

    void clear() { started.clear(); heard.clear(); }

    void routeCue(ServerPlayer p,BlockPos b,BlockPos at) {
        if(!p.isAlive() || p.isSpectator()) return;
        boolean below=at.getX()>=12 && at.getX()<=14 && at.getZ()>=-68 && at.getZ()<=-63
                && at.getY()<=floor(at.getZ())+2;
        int fromEntrance=at.getZ()+DivinationValley.EXTRA;
        boolean above=fromEntrance>=-111 && fromEntrance<=-106 && Math.abs(at.getX()-DivinationValley.trail(at.getZ()))<=4
                && at.getY()>=DivinationValley.floor(at.getX(),at.getZ())+1;
        if(!above && !below) return;
        int bit=below?2:1;
        int flags=heard.getOrDefault(p,0);
        if((flags&bit)!=0) return;
        heard.put(p,flags|bit);
        p.sendSystemMessage(Component.translatable(below?"divination.mire.seven":"divination.mire.tommy"));
        if(below) {
            var l=p.level();
            for(int i=0;i<7;i++) {
                int z=at.getZ()-3-i;
                var shadow=b.offset(12+i%3,floor(z)+1,z);
                l.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK,
                        shadow.getX()+.5,shadow.getY()+.8,shadow.getZ()+.5,10,.14,.45,.14,0);
            }
            l.playSound(null,p.blockPosition().north(5),SoundEvents.AMBIENT_CAVE.value(),SoundSource.AMBIENT,.85F,.65F);
        }
    }

    boolean play(ServerPlayer player,BlockPos castle) {
        var level=player.level();
        var local=player.blockPosition().subtract(castle);
        if(!player.isAlive() || player.isSpectator() || local.getX() < -16 || local.getX()>12 ||
                local.getZ() < -136 || local.getZ()>-111 || local.getY() < -15 || local.getY()>-7) {
            started.remove(player);
            return false;
        }
        long now=level.getGameTime();
        var start=started.get(player);
        if(start==null) {
            if(local.getY()!=-12 || local.getZ() < -128 || local.getZ()>-122 ||
                    local.getX()!=2) return false;
            boolean compelled=!CrownItem.isWiccan(player) && !AgathaForm.worn(player) &&
                    level.players().stream().anyMatch(other->other.isAlive() && AgathaForm.worn(other)
                            && other.distanceToSqr(player)<100);
            started.put(player,new Arrival(now,compelled));
            player.sendSystemMessage(Component.translatable("divination.mire.alice"));
            var ash=player.getEyePosition().add(player.getLookAngle().scale(.7));
            level.sendParticles(EMBER,ash.x,ash.y,ash.z,10,.13,.12,.13,.02);
            return false;
        }
        long age=now-start.time();
        boolean billy=CrownItem.isWiccan(player);
        var caster=billy?player:level.players().stream().filter(other->other.isAlive() && !other.isSpectator()
                && CrownItem.isWiccan(other) && other.distanceToSqr(player)<144).findFirst().orElse(null);
        var origin=caster==null?Vec3.atBottomCenterOf(castle.offset(0,-10,-129)):caster.getEyePosition().add(0,.2,0);
        int release=start.compelled()?36:20;
        if(age<release) {
            crown(level,origin);
            if(start.compelled()) {
                var gaze=player.getEyePosition().add(player.getLookAngle().scale(.32));
                level.sendParticles(BLUE,gaze.x,gaze.y,gaze.z,5,.11,.024,.04,0);
            }
            return false;
        }
        if(age<release+4) {
            level.playSound(null,player.blockPosition(),SoundEvents.ILLUSIONER_CAST_SPELL,SoundSource.PLAYERS,.8F,1.25F);
            player.sendSystemMessage(Component.translatable(billy?"divination.mire.billy":"divination.mire.wave"));
        }
        if(!billy && age<release+28 && local.getY()>=-12) {
            var target=Vec3.atBottomCenterOf(castle.offset(5,-12,-125));
            var toward=target.subtract(player.position()).multiply(1,0,1);
            var head=player.getEyePosition();
            for(int i=0;i<12;i++) {
                var mote=origin.lerp(head,i/12.0);
                level.sendParticles(BLUE,mote.x,mote.y,mote.z,1,.07,.06,.07,0);
            }
            if(toward.length()>.65) {
                var push=toward.normalize().scale(Math.min(.92,toward.length()*.35));
                player.setDeltaMovement(push.x,age<release+4?.18:player.getDeltaMovement().y,push.z);
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
                return false;
            }
        }
        started.remove(player);
        return true;
    }
    private static void crown(ServerLevel level,Vec3 center) {
        for(int i=0;i<24;i++) {
            double a=i*Math.PI/12;
            double point=Math.pow(Math.max(0,Math.cos(a*4)),3)*.26;
            level.sendParticles(BLUE,center.x+.32*Math.cos(a),center.y+point,center.z+.26*Math.sin(a),1,.01,.01,.01,0);
        }
    }
}
