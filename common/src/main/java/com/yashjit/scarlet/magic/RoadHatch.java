package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.registry.ScarletEntities;
import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class RoadHatch extends Entity {
    public static final float SIZE = 7.5F;
    public static final double RADIUS = SIZE * 62 / 128.0;
    private static final EntityDataAccessor<Long> OPENED = SynchedEntityData.defineId(RoadHatch.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> SUMMONED = SynchedEntityData.defineId(RoadHatch.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> CLEARANCE = SynchedEntityData.defineId(RoadHatch.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> REVEAL_TICK = SynchedEntityData.defineId(RoadHatch.class, EntityDataSerializers.INT);
    private static final int PHASE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS | Block.UPDATE_SUPPRESS_DROPS;
    private List<RoadClearance> obstacles = List.of();
    private int displaced;
    private UUID owner;
    private final java.util.Map<UUID,Vec3> waitForStep=new java.util.HashMap<>();
    private final java.util.Set<Player> walkingOut=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private BlockPos landing;
    private boolean openingRequested;

    public RoadHatch(EntityType<? extends RoadHatch> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static boolean cast(ServerPlayer player) {
        var level = player.level();
        for (var existing : level.getEntitiesOfClass(RoadHatch.class, player.getBoundingBox().inflate(RADIUS,1,RADIUS))) {
            var local = toStairs(player.position().subtract(existing.position()),existing.getYRot());
            if (Math.abs(local.y) > .55 || !inOpening(local.x/RoadFrameCollision.OUTER,local.z/RoadFrameCollision.OUTER)) continue;
            if (!player.getUUID().equals(existing.owner)) return WiccanMagic.tip(player,"unsafe");
            if (!player.isShiftKeyDown()) return WiccanMagic.tip(player,"road_close_hint");
            var road = level.getServer().getLevel(WiccanMagic.ROAD);
            if (road != null && existing.needsView()) {
                var origin=net.minecraft.core.GlobalPos.of(level.dimension(),existing.blockPosition());
                if (road.players().stream().anyMatch(p->!com.yashjit.scarlet.platform.Services.PLAYER_DATA.dreamwalk(p)
                        .roadOrigin().filter(origin::equals).isPresent())) return WiccanMagic.tip(player,"road_in_use");
                for (var guest : List.copyOf(road.players())) {
                    if (!WiccanMagic.leaveRoad(guest)) return WiccanMagic.tip(player,"unsafe");
                }
                WitchesRoad.resetRun(road);
            }
            existing.discard();
            WiccanMagic.tip(player,"road_closed");
            return true;
        }
        var floor = player.blockPosition().below();
        if (!player.onGround() || !level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                || !WiccanMagic.canEdit(player, floor)) return WiccanMagic.tip(player, "ground");
        var nearby = level.getEntitiesOfClass(RoadHatch.class, player.getBoundingBox().inflate(RADIUS));
        if (nearby.stream().anyMatch(hatch -> !player.getUUID().equals(hatch.owner))) return WiccanMagic.tip(player, "unsafe");
        if (nearby.stream().anyMatch(RoadHatch::needsView)) return WiccanMagic.tip(player,"road_close_hint");
        var hatch = new RoadHatch(ScarletEntities.ROAD_HATCH.get(), level);
        hatch.owner = player.getUUID();
        hatch.setPos(floor.getX()+0.5, floor.getY()+1.012, floor.getZ()+0.5);
        hatch.setYRot(player.getDirection().toYRot());
        if (!hatch.planClearance(player, nearby)) return WiccanMagic.tip(player, "road_obstructed");
        if (!level.addFreshEntity(hatch)) return false;
        nearby.forEach(Entity::discard);
        WiccanMagic.tip(player, "road_hatch");
        return true;
    }

    private boolean planClearance(ServerPlayer player, List<RoadHatch> replacing) {
        var plan = new ArrayList<RoadClearance>();
        float angle = (float)Math.toRadians(-getYRot()-90);
        var others = level().getEntitiesOfClass(RoadHatch.class, getBoundingBox().inflate(12));
        for (var local : RoadClearance.SWEEP) {
            var rotated = new Vec3(local).yRot(angle);
            var offset = new BlockPos((int)Math.round(rotated.x),local.getY(),(int)Math.round(rotated.z));
            var pos = blockPosition().offset(offset);
            var state = level().getBlockState(pos);
            for (var hatch : others) {
                if (!state.is(ScarletBlocks.ROAD_CLEARANCE.get()) && replacing.contains(hatch)) continue;
                var relative = pos.subtract(hatch.blockPosition());
                for (var cell : hatch.obstacles) if (cell.offset().equals(relative)) {
                    if (!replacing.contains(hatch)) return false;
                    if (state.is(ScarletBlocks.ROAD_CLEARANCE.get())) state = cell.state();
                    break;
                }
            }
            if (state.isAir()) continue;
            if (state.hasBlockEntity() || state.getDestroySpeed(level(),pos) < 0 || !WiccanMagic.canEdit(player,pos)) return false;
            int start = 3 + (int)(Math.sqrt(local.distSqr(BlockPos.ZERO))*2.3) + Math.floorMod(offset.hashCode(),4);
            plan.add(new RoadClearance(offset,state,start));
        }
        plan.sort(Comparator.comparingInt(RoadClearance::start));
        obstacles = plan;
        entityData.set(CLEARANCE, RoadClearance.pack(plan));
        entityData.set(REVEAL_TICK, plan.isEmpty() ? 0 : plan.getLast().start()+RoadClearance.DISSOLVE_TICKS);
        entityData.set(SUMMONED, level().getGameTime());
        return true;
    }

    public float summonAge(float partial) {
        long start = entityData.get(SUMMONED);
        return start < 0 ? 1000 : level().getGameTime()-start+partial;
    }

    public int revealTick() { return entityData.get(REVEAL_TICK); }
    public String clearance() { return entityData.get(CLEARANCE); }

    private boolean phaseObstacles(ServerLevel level) {
        while (displaced < obstacles.size()) {
            var cell = obstacles.get(displaced);
            if (summonAge(0) < cell.start()) break;
            var pos = blockPosition().offset(cell.offset());
            if (level.isEmptyBlock(pos)) {
                // Grass and snow may disappear after a neighboring obstruction phases.
                // Only restore cells actually displaced by this hatch.
                var remaining = new ArrayList<>(obstacles);
                remaining.remove(displaced);
                obstacles = remaining;
                continue;
            }
            if (level.getBlockState(pos) != cell.state()
                    || !level.setBlock(pos,ScarletBlocks.ROAD_CLEARANCE.get().defaultBlockState(),PHASE_FLAGS)) {
                discard();
                return false;
            }
            displaced++;
        }
        return true;
    }

    @Override public void onRemoval(RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel server) {
            for (int i=0; i<displaced; i++) {
                var cell = obstacles.get(i);
                var pos = blockPosition().offset(cell.offset());
                if (server.getBlockState(pos).is(ScarletBlocks.ROAD_CLEARANCE.get())) {
                    Block.pushEntitiesUp(server.getBlockState(pos),cell.state(),server,pos);
                    server.setBlock(pos,cell.state(),PHASE_FLAGS);
                }
            }
            displaced = 0;
        }
        super.onRemoval(reason);
    }

    public float openAmount(float fraction) {
        long since = entityData.get(OPENED);
        return since < 0 ? 0 : Math.clamp((level().getGameTime() - since + fraction) / 12F, 0, 1);
    }

    private boolean mayUse(ServerPlayer player) {
        return authorized(player)
                && player.getY() >= getY() - 0.10
                && player.getEyePosition().distanceToSqr(position()) <= 64 && player.hasLineOfSight(this);
    }
    private boolean authorized(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && owner != null
                && (owner.equals(player.getUUID()) || com.yashjit.scarlet.entity.CovenRitual.sharesCoven(player,owner));
    }

    boolean canDescend(ServerPlayer player) {
        if (openAmount(0)<1 || !authorized(player) || walkingOut.contains(player)) return false;
        var start = waitForStep.get(player.getUUID());
        return start == null || player.position().subtract(start).horizontalDistanceSqr() >= 0.04;
    }

    public static double edgeX(int i) { return RADIUS * Math.sin(i * Math.PI * 2 / 5); }
    public static double edgeZ(int i) { return -RADIUS * Math.cos(i * Math.PI * 2 / 5); }

    public static boolean inOpening(double x, double z) {
        for (int i = 0; i < 5; i++) {
            double ax = edgeX(i), az = edgeZ(i);
            if ((edgeX(i+1)-ax)*(z-az) - (edgeZ(i+1)-az)*(x-ax) < 0) return false;
        }
        return true;
    }

    /** Coordinates in the stairwell's east/south axes, relative to the head of the flight. */
    public static Vec3 toStairs(Vec3 offset, float hatchYaw) {
        return offset.yRot((float)Math.toRadians(hatchYaw + 90));
    }

    public boolean hasPassage() { return entityData.get(OPENED) >= 0; }
    public boolean isLandingFrame() { return level().dimension() == WiccanMagic.ROAD; }

    static void ensureLandingFrame(ServerLevel road, BlockPos top) {
        road.getChunkAt(top);
        if (!road.getEntitiesOfClass(RoadHatch.class,new net.minecraft.world.phys.AABB(top),
                h -> h.blockPosition().equals(top)).isEmpty()) return;
        var frame = new RoadHatch(ScarletEntities.ROAD_HATCH.get(),road);
        frame.setPos(top.getX()+0.5,top.getY()+0.012,top.getZ()+0.5);
        frame.setYRot(-90);
        road.addFreshEntity(frame);
    }
    boolean needsView() { return openingRequested || hasPassage(); }

    BlockPos landing(ServerLevel level) {
        if (landing == null) {
            var road = level.getServer().getLevel(WiccanMagic.ROAD);
            if (road != null) landing = WitchesRoad.open(road);
        }
        return landing;
    }

    @Override
    public InteractionResult interact(Player user, InteractionHand hand, Vec3 hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (user instanceof ServerPlayer player) {
            if (player.isShiftKeyDown() && com.yashjit.scarlet.magic.Magic.state(player).selectedSpell()==Spell.WITCHES_ROAD)
                return InteractionResult.PASS;
            if (!mayUse(player)) return InteractionResult.FAIL;
            if (summonAge(0) < revealTick()+12) return InteractionResult.PASS;
            if (!needsView()) {
                if (landing(player.level()) == null) {
                    WiccanMagic.tip(player, "road_missing");
                    return InteractionResult.FAIL;
                }
                waitForStep.put(player.getUUID(),player.position());
                openingRequested = true;
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || isLandingFrame()) return;
        if (owner == null) {
            discard();
            return;
        }
        if (!phaseObstacles(server) || !needsView() || landing(server) == null) return;
        if (openingRequested) {
            var viewer = server.players().stream().filter(p -> RoadPortal.ready(p,this) && mayUse(p)).findFirst().orElse(null);
            if (viewer == null) return;
            openingRequested = false;
            entityData.set(OPENED,server.getGameTime());
            playSound(SoundEvents.IRON_TRAPDOOR_OPEN,0.75F,0.65F);
            WiccanMagic.tip(viewer,"road_open");
        }
        for (var player : List.copyOf(server.players())) {
            var local = toStairs(player.position().subtract(position()), getYRot());
            if (local.y < -4 || local.y > 1 || !inOpening(local.x, local.z)) {
                waitForStep.remove(player.getUUID());
                if (!inOpening(local.x, local.z)) walkingOut.remove(player);
                continue;
            }
            if (player.getEyeY() >= getY() || !canDescend(player) || !RoadPortal.ready(player,this)
                    || RoadThreshold.active(player,server) == null) continue;
            if (WitchesRoad.enter(player, blockPosition(), local, getYRot())) waitForStep.remove(player.getUUID());
        }
    }

    static void returned(ServerPlayer player) {
        for (var hatch:player.level().getEntitiesOfClass(RoadHatch.class,player.getBoundingBox().inflate(RADIUS)))
            hatch.walkingOut.add(player);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(OPENED, -1L);
        data.define(SUMMONED, -1L);
        data.define(CLEARANCE, "");
        data.define(REVEAL_TICK, 0);
    }
    @Override public boolean isPickable() { return !isLandingFrame() && !hasPassage(); }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        if (owner != null) out.store("caster", UUIDUtil.CODEC, owner);
        out.putLong("opened", entityData.get(OPENED));
        out.putBoolean("opening_requested",openingRequested);
        out.putLong("summoned",entityData.get(SUMMONED));
        out.putInt("reveal_tick",revealTick());
        out.store("clearance",RoadClearance.CODEC,obstacles);
        out.putInt("displaced",displaced);
    }

    @Override protected void readAdditionalSaveData(ValueInput in) {
        owner = in.read("caster", UUIDUtil.CODEC).orElse(null);
        entityData.set(OPENED, in.getLongOr("opened", -1L));
        openingRequested = !hasPassage() && in.getBooleanOr("opening_requested",false);
        obstacles = in.read("clearance",RoadClearance.CODEC).orElse(List.of());
        displaced = Math.clamp(in.getIntOr("displaced",0),0,obstacles.size());
        entityData.set(SUMMONED,in.getLongOr("summoned",-1));
        entityData.set(REVEAL_TICK,in.getIntOr("reveal_tick",0));
        entityData.set(CLEARANCE,RoadClearance.pack(obstacles));
    }
}
