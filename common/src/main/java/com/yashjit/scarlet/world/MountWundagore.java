package com.yashjit.scarlet.world;

import com.yashjit.scarlet.Scarlet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

public final class MountWundagore {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, Scarlet.id("mount_wundagore"));

    private MountWundagore() {}
}
