package com.yashjit.scarlet.mixin.client;

import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelExtractor.class)
public interface RoadExtractorAccess {
    @Mutable @Accessor("levelRenderState") void scarlet$state(LevelRenderState state);
    @Accessor("shouldResetSkyRenderer") void scarlet$resetSky(boolean value);
}
