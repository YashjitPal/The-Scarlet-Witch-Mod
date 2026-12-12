package com.yashjit.scarlet.world;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.entity.WundagoreGuardian;
import com.yashjit.scarlet.registry.ScarletEntities;
import com.mojang.serialization.Codec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

public final class WundagoreWatch extends SavedData {
    private static final ResourceKey<Structure> TEMPLE = ResourceKey.create(Registries.STRUCTURE, Scarlet.id("darkhold_temple"));
    private static final Codec<WundagoreWatch> CODEC = BlockPos.CODEC.listOf().fieldOf("posts").codec()
            .xmap(WundagoreWatch::new, watch -> List.copyOf(watch.posts));
    private static final SavedDataType<WundagoreWatch> TYPE = new SavedDataType<>(Scarlet.id("wundagore_watch"),
            () -> new WundagoreWatch(List.of()), CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    // Template-local positions flank the main aisle and the throne, clear of the descent to the crypt.
    private static final List<BlockPos> POSTS = List.of(new BlockPos(18,21,32), new BlockPos(30,21,32),
            new BlockPos(18,21,17), new BlockPos(30,21,17));
    private final Set<BlockPos> posts;

    private WundagoreWatch(List<BlockPos> posts) { this.posts = new HashSet<>(posts); }

    public static @Nullable AABB throneForPost(ServerLevel level, BlockPos post) {
        var temple = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(TEMPLE);
        if (temple.isEmpty() || !level.hasChunkAt(post)) return null;
        var start = level.structureManager().getStructureAt(post, temple.get().value());
        for (var piece : start.getPieces()) {
            if (!(piece instanceof PoolElementStructurePiece hall)) continue;
            var rotation = hall.getRotation();
            var origin = hall.getPosition();
            if (POSTS.stream().noneMatch(local -> origin.offset(local.rotate(rotation)).equals(post))) continue;
            // Feet on the top tier or its two carved side steps. Rotate the blocks before taking their outer bounds.
            var corner = origin.offset(new BlockPos(22, 24, 11).rotate(rotation));
            var opposite = origin.offset(new BlockPos(26, 25, 13).rotate(rotation));
            return AABB.encapsulatingFullBlocks(corner, opposite);
        }
        return null;
    }

    public static void visit(ServerPlayer visitor) {
        var level = visitor.level();
        if (visitor.tickCount % 40 != 0 || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        var temple = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(TEMPLE);
        if (temple.isEmpty()) return;
        var start = level.structureManager().getStructureAt(visitor.blockPosition(), temple.get().value());
        if (!start.isValid()) return;
        var watch = level.getDataStorage().computeIfAbsent(TYPE);
        for (var piece : start.getPieces()) {
            if (!(piece instanceof PoolElementStructurePiece hall)) continue;
            for (BlockPos local : POSTS) {
                var post = hall.getPosition().offset(local.rotate(hall.getRotation()));
                if (watch.posts.contains(post) || !level.isPositionEntityTicking(post)) continue;
                var guard = ScarletEntities.WUNDAGORE_GUARDIAN.get().create(level, EntitySpawnReason.STRUCTURE);
                if (guard == null) continue;
                guard.snapTo(post.getX()+0.5, post.getY(), post.getZ()+0.5, 90 * hall.getRotation().rotate(0, 4), 0);
                if (!level.noCollision(guard) || !level.getBlockState(post.below()).isSolid()) continue;
                guard.setHomeTo(post, WundagoreGuardian.GUARD_RADIUS);
                if (level.addFreshEntity(guard)) {
                    watch.posts.add(post);
                    watch.setDirty();
                }
            }
        }
    }
}
