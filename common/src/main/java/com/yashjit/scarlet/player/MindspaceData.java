package com.yashjit.scarlet.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.Scarlet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

final class MindspaceData extends SavedData {
    record Origin(ResourceKey<Level> dimension, Vec3 position, float yaw, float pitch, GameType mode,
                  Optional<VisionAppearance> appearance, boolean human) {
        static final Codec<Origin> CODEC = RecordCodecBuilder.create(i -> i.group(
                Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(Origin::dimension),
                Vec3.CODEC.fieldOf("position").forGetter(Origin::position),
                Codec.FLOAT.fieldOf("yaw").forGetter(Origin::yaw), Codec.FLOAT.fieldOf("pitch").forGetter(Origin::pitch),
                GameType.CODEC.fieldOf("mode").forGetter(Origin::mode),
                VisionAppearance.CODEC.optionalFieldOf("body_appearance").forGetter(Origin::appearance),
                Codec.BOOL.optionalFieldOf("body_human",false).forGetter(Origin::human)).apply(i, Origin::new));
    }

    record Room(UUID owner, int slot, int built, boolean blank, GameType mode, Optional<Origin> origin, int tiles) {
        static final Codec<Room> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Room::owner), Codec.INT.fieldOf("slot").forGetter(Room::slot),
                Codec.INT.fieldOf("built").forGetter(Room::built), Codec.BOOL.fieldOf("blank").forGetter(Room::blank),
                GameType.CODEC.fieldOf("mode").forGetter(Room::mode), Origin.CODEC.optionalFieldOf("origin").forGetter(Room::origin),
                Codec.intRange(0,144).optionalFieldOf("tower_tiles",0).forGetter(Room::tiles)
        ).apply(i, Room::new));
        int x() { return slot % 512 * Mindspace.SPACING; }
        int z() { return (slot / 512 * 2 + (blank ? 1 : 0)) * Mindspace.SPACING; }
        Room visit(int built, boolean blank, GameType mode, Optional<Origin> origin) {
            return new Room(owner,slot,built,blank,mode,origin,tiles);
        }
    }

    static final SavedDataType<MindspaceData> TYPE = new SavedDataType<>(Scarlet.id("mindspaces"),
            () -> new MindspaceData(List.of()), Room.CODEC.listOf().xmap(MindspaceData::new, d -> List.copyOf(d.rooms.values())),
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    final Map<UUID, Room> rooms = new HashMap<>();
    final Map<UUID, com.yashjit.scarlet.entity.DreamBody> bodies = new HashMap<>();
    final java.util.LinkedHashMap<UUID, ServerPlayer> preparing = new java.util.LinkedHashMap<>();
    final Map<UUID, Mindspace.Entry> entering = new HashMap<>();
    final java.util.Set<UUID> covered = new java.util.HashSet<>();
    int nextTicket;
    private int next;

    private MindspaceData(List<Room> saved) {
        for (Room r : saved) {
            rooms.put(r.owner, r);
            next = Math.max(next, r.slot + 1);
        }
    }
    static MindspaceData get(ServerPlayer p) {
        return p.level().getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    Room claim(ServerPlayer p) {
        var r = rooms.get(p.getUUID());
        if (r == null) {
            r = new Room(p.getUUID(), next++, 0, false, GameType.CREATIVE, Optional.empty(),0);
            save(r);
        }
        return r;
    }
    void save(Room r) {
        rooms.put(r.owner, r);
        setDirty();
    }
}
