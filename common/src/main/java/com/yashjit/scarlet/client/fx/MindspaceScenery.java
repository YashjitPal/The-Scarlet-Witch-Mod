package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.config.ScarletClientConfig;
import java.util.Optional;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Projects the destination's own color buffer through the final stage of one entry. */
final class MindspaceScenery implements AutoCloseable {
    private final RenderPipeline pipeline;
    MindspaceScenery() { this("mindspace_assembly"); }
    MindspaceScenery(String effect) {
        pipeline = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
            .withLocation(Scarlet.id("pipeline/"+effect))
            .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
            .withFragmentShader(Scarlet.id("post/"+effect))
            .withBindGroupLayout(BindGroupLayout.builder()
                    .withUniform("InSampler", UniformType.COMBINED_IMAGE_SAMPLER)
                    .withUniform("Assembly", UniformType.UNIFORM_BUFFER).build())
            .withColorTargetState(ColorTargetState.DEFAULT).build();
    }
    private TextureTarget composite;
    private MappableRingBuffer uniforms;
    private boolean unavailable;

    void render(RenderTarget world, float progress, int color) {
        if (unavailable || progress >= 1) return;
        render(world,progress,color,1);
    }

    void render(RenderTarget world, float progress, int color, float strength) {
        if (unavailable) return;
        if (RenderSystem.getCompiledPipelineNullable(pipeline) == null) {
            unavailable = true;
            Scarlet.LOG.error("Unable to compile Mindspace shader {}",pipeline);
            return;
        }
        if (composite == null) {
            composite = new TextureTarget("Mindspace scenery", world.width, world.height, GpuFormat.RGBA8_UNORM, null);
            uniforms = new MappableRingBuffer(() -> "Mindspace assembly",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, 32);
        } else if (composite.width != world.width || composite.height != world.height) {
            composite.resize(world.width, world.height);
        }
        try (var mapped = uniforms.currentBuffer().map(false,true)) {
            var data = Std140Builder.intoBuffer(mapped.data());
            data.putVec4(world.width, world.height, progress, ScarletClientConfig.get().reduceFlashing ? 0.45F : 1F);
            data.putVec4((color >> 16 & 255)/255F, (color >> 8 & 255)/255F, (color & 255)/255F, strength);
        }
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        var nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        try (var pass = encoder.createRenderPass(() -> "Mindspace assembly", composite.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("InSampler", world.getColorTextureView(), nearest);
            pass.setUniform("Assembly", uniforms.currentBuffer());
            pass.draw(3,1,0,0);
        }
        try (var pass = encoder.createRenderPass(() -> "Mindspace to screen", world.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.TRACY_BLIT));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("InSampler", composite.getColorTextureView(), nearest);
            pass.draw(3,1,0,0);
        }
        uniforms.rotate();
    }

    @Override public void close() {
        if (composite != null) composite.destroyBuffers();
        if (uniforms != null) uniforms.close();
    }
}
