package com.yashjit.scarlet.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface RoadMinecraftAccess {
    @Mutable @Accessor("levelRenderer") void scarlet$renderer(LevelRenderer renderer);
    @Mutable @Accessor("levelExtractor") void scarlet$extractor(LevelExtractor extractor);
}
