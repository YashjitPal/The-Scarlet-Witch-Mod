package com.yashjit.scarlet.client.costume;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yashjit.scarlet.client.render.ScarletRenderTypes;
import com.yashjit.scarlet.crown.CrownStyle;
import com.yashjit.scarlet.player.WandaAppearance.Outfit;
import com.yashjit.scarlet.player.WiccanOutfit;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** A lined sheet pinned at the shoulders. Vanilla supplies the cape swing and the sheet flexes below it. */
final class MagicCloak {
    private static final int COLUMNS = 10, ROWS = 12;

    private MagicCloak() {}

    static void submit(PlayerCapeModel model, AvatarRenderState state, PoseStack stack, SubmitNodeCollector collector,
                       CrownStyle style, Outfit outfit, WiccanOutfit wiccan, boolean divine, float manifested, Player player, float partial, float rain, int light, int overlay) {
        model.setupAnim(state);
        stack.pushPose();
        model.root().translateAndRotate(stack);
        model.body.translateAndRotate(stack);
        var pin = model.body.getChild("cape");
        // Use the vanilla attachment and crouching pose. Swing is distributed down the cloth.
        pin.resetPose();
        pin.translateAndRotate(stack);
        stack.scale(1 / 16f, 1 / 16f, 1 / 16f);
        float time = state.ageInTicks * 0.11F + (state.id & 31);
        float[] lift = CloakMotion.sample(player, partial, false), twist = CloakMotion.sample(player, partial, true);
        float tilt = Mth.clamp(state.capeFlap * Mth.DEG_TO_RAD, -0.08F, 0.28F);
        float[] y = new float[COLUMNS + 1], z = new float[COLUMNS + 1];
        var type = divine ? ScarletRenderTypes.demiurgeCape() : ScarletRenderTypes.cape(style, outfit, wiccan);
        collector.submitCustomGeometry(stack, type, (pose, buffer) -> {
            Corner[] previous = new Corner[COLUMNS + 1], current = new Corner[COLUMNS + 1];
            for (int row = 0; row <= ROWS; row++) {
                float t = row / (float) ROWS;
                for (int col = 0; col <= COLUMNS; col++) {
                    float u = col / (float) COLUMNS;
                    current[col] = corner(col, u, t, divine, time, lift, twist, manifested, rain, tilt, style, y, z);
                    if (row == 0 || col == 0) continue;
                    Corner a = previous[col - 1], b = previous[col], c = current[col], d = current[col - 1];
                    // Face-local normal from the cross product of the top and left edges.
                    float ex = b.x - a.x, ey = b.y - a.y, ez = b.z - a.z;
                    float fx = d.x - a.x, fy = d.y - a.y, fz = d.z - a.z;
                    float nx = ey * fz - ez * fy, ny = ez * fx - ex * fz, nz = ex * fy - ey * fx;
                    float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
                    nx /= length;
                    ny /= length;
                    nz /= length;
                    for (int face = 0; face < 2; face++) {
                        boolean lining = face == 1;
                        float sign = lining ? 1 : -1;
                        a.emit(buffer, pose, lining, nx * sign, ny * sign, nz * sign, light, overlay, -1);
                        (lining ? b : d).emit(buffer, pose, lining, nx * sign, ny * sign, nz * sign, light, overlay, -1);
                        c.emit(buffer, pose, lining, nx * sign, ny * sign, nz * sign, light, overlay, -1);
                        (lining ? d : b).emit(buffer, pose, lining, nx * sign, ny * sign, nz * sign, light, overlay, -1);
                    }
                }
                Corner[] swap = previous;
                previous = current;
                current = swap;
            }
        });
        stack.popPose();
    }

    private static Corner corner(int column, float u, float t, boolean divine, float time, float[] lift, float[] twist,
                                 float manifested, float rain, float tilt, CrownStyle style, float[] y, float[] z) {
        float side = u * 2 - 1;
        float joint = t * (CloakMotion.JOINTS - 1);
        int j = Math.min((int)joint, CloakMotion.JOINTS - 2);
        float loft = Mth.lerp(joint - j, lift[j], lift[j + 1]);
        float turn = Mth.lerp(joint - j, twist[j], twist[j + 1]);
        float flutter = Mth.sin(time - 5.5F * t + side * 1.8F);
        float pleat = Mth.cos(side * 11.2F + 0.32F * flutter - 1.8F * t);
        float width = (divine ? 4.85F : 4.55F) + (style == CrownStyle.WICCAN ? 0.95F : 1.55F) * t;
        width += t * loft * (divine ? 3.25F : 1.95F);
        float x = side * width + t * t * (turn * 5.5F + flutter * (0.33F + rain * 0.48F));
        if (t == 0) {
            y[column] = 0.35F * side * side;
            z[column] = -0.55F - 0.18F * pleat;
        } else {
            float curl = (divine ? 0.32F : 0.16F) * side * t * t * loft * Mth.sin(time * 0.58F - t * 2.4F);
            float angle = 0.085F + tilt * (1 - t) + loft * (0.34F + 1.02F * t) + curl
                    + side * turn * t * 0.57F + t * flutter * (0.056F + 0.1F * rain + 0.16F * loft);
            float length = (16.2F + manifested * 5.8F - side * side * 0.85F) / ROWS;
            angle = Math.clamp(angle, -0.025F, 1.64F);
            y[column] += length * Mth.cos(angle);
            z[column] -= length * Mth.sin(angle);
        }
        float fold = (0.08F + 0.66F * t) * pleat * (1 - 0.40F * Math.min(loft, 1));
        return new Corner(x, y[column], z[column] - fold, u, t);
    }

    private record Corner(float x, float y, float z, float u, float t) {
        void emit(VertexConsumer buffer, PoseStack.Pose pose, boolean lining, float nx, float ny, float nz,
                  int light, int overlay, int tint) {
            float atlasU = lining ? 22 - 10 * u : 1 + 10 * u;
            buffer.addVertex(pose, x, y, z + (lining ? 0.08f : 0)).setColor(tint)
                    .setUv(atlasU / 64, (1 + t * 22) / 64).setOverlay(overlay).setLight(light)
                    .setNormal(pose, nx, ny, nz);
        }
    }
}
