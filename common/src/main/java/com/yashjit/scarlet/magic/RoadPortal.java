package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.network.RoadPortalPayload;
import com.yashjit.scarlet.platform.Services;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.google.common.collect.MapMaker;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

/** The chunks a player can see across a hatch, independently of vanilla's local chunk tracker. */
public final class RoadPortal {
    public static final int RADIUS = 2;
    // Vanilla reuses a player's entity ID on respawn. Readiness belongs to the actual player instance.
    private static final Map<ServerPlayer, RoadPortal> views = new MapMaker().weakKeys().makeMap();
    private final UUID id = UUID.randomUUID();
    private final UUID hatchId;
    private final ServerLevel remote;
    private final ChunkPos center;
    private final Set<ChunkPos> pending = new LinkedHashSet<>();
    private boolean ready;
    private PositionMoveRotation pendingArrival;
    private RoadThreshold threshold;
    private boolean passageSent;
    private final BlockPos portalTop;

    private RoadPortal(ServerPlayer player, RoadHatch hatch, ServerLevel remote, BlockPos top) {
        this.remote = remote;
        portalTop = top;
        hatchId = hatch.getUUID();
        boolean entering = remote.dimension() == WiccanMagic.ROAD;
        center = ChunkPos.containing(entering ? top : hatch.blockPosition());
        remote.getChunkSource().addTicketWithRadius(net.minecraft.server.level.TicketType.PORTAL,center,RADIUS);
        Services.NETWORK.sendToPlayer(player, new RoadPortalPayload(id, player.createCommonSpawnInfo(remote),
                hatch.blockPosition(), top, hatch.getYRot(), remote.getGameTime()));
        for (int r = 0; r <= RADIUS; r++) for (int z = -r; z <= r; z++) for (int x = -r; x <= r; x++)
            if (Math.max(Math.abs(x), Math.abs(z)) == r) pending.add(new ChunkPos(center.x()+x, center.z()+z));
    }

    public static void tick(ServerPlayer p) {
        boolean inside = p.level().dimension() == WiccanMagic.ROAD;
        var road = p.level().getServer().getLevel(WiccanMagic.ROAD);
        RoadHatch hatch = null;
        if (inside) {
            var origin = Services.PLAYER_DATA.dreamwalk(p).roadOrigin().orElse(null);
            var top = WitchesRoad.landing(p.level());
            if (origin != null && top != null && p.blockPosition().closerThan(top, 40)) {
                var source = p.level().getServer().getLevel(origin.dimension());
                if (source != null) {
                    source.getChunkAt(origin.pos());
                    hatch = source.getEntitiesOfClass(RoadHatch.class, new AABB(origin.pos()).inflate(1),
                            h -> h.hasPassage() && h.blockPosition().equals(origin.pos())).stream().findFirst().orElse(null);
                }
            }
        } else if (road != null) {
            hatch = p.level().getEntitiesOfClass(RoadHatch.class, p.getBoundingBox().inflate(40), RoadHatch::needsView)
                    .stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
        }
        if (hatch == null) {
            var previous = views.remove(p);
            if (previous != null) RoadThreshold.set(p,null);
            if (previous != null) Services.NETWORK.sendToPlayer(p,new RoadPortalPayload.Close(previous.id));
            return;
        }
        var remote = inside ? (ServerLevel)hatch.level() : road;
        var view = views.get(p);
        if (view == null || view.remote != remote || !view.hatchId.equals(hatch.getUUID())) {
            var top = hatch.landing((ServerLevel)hatch.level());
            if (top == null) return;
            view = new RoadPortal(p, hatch, remote, top);
            views.put(p, view);
            RoadThreshold.set(p,null);
        }
        boolean mayDescend = !inside && (view.ready || view.threshold != null) && hatch.canDescend(p);
        if (mayDescend != (view.threshold != null) || mayDescend != view.passageSent) {
            if (!mayDescend) view.threshold = null;
            else if (view.threshold == null) view.threshold = new RoadThreshold(p.level(),hatch.blockPosition(),remote,hatch.landing(p.level()),hatch.getYRot());
            RoadThreshold.set(p,view.threshold);
            Services.NETWORK.sendToPlayer(p,new RoadPortalPayload.Passage(view.id,mayDescend));
            view.passageSent = mayDescend;
        }
        if (view.threshold != null) view.threshold.track(p,hatch.getYRot());
        if (p.tickCount % 100 == 0) remote.getChunkSource().addTicketWithRadius(net.minecraft.server.level.TicketType.PORTAL,view.center,RADIUS);
        int sent = 0;
        for (var it = view.pending.iterator(); it.hasNext() && sent < 5;) {
            var pos = it.next();
            var chunk = remote.getChunkSource().getChunkNow(pos.x(),pos.z());
            if (chunk == null) continue;
            it.remove();
            Services.NETWORK.sendToPlayer(p, new RoadPortalPayload.Chunk(view.id,
                    new ClientboundLevelChunkWithLightPacket(chunk, remote.getChunkSource().getLightEngine(), null, null)));
            sent++;
        }
    }

    public static void changed(ServerLevel level, BlockPos pos) {
        var chunk = ChunkPos.containing(pos);
        for (var view : views.values()) if (view.remote == level && view.center.getChessboardDistance(chunk) <= RADIUS)
            view.pending.add(chunk);
    }

    public static void disconnect(ServerPlayer player) {
        views.remove(player);
        RoadThreshold.set(player,null);
    }

    public static void respawn(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        var view = views.remove(oldPlayer);
        RoadThreshold.set(oldPlayer,null);
        if (view != null) Services.NETWORK.sendToPlayer(newPlayer,new RoadPortalPayload.Close(view.id));
    }

    public static void acknowledge(ServerPlayer p, UUID id) {
        var view = views.get(p);
        if (view != null && view.id.equals(id)) view.ready = true;
    }

    static boolean ready(ServerPlayer p, RoadHatch hatch) {
        var view = views.get(p);
        return view != null && view.ready && hatch.getUUID().equals(view.hatchId);
    }

    static boolean climbOut(ServerPlayer p) {
        var view = views.get(p);
        if (view == null || !view.ready || view.remote == p.level()) return false;
        var top = view.portalTop;
        var offset = p.position().subtract(net.minecraft.world.phys.Vec3.atBottomCenterOf(top));
        if (p.getEyeY() < top.getY()+0.012 || offset.y > 0.6 || !RoadHatch.inOpening(offset.x,offset.z)
                || !(view.remote.getEntity(view.hatchId) instanceof RoadHatch hatch) || !hatch.hasPassage()) return false;
        float angle = hatch.getYRot()+90;
        float radians = (float)Math.toRadians(-angle);
        var feet = net.minecraft.world.phys.Vec3.atBottomCenterOf(hatch.blockPosition()).add(offset.yRot(radians));
        var arrival = new net.minecraft.world.entity.PositionMoveRotation(feet,p.getKnownMovement().yRot(radians),p.getYRot()+angle,p.getXRot());
        var road = p.level();
        var followers=com.yashjit.scarlet.entity.WanderingWitch.travelingWith(p,p.blockPosition());
        var transition = new net.minecraft.world.level.portal.TeleportTransition(view.remote,feet,arrival.deltaMovement(),
                arrival.yRot(),arrival.xRot(),net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);
        if (!transfer(p,view.remote,arrival,true,()->p.teleport(transition)!=null)) return false;
        var reverse = new RoadPortal(p,hatch,road,top);
        reverse.threshold = new RoadThreshold(p.level(),hatch.blockPosition(),road,top,hatch.getYRot());
        reverse.threshold.returning();
        RoadThreshold.set(p,reverse.threshold);
        views.put(p,reverse);
        Services.PLAYER_DATA.setDreamwalk(p, Services.PLAYER_DATA.dreamwalk(p).withRoadOrigin(java.util.Optional.empty()));
        for (var witch:followers) witch.moveBeside(p.level(),p.blockPosition(),at->true);
        return true;
    }

    static boolean transfer(ServerPlayer p, ServerLevel destination, PositionMoveRotation arrival, boolean requireView,
                            java.util.function.BooleanSupplier teleport) {
        var view = views.get(p);
        if (p.isRemoved()) return false;
        if (view == null || !view.ready || view.remote != destination || destination == p.level()
                || ChunkPos.containing(BlockPos.containing(arrival.position())).getChessboardDistance(view.center) > 1)
            return !requireView && teleport.getAsBoolean();
        view.pendingArrival = arrival;
        try {
            return teleport.getAsBoolean();
        } finally {
            view.pendingArrival = null;
        }
    }

    public static Packet<?> crossingPacket(ServerPlayer player,Packet<?> packet) {
        var view = views.get(player);
        if (view == null || view.pendingArrival == null || !(packet instanceof ClientboundRespawnPacket respawn)
                || respawn.commonPlayerSpawnInfo().dimension() != view.remote.dimension()) return packet;
        if (!Services.NETWORK.canSendToPlayer(player,RoadPortalPayload.Cross.TYPE)) return packet;
        var cross = new RoadPortalPayload.Cross(view.id,view.pendingArrival,respawn);
        view.pendingArrival = null;
        return new ClientboundCustomPayloadPacket(cross);
    }
}
