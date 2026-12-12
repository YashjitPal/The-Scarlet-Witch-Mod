package com.yashjit.scarlet.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.Scarlet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The home and traveling roster survive even when every member's chunk is unloaded. */
final class CovenData extends SavedData {
    record Home(GlobalPos circle, String name) {
        static final Codec<Home> CODEC = RecordCodecBuilder.create(i -> i.group(
                GlobalPos.CODEC.fieldOf("circle").forGetter(Home::circle),
                Codec.STRING.fieldOf("name").forGetter(Home::name)).apply(i, Home::new));
    }

    private static final Codec<Map<UUID, UUID>> MEMBERS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, UUIDUtil.CODEC);
    private static final Codec<CovenData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Home.CODEC).fieldOf("homes").forGetter(d -> d.homes),
            MEMBERS.fieldOf("guests").forGetter(d -> d.guests),
            MEMBERS.fieldOf("followers").forGetter(d -> d.followers)).apply(i, CovenData::new));
    private static final SavedDataType<CovenData> TYPE = new SavedDataType<>(Scarlet.id("covens"),
            () -> new CovenData(Map.of(), Map.of(), Map.of()), CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    final Map<UUID, Home> homes;
    final Map<UUID, UUID> guests;
    private final Map<UUID, UUID> followers;

    private CovenData(Map<UUID, Home> homes, Map<UUID, UUID> guests, Map<UUID, UUID> followers) {
        this.homes = new HashMap<>(homes);
        this.guests = new HashMap<>(guests);
        this.followers = new HashMap<>(followers);
    }

    static CovenData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    UUID leader(Entity member) {
        if (member instanceof WanderingWitch witch) return witch.patron();
        if (!(member instanceof Player)) return null;
        UUID id = member.getUUID();
        return homes.containsKey(id) ? id : guests.get(id);
    }

    boolean follow(UUID witch, UUID owner) {
        if (owner.equals(followers.get(witch))) return true;
        if (followers.values().stream().filter(owner::equals).limit(2).count() >= 2) return false;
        followers.put(witch, owner);
        setDirty();
        return true;
    }

    void stopFollowing(UUID witch) {
        if (followers.remove(witch) != null) setDirty();
    }
}
