package com.yashjit.scarlet.client.entity;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.RoadHatch;
import java.util.Optional;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;

final class PortalComposite {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
            .withVertexShader(Scarlet.id("post/road_portal"))
            .withFragmentShader(Scarlet.id("post/road_portal"))
            .withBindGroupLayout(BindGroupLayout.builder()
                    .withUniform("RemoteColor",UniformType.COMBINED_IMAGE_SAMPLER)
                    .withUniform("Portal",UniformType.UNIFORM_BUFFER).build())
            .withCull(false).withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL,false))
            .withColorTargetState(ColorTargetState.DEFAULT).withLocation(Scarlet.id("pipeline/road_portal")).build();
    private static MappableRingBuffer uniforms;

    static void draw(RenderTarget main, RenderTarget remote, Matrix4f projection, CameraRenderState camera) {
        var center = RoadPortalView.center(RoadPortalView.localTop()).subtract(camera.pos);
        if (RoadPortalView.inside() ? center.y < 0 : center.y > 0) return;
        if (uniforms == null) uniforms = new MappableRingBuffer(() -> "Road aperture",GpuBuffer.USAGE_UNIFORM|GpuBuffer.USAGE_MAP_WRITE,64);
        var transform = new Matrix4f(projection).mul(camera.viewRotationMatrix)
                .translate((float)center.x,(float)center.y,(float)center.z);
        if (!RoadPortalView.inside()) transform.rotateY((float)Math.toRadians(-RoadPortalView.angle()));
        transform.scale((float)RoadHatch.RADIUS);
        try (var mapped = uniforms.currentBuffer().map(false,true)) {
            Std140Builder.intoBuffer(mapped.data()).putMat4f(transform);
        }
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        try (var pass = encoder.createRenderPass(() -> "Witches Road opening",main.getColorTextureView(), Optional.empty(),
                main.getDepthTextureView(),java.util.OptionalDouble.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("Portal",uniforms.currentBuffer());
            pass.setUniform("RemoteColor",remote.getColorTextureView(),sampler);
            pass.draw(15,1,0,0);
        }
        uniforms.rotate();
    }

    static void close() {
        if (uniforms != null) uniforms.close();
        uniforms = null;
    }
}
