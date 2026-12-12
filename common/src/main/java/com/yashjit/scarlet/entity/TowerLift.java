package com.yashjit.scarlet.entity;

import com.yashjit.scarlet.player.Mindspace;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The entity's collision box is the cabin deck. The shaft and landing grilles belong to the tower. */
public final class TowerLift extends Entity {
    private static final EntityDataAccessor<Integer> DOOR = SynchedEntityData.defineId(TowerLift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(TowerLift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CALLS = SynchedEntityData.defineId(TowerLift.class, EntityDataSerializers.INT);
    private static final int DOOR_TICKS = 18;
    private int floor, clock, dwell;
    private boolean travelling;
    private float previousDoor;

    public TowerLift(EntityType<? extends TowerLift> type, Level level) {
        super(type,level);
        noPhysics = true;
        setNoGravity(true);
    }
    public static int height(int floor) { return 68+10*floor; }
    public int floor() { return floor; }
    public int target() { return entityData.get(TARGET); }
    public int calls() { return entityData.get(CALLS); }
    public boolean open() { return !travelling && entityData.get(DOOR)==DOOR_TICKS; }
    public float opening(float partial) {
        float t = (previousDoor+(entityData.get(DOOR)-previousDoor)*partial)/DOOR_TICKS;
        return t*t*(3-2*t);
    }
    public static TowerLift find(ServerLevel level, int x, int z) {
        var lifts = level.getEntitiesOfClass(TowerLift.class,new AABB(x+2,64,z-15,x+7,104,z-8));
        return lifts.isEmpty() ? null : lifts.getFirst();
    }
    public void call(int stop) {
        if (stop < 0 || stop > 3) return;
        if (!travelling && stop == floor && clock == 0) { dwell = 24; return; }
        entityData.set(CALLS,calls() | 1<<stop);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DOOR,DOOR_TICKS); b.define(TARGET,0); b.define(CALLS,0);
    }
    @Override protected AABB makeBoundingBox(Vec3 at) {
        return new AABB(at.x-2.49,at.y-0.22,at.z-2.49,at.x+2.49,at.y,at.z+3.49);
    }
    @Override public boolean canBeCollidedWith(Entity other) { return true; }
    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this,2); }
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float v) { return false; }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world)) {
            previousDoor += (entityData.get(DOOR)-previousDoor)*0.65F;
            return;
        }
        int door = entityData.get(DOOR);
        int cx = Mindspace.cell(getX()), cz = Mindspace.cell(getZ());
        if (travelling) {
            int duration = 34+Math.abs(target()-floor)*23;
            double t = Math.min(1,++clock/(double)duration);
            double ease = t*t*t*(10+t*(6*t-15));
            double next = height(floor)+(height(target())-height(floor))*ease;
            setPos(getX(),next,getZ());
            if (clock < duration) return;
            floor = target(); clock = 0; travelling = false; dwell = 34;
            entityData.set(CALLS,calls() & ~(1<<floor));
            gate(world,cx,cz,floor,false);
            ejectPassengers();
            chime(SoundEvents.NOTE_BLOCK_CHIME.value(),0.68F,1.0F+floor*0.12F);
            chime(SoundEvents.COPPER_DOOR_OPEN,0.38F,0.84F);
            return;
        }
        boolean reopen = dwell > 0 || calls()==0;
        if (!reopen) {
            var doorway = new AABB(cx+3,height(floor),cz-9.2,cx+6,height(floor)+2.8,cz-7.05);
            if (!world.getEntitiesOfClass(LivingEntity.class,doorway, e -> !e.isSpectator()).isEmpty()) {
                dwell = 14; reopen = true;
            }
        }
        if (reopen) {
            if (door < DOOR_TICKS) entityData.set(DOOR,door+1);
            else if (dwell>0) dwell--;
            return;
        }
        if (door > 0) {
            if (door == DOOR_TICKS) chime(SoundEvents.COPPER_DOOR_CLOSE,0.48F,0.8F);
            entityData.set(DOOR,door-1); return;
        }
        int next = -1;
        for (int f=0;f<4;f++) if ((calls() & 1<<f)!=0 && (next<0 || Math.abs(f-floor)<Math.abs(next-floor))) next=f;
        if (next<0 || next==floor) { entityData.set(CALLS,calls() & ~(1<<floor)); dwell=24; return; }
        var route = new AABB(cx+2.01,Math.min(height(floor),height(next)),cz-13.99,
                cx+6.99,Math.max(height(floor),height(next))+3.1,cz-8.01);
        if (world.getBlockCollisions(this,route).iterator().hasNext()) {
            entityData.set(CALLS,0);
            dwell = 24;
            chime(SoundEvents.NOTE_BLOCK_BASS.value(),0.55F,0.7F);
            return;
        }
        entityData.set(TARGET,next);
        var cabin = getBoundingBox().expandTowards(0,3.05,0);
        for (var rider : world.getEntitiesOfClass(LivingEntity.class,cabin,e -> !e.isSpectator() && !e.isPassenger())) {
            rider.startRiding(this,true,false);
        }
        gate(world,cx,cz,floor,true);
        travelling = true;
        chime(SoundEvents.BEACON_ACTIVATE,0.28F,0.67F);
    }
    private void chime(SoundEvent event,float volume,float pitch) {
        level().playSound(null,getX(),getY()+1,getZ(),event,SoundSource.BLOCKS,volume,pitch);
    }
    @Override protected void positionRider(Entity passenger,MoveFunction move) {
        // Preserve each rider's horizontal position and view through acceleration and braking.
        move.accept(passenger,Math.clamp(passenger.getX(),getX()-2.05,getX()+2.05),getY(),
                Math.clamp(passenger.getZ(),getZ()-2.05,getZ()+2.05));
        passenger.resetFallDistance();
    }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return new Vec3(Math.clamp(passenger.getX(),getX()-2,getX()+2),getY()+0.005,
                Math.clamp(passenger.getZ(),getZ()-2,getZ()+2));
    }
    @Override protected boolean canAddPassenger(Entity rider) { return true; }
    public static void gate(ServerLevel world,int cx,int cz,int floor,boolean closed) {
        for (int x=3;x<=5;x++) for (int y=0;y<3;y++) {
            var pos=new BlockPos(cx+x,height(floor)+y,cz-8);
            var old=world.getBlockState(pos);
            if (closed && old.isAir()) world.setBlockAndUpdate(pos,Blocks.IRON_BARS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.IronBarsBlock.EAST,true)
                    .setValue(net.minecraft.world.level.block.IronBarsBlock.WEST,true));
            if (!closed && old.is(Blocks.IRON_BARS)) world.removeBlock(pos,false);
        }
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        floor=Math.clamp(in.getIntOr("floor",0),0,3);
        entityData.set(TARGET,Math.clamp(in.getIntOr("target",floor),0,3));
        entityData.set(CALLS,in.getIntOr("calls",0)&15);
        entityData.set(DOOR,Math.clamp(in.getIntOr("door",DOOR_TICKS),0,DOOR_TICKS));
        travelling=in.getBooleanOr("travelling",false);
        clock=Math.max(0,in.getIntOr("motion_ticks",0)); dwell=Math.max(0,in.getIntOr("dwell",0));
    }
    @Override protected void addAdditionalSaveData(ValueOutput out) {
        out.putInt("floor",floor); out.putInt("target",target()); out.putInt("calls",calls());
        out.putInt("door",entityData.get(DOOR)); out.putBoolean("travelling",travelling);
        out.putInt("motion_ticks",clock); out.putInt("dwell",dwell);
    }
}
