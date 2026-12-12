package com.yashjit.scarlet.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.GlowPass;
import com.yashjit.scarlet.config.ScarletClientConfig;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.joml.Vector3f;

/** The optical apertures and etched conductors on the face during the Mindspace portrait. */
final class MindspaceFace {
    private static final Vector3f RIGHT = new Vector3f(1,0,0), UP = new Vector3f(0,-1,0);
    // Coordinates in eighths of a skin texel, measured outward and downward from the head pivot.
    private static final int[][] TEMPLE = {{29,-39}, {24,-44}, {18,-44}, {12,-50}, {8,-50}};
    private static final int[][] CHEEK = {{30,-29}, {30,-25}, {23,-18}, {19,-18}, {15,-14}};
    private static final int[][] JAW = {{26,-17}, {23,-14}, {23,-10}, {19,-6}};
    private static final int[][] CHIN = {{9,-7}, {6,-4}, {4,-4}};

    private MindspaceFace() {}

    static void submit(PoseStack stack, SubmitNodeCollector collector, PlayerModel model, Outfit outfit, boolean mask, double age) {
        float eyes = (float)MindspacePassage.smooth((age - 0.25)/0.82);
        float charge = (float)MindspacePassage.smooth((age - 0.60)/1.36);
        var alignment = ScarletClientConfig.get().eyeAlignment(Minecraft.getInstance().player.getSkin().body().texturePath());
        boolean raised = mask && outfit != Outfit.SYNTHEZOID;
        int color = outfit.color;
        // A deeper chromatic midtone keeps pale gold and blue distinct even in direct sun.
        int mid = Glow.mix(net.minecraft.util.ARGB.multiply(0xFF000000 | color, 0xFF000000 | color),
                outfit == Outfit.WHITE ? 0x389BD7 : outfit == Outfit.QUEST ? 0xED7F16 : 0xE2B433, 0.62F);
        int hot = Glow.mix(color, 0xFFFFFF, 0.68F);
        stack.pushPose();
        model.root().translateAndRotate(stack);
        model.head.translateAndRotate(stack);
        stack.scale(1/16F, 1/16F, 1/16F);
        for (int side : new int[]{-1,1}) {
            float x = mask ? side * (raised ? 1.685F : 1.75F) : alignment.x(side < 0) - 3F;
            float y = mask ? (raised ? -3.44F : -3.74F) : alignment.y(side < 0) - 7.5F;
            float z = raised || !mask ? -4.53F : -4.035F;
            GlowPass.submitPixels(collector, stack, (pose,b) -> {
                eye(b, pose, x, y, z, eyes, mid, color, hot, age);
                trace(b, pose, side, CHEEK, -4.045F, charge, mid, color);
                trace(b, pose, side, TEMPLE, z, charge*0.94F, mid, color);
                trace(b, pose, side, JAW, -4.045F, Math.max(0, charge*1.4F-0.4F), mid, color);
                trace(b, pose, side, CHIN, -4.06F, Math.max(0, charge*2.2F-1.2F), mid, color);
            });
            GlowPass.submit(collector, stack, (pose,b) -> Glow.planeDisc(b, pose, x,y,z-0.024F, RIGHT, UP, 0.88F,
                    Glow.withAlpha(mid, eyes*0.32F), mid & 0xFFFFFF, 12));
        }
        stack.popPose();
    }

    private static void eye(VertexConsumer b, PoseStack.Pose pose, float x, float y, float z,
                            float eyes, int mid, int color, int hot, double age) {
        // A dark aperture within the lit iris, with separate upper and lower catchlights.
        float p = 0.12F;
        for (int row = -3; row <= 3; row++) {
            for (int col = -3; col <= 3; col++) {
                int radius = row*row + col*col;
                if (radius > 10) continue;
                int rgb = radius <= 2 ? 0x101C26 : row == 0 && col < 0 ? mid : color;
                if ((row <= -2 && col <= 0) || (row == 1 && col == 2)) rgb = hot;
                float light = radius <= 2 ? eyes*0.88F : eyes;
                dot(b,pose, x + col*p, y + row*p, z - 0.01F, p, Glow.withAlpha(rgb,light));
            }
        }
        float glint = (float)MindspacePassage.smooth((age-1.55)/0.48);
        dot(b,pose,x-p,y-p,z-0.02F,p*0.65F,Glow.withAlpha(hot,glint));
    }

    private static void trace(VertexConsumer b, PoseStack.Pose pose, int side, int[][] path, float z,
                              float progress, int mid, int color) {
        if (progress <= 0) return;
        float front = progress * (path.length-1);
        for (int i = 0; i < path.length-1 && i < front; i++) {
            int[] a = path[i], end = path[i+1];
            int steps = Math.max(Math.abs(end[0]-a[0]), Math.abs(end[1]-a[1]));
            for (int j = 0; j < steps; j++) {
                float t = j/(float)steps;
                float behind = front-i-t;
                if (behind <= 0) break;
                float x = side * (a[0]+(end[0]-a[0])*t)/8F;
                float y = (a[1]+(end[1]-a[1])*t)/8F;
                boolean contact = j == 0 && (i == 1 || i == 3);
                float flash = Math.max(0,1-behind*3);
                int rgb = Glow.mix(mid,color,contact ? 0.78F : flash);
                dot(b,pose,x,y,z,contact ? 0.175F : 0.12F,Glow.withAlpha(rgb,progress*(contact ? 0.74F : 0.40F+flash*0.36F)));
            }
        }
    }

    private static void dot(VertexConsumer b, PoseStack.Pose pose, float x, float y, float z, float size, int color) {
        com.yashjit.scarlet.client.render.Pixels.square(b,pose,RIGHT,UP,x,y,z,size*0.5F,color);
    }
}
