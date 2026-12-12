package com.yashjit.scarlet.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.magic.RoadClearance;
import com.yashjit.scarlet.magic.RoadHatch;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class RoadSummon {
    static void dissolve(List<RoadClearance> cells, float age, PoseStack stack, SubmitNodeCollector collector, int light) {
        var materials = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        var atlas = materials.getParticleMaterial(Blocks.STONE.defaultBlockState()).sprite().atlasLocation();
        var lightTile = materials.getParticleMaterial(Blocks.SNOW_BLOCK.defaultBlockState()).sprite();
        collector.submitCustomGeometry(stack, RenderTypes.armorCutoutNoCull(atlas), (pose, buffer) -> {
            for (var cell : cells) {
                float phase = (age-cell.start())/RoadClearance.DISSOLVE_TICKS;
                if (phase < 0 || phase >= 1) continue;
                var sprite = materials.getParticleMaterial(cell.state()).sprite();
                var boxes = cell.state().getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs();
                for (var box : boxes) for (var face : Direction.values()) {
                    var axis = face.getAxis();
                    double plane = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(axis) : box.min(axis);
                    for (int row=0; row<4; row++) for (int col=0; col<4; col++) {
                        int hash = Mth.murmurHash3Mixer(cell.offset().hashCode()+row*67+col*337+face.ordinal()*43);
                        float dissolve = Mth.clamp((phase-row*0.055F-(hash&255)/790F)/0.5F,0,1);
                        if (dissolve >= 1) continue;
                        int color = face == Direction.UP ? -1 : 0xffcccccc;
                        var tile = sprite;
                        if (dissolve > 0.05F) {
                            // The edge turns to light; multiplying blue into dark granite alone stays muddy.
                            tile = lightTile;
                            color = net.minecraft.util.ARGB.srgbLerp(Math.min(1,dissolve*1.5F),0xff4666ff,
                                    (hash&8)==0 ? 0xffe2fcff : 0xff6bcdff);
                        }
                        for (int corner=0; corner<4; corner++) {
                            float u = (col+0.5F+((corner==1 || corner==2) ? 0.5F : -0.5F)*(1-dissolve))/4;
                            float v = (row+0.5F+(corner>=2 ? 0.5F : -0.5F)*(1-dissolve))/4;
                            double x = axis==Direction.Axis.X ? plane : Mth.lerp(u,box.minX,box.maxX);
                            double y = axis==Direction.Axis.Y ? plane : Mth.lerp(1-v,box.minY,box.maxY);
                            double z = axis==Direction.Axis.Z ? plane : Mth.lerp(axis==Direction.Axis.X ? u : v,box.minZ,box.maxZ);
                            float fly = dissolve*dissolve;
                            buffer.addVertex(pose,(float)(cell.offset().getX()+x-0.5+face.getStepX()*(0.003+0.18*fly)),
                                            (float)(cell.offset().getY()+y-0.012+0.32*fly+face.getStepY()*0.003),
                                            (float)(cell.offset().getZ()+z-0.5+face.getStepZ()*(0.003+0.18*fly)))
                                    .setColor(color).setUv(tile.getU(u),tile.getV(v)).setOverlay(OverlayTexture.NO_OVERLAY)
                                    .setLight(dissolve>0.05F ? 0xf000f0 : light).setNormal(pose,face.getStepX(),face.getStepY(),face.getStepZ());
                        }
                    }
                }
            }
        });
    }

    static void doorLight(float age, PoseStack stack, SubmitNodeCollector collector) {
        if (age < 0 || age >= 44) return;
        float trace = Mth.clamp(age/12,0,1);
        float strength = Mth.clamp((44-age)/25,0,1);
        GlowPass.submit(collector,stack,(pose,buffer) -> {
            for (int i=0; i<5; i++) {
                var a = point(i);
                var b = point(i+1);
                var star = point(i+2);
                for (int layer=0; layer<3; layer++) {
                    double width = layer==0 ? 0.21 : layer==1 ? 0.085 : 0.028;
                    int rgb = layer==0 ? 0x164cff : layer==1 ? 0x338aff : 0xb4f5ff;
                    int alpha = (int)(strength*(layer==0 ? 65 : layer==1 ? 140 : 242));
                    int color = alpha<<24 | rgb;
                    beam(buffer,pose,a.scale(0.94),a.lerp(b,trace).scale(0.94),width,color);
                    beam(buffer,pose,a.scale(0.66),a.lerp(star,trace).scale(0.66),width*0.72,color);
                }
            }
        });
    }

    private static Vec3 point(int i) {
        return new Vec3(RoadHatch.edgeX(i),0,RoadHatch.edgeZ(i));
    }

    private static void beam(VertexConsumer buffer, PoseStack.Pose pose, Vec3 a, Vec3 b, double width, int color) {
        var d = b.subtract(a).normalize();
        float x = (float)(d.z*width), z = (float)(-d.x*width);
        buffer.addVertex(pose,(float)a.x-x,0.014F,(float)a.z-z).setColor(color);
        buffer.addVertex(pose,(float)a.x+x,0.014F,(float)a.z+z).setColor(color);
        buffer.addVertex(pose,(float)b.x+x,0.014F,(float)b.z+z).setColor(color);
        buffer.addVertex(pose,(float)b.x-x,0.014F,(float)b.z-z).setColor(color);
    }
}
