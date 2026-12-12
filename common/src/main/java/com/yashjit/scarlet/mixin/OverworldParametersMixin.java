package com.yashjit.scarlet.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yashjit.scarlet.world.MountWundagore;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiNoiseBiomeSourceParameterList.class)
abstract class OverworldParametersMixin {
    @Shadow @Final private MultiNoiseBiomeSourceParameterList.Preset preset;
    @Shadow @Final @Mutable private Climate.ParameterList<Holder<Biome>> parameters;

    // Only the world's data-pack decoder can resolve added biomes. Vanilla also builds this preset
    // directly during command validation, before any mod data packs have loaded.
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target =
            "Lcom/mojang/serialization/codecs/RecordCodecBuilder;create(Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;"))
    private static Codec<MultiNoiseBiomeSourceParameterList> scarlet$worldPeaks(Codec<MultiNoiseBiomeSourceParameterList> vanilla) {
        return RecordCodecBuilder.create(instance -> instance.group(
                MapCodec.assumeMapUnsafe(vanilla).forGetter((MultiNoiseBiomeSourceParameterList list) -> list),
                RegistryOps.retrieveGetter(Registries.BIOME)
        ).apply(instance, (list, biomes) -> {
            ((OverworldParametersMixin) (Object) list).scarlet$addWundagore(biomes);
            return list;
        }));
    }

    @Unique
    private void scarlet$addWundagore(HolderGetter<Biome> biomes) {
        if (preset != MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD) return;
        Holder<Biome> mountain = biomes.getOrThrow(MountWundagore.BIOME);
        parameters = new Climate.ParameterList<>(parameters.values().stream().map(entry -> {
            var point = entry.getFirst();
            // Replace only the cold, relatively humid part of the frozen-peaks climate range.
            if (entry.getSecond().is(Biomes.FROZEN_PEAKS) && point.temperature().max() <= Climate.quantizeCoord(-0.15F)
                    && point.humidity().min() >= Climate.quantizeCoord(-0.1F)) return Pair.of(point, mountain);
            return entry;
        }).toList());
    }
}
