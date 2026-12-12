package com.yashjit.scarlet.magic;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;

/** A solid, itemless construct. Scheduled ticks survive chunk unload and world saves. */
public final class WeaveBlock extends Block {
    private static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    private static final IntegerProperty DURATION = IntegerProperty.create("duration", 0, 2);
    private static final int[] LIFETIMES = {120, 160, 300};
    static final int FORM_STEP = 3;
    public static final Supplier<Block> BLOCK = Services.REGISTRY.register(BuiltInRegistries.BLOCK, "starlight_weave",
            () -> new WeaveBlock(Properties.of().strength(0.35F).noLootTable().noOcclusion().lightLevel(s -> 11)
                    .pushReaction(PushReaction.POPPED).sound(SoundType.AMETHYST)
                    .setId(ResourceKey.create(Registries.BLOCK, Scarlet.id("starlight_weave")))));

    private WeaveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 3).setValue(DURATION, 1));
    }

    static BlockState forming(int life) {
        return BLOCK.get().defaultBlockState().setValue(STAGE, 0)
                .setValue(DURATION, life == 120 ? 0 : life == 160 ? 1 : 2);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE, DURATION);
    }
    public static void bootstrap() {}

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        if (stage == 3) {
            level.removeBlock(pos, false);
            return;
        }
        level.setBlock(pos, state.setValue(STAGE, stage + 1), Block.UPDATE_CLIENTS);
        int remaining = LIFETIMES[state.getValue(DURATION)] - 3 * FORM_STEP;
        level.scheduleTick(pos, this, stage == 2 ? remaining : FORM_STEP);
    }
}
