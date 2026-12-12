package com.yashjit.scarlet.world;

import com.mojang.serialization.MapCodec;
import com.yashjit.scarlet.platform.Services;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

public final class WundagoreTemple extends Structure {
    private static final MapCodec<WundagoreTemple> CODEC = simpleCodec(WundagoreTemple::new);
    private static final Supplier<StructureType<WundagoreTemple>> TYPE = Services.REGISTRY.register(
            BuiltInRegistries.STRUCTURE_TYPE, "darkhold_temple", () -> () -> CODEC);
    static final Supplier<StructurePieceType> CRAG = Services.REGISTRY.register(BuiltInRegistries.STRUCTURE_PIECE,
            "wundagore_crag", () -> (context, tag) -> new WundagoreCrag(tag));

    public static void bootstrap() {}

    private WundagoreTemple(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!context.couldValidBiomeExistOnTopOfChunkCenter()) return Optional.empty();
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        BlockPos surface = new BlockPos(x, height(context, x, z), z);
        return Optional.of(new GenerationStub(surface, pieces -> {
            Rotation entrance = Rotation.NONE;
            int lowest = Integer.MAX_VALUE;
            int[] foothills = new int[8];
            int i = 0;
            for (Rotation direction : Rotation.values()) {
                BlockPos sample = surface.offset(new BlockPos(0, 0, 88).rotate(direction));
                int approach = height(context, sample.getX(), sample.getZ());
                foothills[i++] = approach;
                BlockPos diagonal = surface.offset(new BlockPos(62, 0, 62).rotate(direction));
                foothills[i++] = height(context, diagonal.getX(), diagonal.getZ());
                if (approach < lowest) {
                    lowest = approach;
                    entrance = direction;
                }
            }
            // Establish the mountain from the surrounding range. Its old central peak
            // is only used above to validate the biome at the structure start.
            Arrays.sort(foothills);
            int base = (foothills[3] + foothills[4]) / 2;
            int floor = Math.min(base + 52, context.heightAccessor().getMaxY() - 85);
            BlockPos center = new BlockPos(x, floor, z);
            pieces.addPiece(new WundagoreCrag(center, entrance, context.heightAccessor().getMinY(), context.heightAccessor().getMaxY()));
            var manager = context.structureTemplateManager();
            var temple = StructurePoolElement.single("scarlet:wundagore/sanctum").apply(StructureTemplatePool.Projection.RIGID);
            // South is the sculpture's downhill axis. This offset is the minimum corner in the template source.
            BlockPos origin = center.offset(new BlockPos(-24, -20, -28).rotate(entrance));
            pieces.addPiece(new PoolElementStructurePiece(manager, temple, origin, 0, entrance,
                    temple.getBoundingBox(manager, origin, entrance), LiquidSettings.IGNORE_WATERLOGGING));
        }));
    }

    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }
}
