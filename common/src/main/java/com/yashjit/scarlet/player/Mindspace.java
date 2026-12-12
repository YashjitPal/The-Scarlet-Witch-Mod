package com.yashjit.scarlet.player;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.entity.DreamBody;
import com.yashjit.scarlet.network.MindspaceImpactPayload;
import com.yashjit.scarlet.registry.ScarletTickets;
import net.minecraft.world.damagesource.DamageSource;
import com.yashjit.scarlet.network.MindspaceEntryPayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.MindspaceData.Origin;
import com.yashjit.scarlet.player.MindspaceData.Room;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

public final class Mindspace {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, Scarlet.id("mindspace"));
    public static final int SPACING = 1024, RADIUS = 84, BOTTOM = 54, TOP = 158;
    public enum Action { TOWER, BLANK, RETURN, CREATIVE, SURVIVAL, ADVENTURE, HOME, LOBBY, FLOOR_1, FLOOR_2, FLOOR_3 }

    record Entry(ServerPlayer player, ServerLevel source, VisionForm form, int started, MindspaceEntryPayload packet) {
        boolean valid() {
            return player.level() == source && player.isAlive() && !player.isSleeping() && VisionForm.worn(player) == form;
        }
        void cancel() {
            Services.NETWORK.sendToPlayer(player, new MindspaceEntryPayload(packet.ticket(), packet.outfit(), packet.blank(), true));
        }
    }

    private Mindspace() {}

    public static boolean privateOwner(ServerPlayer p) {
        if (p.level().dimension() != LEVEL) return false;
        var server = p.level().getServer();
        if (!server.isSingleplayer() || server.isPublished() || !server.isSingleplayerOwner(p.nameAndId())) return false;
        var bounds = MindspaceBoundary.current(p);
        return bounds != null && bounds.contains(p.getX(),p.getY(),p.getZ());
    }

    public static int cell(double coordinate) {
        return (int)Math.floor(coordinate / SPACING + 0.5) * SPACING;
    }

    public static void toggle(ServerPlayer p) {
        if (p.level().dimension() == LEVEL) { act(p, Action.RETURN); return; }
        if (VisionForm.worn(p) == null) return;
        act(p, MindspaceData.get(p).claim(p).blank() ? Action.BLANK : Action.TOWER);
    }

    public static boolean act(ServerPlayer p, Action action) {
        if (!p.isAlive() || p.isSleeping()) return false;
        boolean inside = p.level().dimension() == LEVEL;
        if (!inside && VisionForm.worn(p) == null) return false;
        var data = MindspaceData.get(p);
        if (!inside) {
            if (action != Action.TOWER && action != Action.BLANK || p.level().getServer().getLevel(LEVEL) == null) return false;
            if (data.entering.containsKey(p.getUUID())) return true;
            var form = VisionForm.worn(p);
            var packet = new MindspaceEntryPayload(++data.nextTicket, VisionAppearance.of(p,form).outfit(), action == Action.BLANK, false);
            data.entering.put(p.getUUID(), new Entry(p, p.level(), form, p.tickCount, packet));
            Services.NETWORK.sendToPlayer(p, packet);
            if (!packet.blank() && (data.claim(p).built() & 1) == 0) data.preparing.put(p.getUUID(), p);
            return true;
        }
        return apply(p, action, data);
    }

    public static void reply(ServerPlayer p, MindspaceEntryPayload.Reply reply) {
        var data = MindspaceData.get(p);
        var entry = data.entering.get(p.getUUID());
        if (entry == null || entry.player() != p || entry.packet().ticket() != reply.ticket()) return;
        if (!reply.proceed() || !entry.valid()) {
            data.entering.remove(p.getUUID());
            data.covered.remove(p.getUUID());
            data.preparing.remove(p.getUUID());
            entry.cancel();
        } else {
            data.covered.add(p.getUUID());
            if (!data.preparing.containsKey(p.getUUID())) finishEntry(data, entry);
        }
    }

    private static void finishEntry(MindspaceData data, Entry entry) {
        var id = entry.player().getUUID();
        if (!apply(entry.player(), entry.packet().blank() ? Action.BLANK : Action.TOWER, data)) entry.cancel();
        if (!data.preparing.containsKey(id)) {
            data.entering.remove(id);
            data.covered.remove(id);
        }
    }

    private static boolean apply(ServerPlayer p, Action action, MindspaceData data) {
        boolean inside = p.level().dimension() == LEVEL;
        var r = inside ? data.rooms.get(p.getUUID()) : data.claim(p);
        if (r == null || inside && r.origin().isEmpty()) return false;
        if (action != Action.TOWER) data.preparing.remove(r.owner());
        if (action == Action.RETURN) return inside && leave(p, data, r);
        if (action == Action.TOWER || action == Action.BLANK) {
            var world = p.level().getServer().getLevel(LEVEL);
            if (world == null) { p.sendSystemMessage(Component.translatable("mindspace.unavailable")); return false; }
            boolean blank = action == Action.BLANK;
            int bit = blank ? 2 : 1;
            if (!blank && (r.built() & 1) == 0) {
                data.preparing.put(r.owner(),p);
                if (inside) p.sendOverlayMessage(Component.translatable("mindspace.preparing",r.tiles()*100/144));
                return true;
            }
            var origin = inside ? r.origin() : Optional.of(new Origin(p.level().dimension(), p.position(),
                    p.getYRot(), p.getXRot(), p.gameMode.getGameModeForPlayer(),
                    Optional.of(VisionAppearance.of(p,VisionForm.worn(p))),VisionPower.human(p)));
            var chosen = r.visit(r.built(),blank,inside ? p.gameMode.getGameModeForPlayer() : r.mode(),origin);
            if ((r.built() & bit) == 0) {
                buildBlank(world, chosen);
                chosen = r.visit(r.built() | bit,blank,chosen.mode(),origin);
                data.save(r.visit(chosen.built(),r.blank(),r.mode(),r.origin()));
            }
            Vec3 landing = home(world,chosen);
            if (!inside && !ensureBody(p,data,origin.orElseThrow())) return false;
            if (!transfer(p,world,landing,180,-9,data,chosen)) {
                if (!inside) discardBody(p);
                return false;
            }
            p.setGameMode(chosen.mode());
            world.getServer().getCommands().sendCommands(p);
            return true;
        }
        var bounds = MindspaceBoundary.current(p);
        if (bounds == null || !bounds.contains(p.getX(),p.getY(),p.getZ())) return false;
        if (action == Action.HOME) return jump(p, p.level(), home(p.level(),r),180,-9);
        if (action.ordinal() >= Action.LOBBY.ordinal()) {
            if (r.blank()) return false;
            int floor = action.ordinal()-Action.LOBBY.ordinal();
            return jump(p, p.level(), new Vec3(r.x()+4.5,68+floor*10,r.z()-5.5), 0,0);
        }
        GameType mode = switch (action) {
            case CREATIVE -> GameType.CREATIVE;
            case SURVIVAL -> GameType.SURVIVAL;
            case ADVENTURE -> GameType.ADVENTURE;
            default -> throw new IllegalStateException();
        };
        p.setGameMode(mode);
        data.save(r.visit(r.built(),r.blank(),mode,r.origin()));
        return true;
    }

    private static Vec3 home(ServerLevel level, Room r) {
        int z = r.z() + (r.blank() ? 0 : 78);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,r.x(),z);
        if (y < BOTTOM || y >= TOP-2) {
            y = 64;
            level.setBlockAndUpdate(new BlockPos(r.x(),y-1,z),Blocks.SMOOTH_QUARTZ.defaultBlockState());
        }
        return new Vec3(r.x()+0.5,y,z+0.5);
    }

    public static TeleportTransition respawn(ServerPlayer p, TeleportTransition target) {
        if (target.newLevel().dimension() != LEVEL || MindspaceBoundary.allowsTeleport(p,target)) return target;
        var room = MindspaceData.get(p).rooms.get(p.getUUID());
        if (room != null && room.origin().isPresent()) return target.withPosition(home(target.newLevel(),room));
        return TeleportTransition.createDefault(p,target.postTeleportTransition());
    }

    private static void buildBlank(ServerLevel level, Room r) {
            for (int x=-5; x<=5; x++) for (int z=-5; z<=5; z++) {
                Block block = Math.abs(x)+Math.abs(z)==0 ? Blocks.SEA_LANTERN :
                        Math.abs(x)==5 || Math.abs(z)==5 ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_QUARTZ;
                level.setBlock(new BlockPos(r.x()+x,63,r.z()+z),block.defaultBlockState(),Block.UPDATE_CLIENTS);
            }
    }

    public static void prepare(net.minecraft.server.MinecraftServer server) {
        var world = server.getLevel(LEVEL);
        if (world == null) return;
        var data = server.overworld().getDataStorage().computeIfAbsent(MindspaceData.TYPE);
        data.entering.entrySet().removeIf(e -> {
            var entry = e.getValue();
            boolean connected = server.getPlayerList().getPlayer(e.getKey()) == entry.player();
            boolean timedOut = !data.preparing.containsKey(e.getKey()) && entry.player().tickCount - entry.started() > 1200;
            if (connected && entry.valid() && !timedOut) return false;
            data.preparing.remove(e.getKey());
            data.covered.remove(e.getKey());
            if (connected) entry.cancel();
            return true;
        });
        long deadline = System.nanoTime() + 4_000_000L;
        for (int i = 0; i < 4 && !data.preparing.isEmpty(); i++) {
            placeTile(server, world, data);
            if (System.nanoTime() >= deadline) break;
        }
    }

    private static void placeTile(net.minecraft.server.MinecraftServer server, ServerLevel world, MindspaceData data) {
        var request = data.preparing.pollFirstEntry();
        if (request == null) return;
        var p = request.getValue();
        var r = data.rooms.get(request.getKey());
        if (server.getPlayerList().getPlayer(request.getKey()) != p || !p.isAlive()
                || (r.origin().isPresent() ? p.level()!=world : VisionForm.worn(p)==null)) return;
        int index = r.tiles(), x = index%12, z = index/12;
        // Each template occupies one chunk. Let the normal chunk workers prepare the next
        // few while the current tile is being placed; the short-lived tickets expire on cancel.
        int startX = (r.x() >> 4) - 6, startZ = (r.slot()/512)*2*(SPACING >> 4) - 6;
        var chunks = world.getChunkSource();
        for (int i = index; i < Math.min(index + 12,144); i++) {
            chunks.addTicketWithRadius(TicketType.PLAYER_SPAWN,new ChunkPos(startX+i%12,startZ+i/12),0);
        }
        if (chunks.getChunkNow(startX+x,startZ+z) == null) {
            data.preparing.put(r.owner(),p);
            return;
        }
        var part = world.getStructureTemplateManager().get(Scarlet.id("mindspace/tower/"+x+"_"+z));
        if (part.isEmpty()) {
            var entry = data.entering.remove(r.owner());
            data.covered.remove(r.owner());
            if (entry != null) entry.cancel();
            p.sendSystemMessage(Component.translatable("mindspace.unavailable"));
            return;
        }
        var anchor = new BlockPos(r.x()-96+x*16,59,(r.slot()/512)*2*SPACING-96+z*16);
        part.get().placeInWorld(world,anchor,anchor,new StructurePlaceSettings().setKnownShape(true),
                world.getRandom(),Block.UPDATE_CLIENTS);
        int done=index+1;
        data.save(new Room(r.owner(),r.slot(),done==144 ? r.built()|1 : r.built(),r.blank(),r.mode(),r.origin(),done));
        if (done==144) {
            var entry = data.entering.get(r.owner());
            if (entry != null && data.covered.contains(r.owner())) finishEntry(data, entry);
            else if (p.level() == world) apply(p, Action.TOWER, data);
        }
        else {
            data.preparing.put(r.owner(),p);
            if (done%12==0 && p.level() == world) p.sendOverlayMessage(Component.translatable("mindspace.preparing",done*100/144));
        }
    }

    private static boolean jump(ServerPlayer p, ServerLevel level, Vec3 at, float yaw, float pitch) {
        boolean ok = p.teleportTo(level,at.x,at.y,at.z,Set.of(),yaw,pitch,true);
        if (ok) { p.setDeltaMovement(Vec3.ZERO); p.resetFallDistance(); }
        return ok;
    }

    // The teleport and its synchronous callbacks must see the destination session.
    private static boolean transfer(ServerPlayer p, ServerLevel level, Vec3 at, float yaw, float pitch,
                                    MindspaceData data, Room destination) {
        Room previous = data.rooms.get(p.getUUID());
        data.save(destination);
        boolean moved = false;
        try {
            moved = jump(p,level,at,yaw,pitch);
            return moved;
        } finally {
            if (!moved) data.save(previous);
        }
    }

    static boolean contains(Room r, Vec3 pos) {
        double dx = pos.x-r.x(), dz = pos.z-r.z();
        return dx*dx+dz*dz < (RADIUS-0.4)*(RADIUS-0.4) && pos.y >= BOTTOM && pos.y < TOP-2;
    }

    private static boolean leave(ServerPlayer p, MindspaceData data, Room room) {
        var origin = room.origin().orElseThrow();
        var level = p.level().getServer().getLevel(origin.dimension());
        if (level == null) { p.sendSystemMessage(Component.translatable("mindspace.unavailable")); return false; }
        var mode = p.gameMode.getGameModeForPlayer();
        if (!transfer(p,level,origin.position(),origin.yaw(),origin.pitch(),data,
                room.visit(room.built(),room.blank(),mode,Optional.empty()))) return false;
        p.setGameMode(origin.mode());
        data.preparing.remove(p.getUUID());
        discardBody(p);
        level.getServer().getCommands().sendCommands(p);
        return true;
    }

    public static void tick(ServerPlayer p) {
        if (!p.isAlive()) return;
        var data = MindspaceData.get(p);
        var r = data.rooms.get(p.getUUID());
        if (p.level().dimension() != LEVEL) {
            // Death or an external dimension change also ends the temporary game mode.
            if (r != null && r.origin().isPresent()) {
                discardBody(p);
                var origin = r.origin().get();
                data.save(r.visit(r.built(),r.blank(),r.mode(),Optional.empty()));
                p.setGameMode(origin.mode());
            }
            return;
        }
        if (r == null || r.origin().isEmpty()) {
            var server = p.level().getServer();
            var spawn = server.getRespawnData();
            var dest = server.getLevel(spawn.dimension());
            if (dest != null && dest.dimension() != LEVEL) jump(p,dest,Vec3.atBottomCenterOf(spawn.pos()),0,0);
            return;
        }
        if (p.tickCount%20 == 0) ensureBody(p,data,r.origin().get());
        if (!r.blank() && (r.built() & 28) != 28 && Math.abs(p.getZ()-r.z()) < 92
                && p.level().areEntitiesLoaded(net.minecraft.world.level.ChunkPos.pack((r.x()+4)>>4,(r.z()-11)>>4))) {
            if ((r.built() & 4) != 0 || TowerInterior.install(p.level(),r.x(),r.z())) {
                if ((r.built() & 8) == 0) TowerInterior.furnish(p.level(),r.x(),r.z());
                if ((r.built() & 16) == 0) TowerInterior.finishParlourAndGauges(p.level(),r.x(),r.z());
                data.save(r.visit(r.built()|28,false,r.mode(),r.origin()));
            }
        }
        if (!r.blank() && (r.built() & MindspaceHousehold.COMPLETE)!=MindspaceHousehold.COMPLETE && p.tickCount%10==0) {
            var current=data.rooms.get(p.getUUID());
            int built=MindspaceHousehold.install(p.level(),current);
            if (built!=current.built()) data.save(current.visit(built,false,current.mode(),current.origin()));
        }
        var bounds = MindspaceBoundary.current(p);
        if (bounds.contains(p.getX(),p.getY(),p.getZ())) return;
        if (p.getY()<BOTTOM || Math.hypot(p.getX()-r.x(),p.getZ()-r.z())>RADIUS+8) jump(p,p.level(),home(p.level(),r),180,-9);
        else jump(p,p.level(),p.position().add(bounds.clip(p.position(),Vec3.ZERO)),p.getYRot(),p.getXRot());
    }

    public static DreamBody bodyOf(ServerPlayer player) {
        return MindspaceData.get(player).bodies.get(player.getUUID());
    }

    public static void discardBody(ServerPlayer player) {
        DreamBody body = MindspaceData.get(player).bodies.remove(player.getUUID());
        if (body != null) body.discard();
    }

    private static boolean ensureBody(ServerPlayer p, MindspaceData data, Origin origin) {
        var physical = p.level().getServer().getLevel(origin.dimension());
        if (physical == null) return false;
        var at = BlockPos.containing(origin.position());
        physical.getChunkSource().addTicketWithRadius(ScarletTickets.DREAMWALK.get(),ChunkPos.containing(at),3);
        DreamBody body = data.bodies.get(p.getUUID());
        if (body != null && !body.isRemoved()) return true;
        physical.getChunkAt(at);
        var look = origin.appearance().orElseGet(() -> {
            var form = VisionForm.worn(p);
            return form == null ? VisionForm.MIND.defaultAppearance : VisionAppearance.of(p,form);
        });
        body = DreamBody.place(p,physical,origin.position(),origin.yaw(),origin.pitch(),look,origin.human());
        if (body.isRemoved()) return false;
        data.bodies.put(p.getUUID(),body);
        return true;
    }

    public static boolean bodyStruck(DreamBody body, ServerLevel physical, DamageSource source, float amount) {
        var player = physical.getServer().getPlayerList().getPlayer(body.owner());
        if (player == null || player.level().dimension() != LEVEL || bodyOf(player) != body || !player.isAlive()) return false;
        var room = MindspaceData.get(player).rooms.get(player.getUUID());
        if (room == null || room.origin().isEmpty()) return false;
        if (source.getEntity() instanceof ServerPlayer attacker && (!physical.isPvpAllowed() || !attacker.canHarmPlayer(player))) return false;
        var mode = room.origin().get().mode();
        boolean invulnerable = player.getAbilities().invulnerable;
        boolean hit;
        try {
            player.getAbilities().invulnerable = mode == GameType.CREATIVE || mode == GameType.SPECTATOR;
            hit = player.hurtServer(player.level(),source,amount);
        } finally {
            // A lethal hit already restored the physical world's game mode.
            if (player.level().dimension() == LEVEL) player.getAbilities().invulnerable = invulnerable;
        }
        if (hit && player.isAlive() && player.level().dimension() == LEVEL) {
            physical.broadcastDamageEvent(body,source);
            Services.NETWORK.sendToPlayer(player,new MindspaceImpactPayload(room.x(),room.z(),Math.clamp(amount/10F,.38F,1F)));
        }
        return hit;
    }

    public static void onDeath(ServerPlayer p) {
        if (p.level().dimension() != LEVEL) return;
        var data = MindspaceData.get(p);
        var room = data.rooms.get(p.getUUID());
        if (room != null && room.origin().isPresent()) leave(p,data,room);
    }
}
