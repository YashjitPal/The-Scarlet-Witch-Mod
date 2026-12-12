package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.registry.ScarletBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Slanted light between the trees, anchored to the generated pools of light on the leaf trail. */
public final class RoadMoonlight {
    private static List<BlockPos> clearings = List.of();
    private static ClientLevel lastLevel;
    private static BlockPos lastSample = BlockPos.ZERO;
    private static long sampledAt;

    private RoadMoonlight() {}

    public static void tick(Minecraft minecraft) {
        var level = minecraft.level;
        if (level == null || minecraft.player == null) {
            lastLevel = null;
            clearings = List.of();
            return;
        }
        var player = minecraft.player.blockPosition();
        if (level == lastLevel && level.getGameTime() - sampledAt < 10 && player.distSqr(lastSample) < 36) return;
        lastLevel = level;
        sampledAt = level.getGameTime();
        lastSample = player;
        int floorY = level.getMinY() + 16;
        clearings = List.of();
        if (player.getY() < floorY-10 || player.getY() > floorY+32) return;
        var sample = new BlockPos.MutableBlockPos(player.getX(), floorY, player.getZ());
        if(level.dimension()!=com.yashjit.scarlet.magic.WiccanMagic.ROAD) return;
        var found = new ArrayList<BlockPos>();
        // Every other pool lies on a chunk boundary. The upper lamp identifies a canopy opening.
        for (int z=player.getZ()-40;z<=player.getZ()+40;z++) {
            for(int x=player.getX()-40;x<=player.getX()+40;x++) {
                if (level.getBlockState(sample.set(x, floorY + 4, z)).is(Blocks.LIGHT)
                        && level.getBlockState(sample.set(x + 2, floorY + 7, z + 1)).is(Blocks.LIGHT))
                    found.add(new BlockPos(x, floorY + 1, z));
            }
        }
        clearings = List.copyOf(found);
    }

    public static void submit(SubmitNodeCollector collector, PoseStack stack) {
        var visible = clearings;
        if (visible.isEmpty()) return;
        Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        GlowPass.submit(collector, stack, (pose, buffer) -> {
            var axes = Glow.billboard(pose);
            for (var clearing : visible) {
                var foot = Vec3.atBottomCenterOf(clearing).subtract(camera);
                float x = (float)foot.x, y = (float)foot.y, z = (float)foot.z;
                float fade = (float)Math.clamp((38 - foot.length()) / 16, 0, 1);
                for (int ray = 0; ray < 3; ray++) {
                    float offset = ray == 1 ? -0.85F : ray == 2 ? 0.54F : 0;
                    float width = ray == 0 ? 2.8F : 0.6F;
                    float alpha = fade * (ray == 0 ? 0.18F : 0.12F);
                    float base = x + offset;
                    var spine = new Vector3f[]{new Vector3f(base,y,z), new Vector3f(base+0.6F,y+2.5F,z+0.3F),
                            new Vector3f(base+2.2F,y+9,z+1.1F), new Vector3f(base+3.6F,y+15,z+1.8F)};
                    int blue = 0x9ab8fa;
                    Glow.ribbon(buffer,pose,axes,spine,new float[]{width*1.4F,width,width*0.8F,width*0.6F},
                            new int[]{Glow.withAlpha(blue,alpha*0.15F),Glow.withAlpha(blue,alpha*0.55F),
                                    Glow.withAlpha(blue,alpha),Glow.withAlpha(blue,alpha*0.6F)});
                }
            }
        });
    }
}
