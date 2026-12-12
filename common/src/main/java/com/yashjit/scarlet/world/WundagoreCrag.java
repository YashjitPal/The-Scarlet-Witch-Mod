package com.yashjit.scarlet.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

final class WundagoreCrag extends StructurePiece {
    private static final int RADIUS = 96;
    private final int floor;
    private final Rotation entrance;

    WundagoreCrag(BlockPos center, Rotation entrance, int minY, int maxY) {
        super(WundagoreTemple.CRAG.get(), 0, new BoundingBox(center.getX() - RADIUS, minY, center.getZ() - RADIUS,
                center.getX() + RADIUS, maxY, center.getZ() + RADIUS));
        this.floor = center.getY();
        this.entrance = entrance;
    }

    WundagoreCrag(CompoundTag tag) {
        super(WundagoreTemple.CRAG.get(), tag);
        floor = tag.getIntOr("Floor", 0);
        entrance = tag.read("Entrance", Rotation.CODEC).orElseThrow();
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("Floor", floor);
        tag.store("Entrance", Rotation.CODEC, entrance);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        // Already saved starts can have a smaller footprint.
        int extent = (boundingBox.maxX() - boundingBox.minX()) / 2;
        int cx = boundingBox.minX() + extent;
        int cz = boundingBox.minZ() + extent;
        Rotation inverse = switch (entrance) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> entrance;
        };
        var pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.minX(); x <= chunk.maxX(); x++) {
            for (int z = chunk.minZ(); z <= chunk.maxZ(); z++) {
                BlockPos local = new BlockPos(x - cx, 0, z - cz).rotate(inverse);
                sculptColumn(level, pos, x, z, local.getX(), local.getZ(), extent);
            }
        }
    }

    private void sculptColumn(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int u, int v, int extent) {
        double radius = Math.hypot(u, v);
        if (radius >= extent) return;
        double folds = 2.0 * Math.sin(u * 0.48 + v * 0.13) + 1.4 * Math.cos(v * 0.52 - u * 0.18);
        double apron = -1 - 0.88 * Math.max(0, Math.hypot(u, v * 0.9) - 17);
        double edge = Math.max(Math.abs(u) - 20, Math.max(-28 - v, v - 6));
        double vault = 29 - 1.55 * Math.max(0, edge);
        double ridges = Math.max(pinnacle(u, v, -20, -29, 36, 1.35, 1.15),
                pinnacle(u, v, 22, -32, 30, 1.15, 1.25));
        double rock = Math.max(vault, ridges) + folds;
        // The downhill face and both returns meet the masonry at its foundation.
        // The uphill spur wraps the crypt and the rear of the throne room.
        double front = Math.max(apron, 24 - 3.4 * v);
        double sides = Math.max(apron, 27 - 3.5 * Math.max(0, Math.abs(u) - 9) + 2 * Math.max(0, -v - 10));
        rock = Math.min(rock, Math.min(front, sides));
        double ridgeFold = Math.min(1, Math.max(0, (radius - 20) / 18)) * folds;
        rock = Math.max(apron + ridgeFold, rock);
        int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        double blend = Mth.clamp((extent - radius) / 28.0, 0.0, 1.0);
        blend = blend * blend * (3 - 2 * blend);
        int top = Math.clamp((int) Math.round(Mth.lerp(blend, ground, floor + rock)), level.getMinY(), level.getMaxY());
        if (blend < 1 && ground == top) return;
        pos.set(x, ground, z);
        for (int y = ground; y > top; y--) level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), 2);
        double wind = 2.8 * Math.sin(u * 0.12 + v * 0.054) + Math.cos(v * 0.2 - u * 0.11);
        boolean cliffFace = v >= 0 && v < 9 && rock > apron + 3 || wind < -1.4;
        int start = Math.max(level.getMinY(), Math.min(ground + 1, top - 2));
        if (edge <= 0) start = Math.min(start, Math.max(level.getMinY(), floor - 16));
        for (int y = start; y <= top; y++) {
            pos.setY(y);
            if (y <= ground && y < top - 2 && level.getBlockState(pos).isSolid()) continue;
            int band = Math.floorMod(y + Mth.floor(u * 0.32 - v * 0.19 + folds), 17);
            Block block = band < 3 ? Blocks.TUFF : band < 8 ? Blocks.DEEPSLATE : Blocks.STONE;
            if (!cliffFace && top - y < 2 && wind > -1.15) block = wind > -0.55 ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE;
            level.setBlock(pos, block.defaultBlockState(), 2);
        }
    }

    private static double pinnacle(int u, int v, int x, int z, int height, double width, double depth) {
        return height - Math.hypot((u - x) * width, (v - z) * depth);
    }
}
