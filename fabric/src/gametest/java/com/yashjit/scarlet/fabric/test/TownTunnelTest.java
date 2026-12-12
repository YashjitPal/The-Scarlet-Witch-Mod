package com.yashjit.scarlet.fabric.test;

import com.yashjit.scarlet.hex.Era;
import com.yashjit.scarlet.hex.HexBuild;
import com.yashjit.scarlet.hex.HexData;
import com.yashjit.scarlet.hex.town.Blueprint.Frame;
import com.yashjit.scarlet.hex.town.HexTown;
import com.yashjit.scarlet.hex.town.TownPlan;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class TownTunnelTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            world.getServer().runOnServer(server -> {
                verifyTunnel(server.overworld(), HexBuild.TOWN, false);
                verifyTunnel(server.overworld(), HexBuild.ORCHARD, true);
            });
        }
    }

    private static void verifyTunnel(ServerLevel level, HexBuild mode, boolean reload) {
        var player = level.players().getFirst();
        int x = player.getBlockX();
        int z = player.getBlockZ();
        for (int cx = (x >> 4) - 4; cx <= (x >> 4) + 4; cx++) {
            for (int cz = (z >> 4) - 4; cz <= (z >> 4) + 4; cz++) level.getChunk(cx, cz);
        }
        int deck = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        Vec3 center = Vec3.atBottomCenterOf(new BlockPos(x, deck, z));
        HexTown town = HexTown.raise(mode, center, Direction.NORTH, 17, List.of(), Era.FIFTIES);
        var street = town.plan(BlockPos.containing(center)).parts().stream()
                .filter(part -> part.kind() == TownPlan.Kind.STREET).findFirst().orElseThrow();
        Frame frame = new Frame(street.origin(), street.front());
        int middle = street.width() / 2;
        int last = street.depth() - 1;
        Map<BlockPos, BlockState> hillside = new HashMap<>();
        for (int a = middle - 3; a <= middle + 3; a++) {
            for (int b = 0; b <= last; b++) {
                for (int h = 1; h <= 21; h++) {
                    boolean cabin = a >= middle && (a == middle || a == middle + 3 || b == 0 || b == last || h == 21);
                    Block block = h <= 16 ? Blocks.STONE : cabin ? Blocks.OAK_PLANKS : Blocks.AIR;
                    BlockPos pos = frame.at(a, b, deck + h);
                    hillside.put(pos, block.defaultBlockState());
                }
            }
        }
        // A protected block above the roof must not reserve the road beneath it.
        hillside.put(frame.at(middle + 1, last / 2, deck + 17), Blocks.BEDROCK.defaultBlockState());
        hillside.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));

        boolean reloaded = false;
        BlockPos firstCut = frame.at(middle, last / 2, deck + 5);
        for (int tick = 1; tick <= 350; tick++) {
            town.tick(level, center, 27, 27, Era.FIFTIES, 100, false, player.getUUID(), null, tick,
                    Long.MAX_VALUE, Long.MAX_VALUE, HexData.of(level));
            if (reload && !reloaded && level.getBlockState(firstCut).isAir()) {
                var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
                town = HexTown.CODEC.parse(ops, HexTown.CODEC.encodeStart(ops, town).getOrThrow()).getOrThrow();
                reloaded = true;
            }
        }
        if (reload && !reloaded) throw new AssertionError("Did not exercise a mid-tunnel reload");
        for (int a = 0; a < street.width(); a++) {
            for (int b = 1; b < last; b++) {
                BlockPos floor = frame.at(a, b, deck);
                if (level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()
                        || b == last / 2 && !town.isBuilt(floor.asLong())) {
                    throw new AssertionError("Missing tunnel road at " + floor);
                }
                for (int h = 1; h <= 2; h++) {
                    BlockPos pos = floor.above(h);
                    if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                        throw new AssertionError("Blocked tunnel at " + pos);
                    }
                }
            }
        }
        hillside.forEach((pos, state) -> {
            if (pos.getY() > deck + 5 && level.getBlockState(pos) != state) {
                throw new AssertionError("Changed the hill or cabin above the tunnel at " + pos);
            }
        });
        town.restoreAll(level, (key, block) -> { throw new AssertionError("Unexpected unloaded block"); },
                entity -> { throw new AssertionError("Unexpected unloaded entity"); });
        hillside.forEach((pos, state) -> {
            if (level.getBlockState(pos) != state) throw new AssertionError("Did not restore " + pos);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        });
    }
}
