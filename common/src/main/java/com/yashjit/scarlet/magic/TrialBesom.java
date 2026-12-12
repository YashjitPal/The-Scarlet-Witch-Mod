package com.yashjit.scarlet.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TrialBesom extends Mob {
    private BlockPos camp;
    private int elapsed;
    public TrialBesom(EntityType<? extends TrialBesom> type,Level level) {
        super(type,level); setNoAi(true); setNoGravity(true); noPhysics=true;
    }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (camp==null || !(getFirstPassenger() instanceof ServerPlayer player)) { discard(); return; }
        double t=Math.min(1,++elapsed/84.0);
        double arc=Math.sin(t*Math.PI);
        setPos(camp.getX()+.5-9-20*t,camp.getY()+1+arc*5,camp.getZ()+.5+Math.sin(t*Math.PI*2)*.9);
        setDeltaMovement(Vec3.ZERO); setYBodyRot(90); setYHeadRot(90);
        player.resetFallDistance();
        if (tickCount%5==0) level.sendParticles(ParticleTypes.END_ROD,getX()+.65,getY()+.2,getZ(),1,.15,.1,.12,0);
        if (t>=1) {
            player.stopRiding();
            player.teleportTo(level,getX(),camp.getY()+1,getZ(),java.util.Set.of(),90,0,false);
            discard();
        }
    }
    @Override public boolean hurtServer(ServerLevel l,DamageSource s,float amount) { return false; }
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        if(camp!=null) out.store("Camp",BlockPos.CODEC,camp);
        out.putInt("Flight",elapsed);
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        camp=in.read("Camp",BlockPos.CODEC).orElse(null);
        elapsed=in.getIntOr("Flight",0);
    }
}
