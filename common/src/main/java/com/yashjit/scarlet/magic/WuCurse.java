package com.yashjit.scarlet.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The ballad banishes the curse. When the ward expires the coven can fight it directly. */
public final class WuCurse extends Mob {
    public static final int HOVER=0, WARN=1, DIVE=2, RECOIL=3, BANISH=4;
    private static final EntityDataAccessor<Integer> POSE_ID=SynchedEntityData.defineId(WuCurse.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WOUNDS=SynchedEntityData.defineId(WuCurse.class,EntityDataSerializers.INT);
    private ServerPlayer quarry;
    private int nextAttack=45, phaseEnds;

    public WuCurse(EntityType<? extends WuCurse> type,Level level) {
        super(type,level);
        noPhysics=true;
        setNoGravity(true);
        setNoAi(true);
        setPersistenceRequired();
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE_ID,HOVER);
        builder.define(WOUNDS,0);
    }
    public int flightPose() { return entityData.get(POSE_ID); }
    public int wounds() { return entityData.get(WOUNDS); }
    ServerPlayer quarry() { return quarry; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount) {
        if (!ProtectionTrial.exposed(level,this) || !super.hurtServer(level,source,amount)) return false;
        ProtectionTrial.wounded(level,this);
        return true;
    }
    @Override public void die(DamageSource source) {
        if(level() instanceof ServerLevel l) ProtectionTrial.defeated(l,this);
        super.die(source);
    }
    @Override public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (level() instanceof ServerLevel server) ProtectionTrial.fly(server,this);
    }
    void recoil(int wounds) {
        entityData.set(WOUNDS,wounds);
        entityData.set(POSE_ID,RECOIL);
        phaseEnds=tickCount+22;
        nextAttack=tickCount+65;
        quarry=null;
    }
    void fly(ServerLevel level,BlockPos base,ServerPlayer exposed,int wounds,boolean banishing) {
        entityData.set(WOUNDS,wounds);
        var perch=Vec3.atBottomCenterOf(base.offset(10,3,0));
        var hover=perch.add(1.4*Math.cos(tickCount*.028),.26*Math.sin(tickCount*.09),1.4*Math.sin(tickCount*.028));
        if (banishing) {
            entityData.set(POSE_ID,BANISH);
            glide(perch,.22);
            if (tickCount%2==0) level.sendParticles(ParticleTypes.FLAME,getX(),getY()+.85,getZ(),7,.48,.67,.32,.04);
            return;
        }
        int pose=flightPose();
        if ((pose==WARN || pose==DIVE) && quarry!=exposed) {
            entityData.set(POSE_ID,HOVER);
            nextAttack=tickCount+30;
            quarry=null;
            pose=HOVER;
        }
        if (pose==HOVER && exposed!=null && tickCount>=nextAttack) {
            quarry=exposed;
            entityData.set(POSE_ID,WARN);
            phaseEnds=tickCount+24;
            level.playSound(null,blockPosition(),SoundEvents.PHANTOM_SWOOP,SoundSource.HOSTILE,.8F,.66F);
            pose=WARN;
        }
        if (pose==WARN && tickCount>=phaseEnds) {
            entityData.set(POSE_ID,DIVE);
            phaseEnds=tickCount+34;
            pose=DIVE;
        }
        if (pose==DIVE) {
            var shoulder=quarry.position().add(0,.85,0);
            glide(shoulder,.43);
            boolean hit=position().distanceToSqr(shoulder)<1.25;
            if (hit) {
                quarry.hurtServer(level,damageSources().magic(),3);
                level.sendParticles(ParticleTypes.SMOKE,quarry.getX(),quarry.getY()+1.4,quarry.getZ(),10,.27,.12,.22,.025);
            }
            if (hit || tickCount>=phaseEnds) {
                nextAttack=tickCount+95;
                entityData.set(POSE_ID,HOVER);
                quarry=null;
            }
        } else {
            if (pose==RECOIL && tickCount>=phaseEnds) entityData.set(POSE_ID,HOVER);
            glide(hover,pose==WARN?.045:.18);
            face(exposed==null ? Vec3.atCenterOf(base.offset(4,2,0)) : exposed.position());
        }
    }
    private void glide(Vec3 destination,double speed) {
        var delta=destination.subtract(position());
        setPos(position().add(delta.scale(Math.min(1,speed/Math.max(.001,delta.length())))));
        if (flightPose()==DIVE) face(destination);
    }
    private void face(Vec3 at) {
        float yaw=(float)Math.toDegrees(Math.atan2(getX()-at.x,at.z-getZ()));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }
}
