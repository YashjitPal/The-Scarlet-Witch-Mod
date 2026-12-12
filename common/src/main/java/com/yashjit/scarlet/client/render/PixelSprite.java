package com.yashjit.scarlet.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.Arrays;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Pixels on a grid that faces the camera, the way a particle's sprite does: whatever is plotted on it lands on whole
 * {@link Pixels} that tile with each other on screen, so a wisp curling through the air reads as a line of pixels
 * rather than a smear. Each pixel is pushed along its line of sight to the depth it was plotted at, so it stays on the
 * grid as seen while the world, and the caster, still hide whatever passes behind them. Where two things land on one
 * pixel, the one plotted with the higher priority shows, and of those the nearer.
 *
 * <p>Coordinates are in the space of the pose it was made for, as everything drawn with that pose is.
 */
public final class PixelSprite {

    private final PoseStack.Pose pose;
    /** The camera's right and up, a block long as seen, in the pose's space. */
    private final Vector3f right;
    private final Vector3f up;
    private final Vector3f cameraX, cameraY, cameraZ;
    private final Vector3f eye;
    private final Vector3f anchor;
    private final float size;
    private final float anchorX, anchorY;
    private final float anchorDepth;
    private final float cellDepth;
    private final float nearRatio;

    private final float[] at = new float[3];
    private final float[] from = new float[3];
    private final float[] to = new float[3];
    private final Long2IntOpenHashMap index = new Long2IntOpenHashMap();
    private int count;
    private int[] cells = new int[64];
    private int[] colors = new int[32];
    private int[] priorities = new int[32];
    private float[] depths = new float[32];

    /**
     * A grid pinned with a pixel corner at x, y, z, its pixels {@code size} blocks across where it is pinned.
     */
    public PixelSprite(PoseStack.Pose pose, float x, float y, float z, float size) {
        this(pose, x, y, z, size, 0.0F);
    }

    /**
     * A grid of standard pixels pinned at x, y, z.
     */
    public PixelSprite(PoseStack.Pose pose, float x, float y, float z) {
        this(pose, x, y, z, Pixels.SIZE);
    }

    /**
     * @param nearest nearer the eyes than this, it is pinned this far off instead, along the same line of sight
     */
    private PixelSprite(PoseStack.Pose pose, float x, float y, float z, float size, float nearest) {
        this.pose = pose;
        Glow.Billboard axes = Glow.billboard(pose);
        this.right = axes.right();
        this.up = axes.up();
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        // These covectors measure distances in camera space even on mirrored or non-uniformly scaled model parts.
        Matrix3f transpose = new Matrix3f(pose.pose()).transpose();
        this.cameraX = transpose.transform(new Vector3f(camera.leftVector()).negate());
        this.cameraY = transpose.transform(new Vector3f(camera.upVector()));
        this.cameraZ = transpose.transform(new Vector3f(camera.forwardVector()));
        this.eye = new Matrix4f(pose.pose()).invert().transformPosition(0.0F, 0.0F, 0.0F, new Vector3f());
        this.anchor = new Vector3f(x, y, z);
        this.size = size;
        Vector3f offset = new Vector3f(anchor).sub(eye);
        float sourceDepth = offset.dot(cameraZ);
        this.anchorDepth = Math.max(sourceDepth, Math.max(nearest, Camera.PROJECTION_Z_NEAR));
        if (sourceDepth < anchorDepth) {
            if (sourceDepth >= Camera.PROJECTION_Z_NEAR) offset.mul(anchorDepth / sourceDepth);
            else new Matrix3f(pose.pose()).invert().transform(offset.set(camera.forwardVector())).mul(anchorDepth);
            anchor.set(eye).add(offset);
        }
        this.anchorX = offset.dot(cameraX);
        this.anchorY = offset.dot(cameraY);
        this.cellDepth = sourceDepth / anchorDepth;
        this.nearRatio = Camera.PROJECTION_Z_NEAR / anchorDepth;
        index.defaultReturnValue(-1);
    }

    /**
     * A grid of standard pixels for magic out in the world, pinned at x, y, z as seen. Nearer the eyes than a few
     * blocks it is pinned further off along the same line of sight, so what is drawn on it stays where it is on screen
     * but its pixels stay small, rather than swelling into blocks across the view.
     */
    public static PixelSprite inWorld(PoseStack.Pose pose, float x, float y, float z) {
        return new PixelSprite(pose, x, y, z, Pixels.SIZE, 3.0F);
    }

    /**
     * The camera's right, a block long, in the pose's space.
     */
    public Vector3f right() {
        return right;
    }

    /**
     * The camera's up, a block long, in the pose's space.
     */
    public Vector3f up() {
        return up;
    }

    /**
     * Homogeneous grid coordinates. Dividing the first two values by the depth ratio yields grid pixels.
     */
    private void project(float x, float y, float z, float[] out) {
        float px = x - eye.x;
        float py = y - eye.y;
        float pz = z - eye.z;
        float lambda = (px * cameraZ.x + py * cameraZ.y + pz * cameraZ.z) / anchorDepth;
        out[0] = (px * cameraX.x + py * cameraX.y + pz * cameraX.z - anchorX * lambda) / size;
        out[1] = (px * cameraY.x + py * cameraY.y + pz * cameraY.z - anchorY * lambda) / size;
        out[2] = lambda;
    }

    private boolean locate(float x, float y, float z, float[] out) {
        project(x, y, z, out);
        if (out[2] < nearRatio) return false;
        out[0] /= out[2];
        out[1] /= out[2];
        return true;
    }

    /**
     * Plots a point onto the pixel it falls on.
     */
    public void plot(float x, float y, float z, int argb, int priority) {
        plot(x, y, z, argb, priority, 1);
    }

    /**
     * Plots a point as a square of pixels {@code thickness} across, centered where it falls.
     */
    public void plot(float x, float y, float z, int argb, int priority, int thickness) {
        if (!locate(x, y, z, at)) {
            return;
        }
        stamp(at[0], at[1], at[2], argb, priority, thickness);
    }

    private void stamp(float x, float y, float depth, int argb, int priority, int thickness) {
        int i0 = (int) Math.floor(x - thickness * 0.5F + 0.5F);
        int j0 = (int) Math.floor(y - thickness * 0.5F + 0.5F);
        for (int di = 0; di < thickness; di++) {
            for (int dj = 0; dj < thickness; dj++) {
                put(i0 + di, j0 + dj, depth, argb, priority);
            }
        }
    }

    /**
     * Plots a point as if it were {@code lift} blocks nearer the eyes along its own line of sight: on the same pixel as
     * seen, but in front of a surface it lies on or just behind, as eyes on a face are.
     */
    public void plotInFront(float x, float y, float z, float lift, int argb, int priority, int thickness) {
        float dx = eye.x - x;
        float dy = eye.y - y;
        float dz = eye.z - z;
        float distance = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float k = distance < 1.0E-4F ? 0.0F : Math.min(lift, distance * 0.5F) / distance;
        plot(x + dx * k, y + dy * k, z + dz * k, argb, priority, thickness);
    }

    /**
     * Plots a line of pixels from a to b, with no gaps in it, its color and thickness at each end.
     */
    public void line(Vector3f a, Vector3f b, int argb, int priority, int thickness) {
        project(a.x, a.y, a.z, from);
        project(b.x, b.y, b.z, to);
        if (from[2] < nearRatio && to[2] < nearRatio) return;
        if (from[2] < nearRatio) clipNear(from, to);
        else if (to[2] < nearRatio) clipNear(to, from);
        float x = from[0] / from[2], y = from[1] / from[2];
        float dx = to[0] / to[2] - x, dy = to[1] / to[2] - y;
        float span = Math.max(Math.abs(dx), Math.abs(dy));
        // A near-plane intersection can project far off screen. Spend the sample budget on visible cells.
        float start = 0, end = 1;
        if (span > 255) {
            Minecraft mc = Minecraft.getInstance();
            float halfHeight = anchorDepth * (float) Math.tan(Math.toRadians(Math.max(Camera.BASE_HUD_FOV, mc.gameRenderer.mainCamera().getFov())) * 0.5) / size;
            float halfWidth = halfHeight * mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
            for (int axis = 0; axis < 2; axis++) {
                float center = -(axis == 0 ? anchorX : anchorY) / size;
                float extent = (axis == 0 ? halfWidth : halfHeight) * 1.15F + thickness;
                float pos = axis == 0 ? x : y, delta = axis == 0 ? dx : dy;
                if (delta == 0) {
                    if (Math.abs(pos - center) > extent) return;
                } else {
                    float t0 = (center - extent - pos) / delta, t1 = (center + extent - pos) / delta;
                    start = Math.max(start, Math.min(t0, t1));
                    end = Math.min(end, Math.max(t0, t1));
                }
            }
            if (start > end) return;
        }
        int steps = Math.max(1, (int) Math.min(512, Math.ceil(span * (end - start) * 2)));
        for (int k = 0; k <= steps; k++) {
            float t = k == steps ? end : start + (end - start) * k / steps;
            float depth = 1 / ((1 - t) / from[2] + t / to[2]);
            stamp(x + dx * t, y + dy * t, depth, argb, priority, thickness);
        }
    }

    private void clipNear(float[] outside, float[] inside) {
        float t = (nearRatio - outside[2]) / (inside[2] - outside[2]);
        outside[0] += t * (inside[0] - outside[0]);
        outside[1] += t * (inside[1] - outside[1]);
        outside[2] = nearRatio;
    }

    /**
     * Sets a pixel of the sprite at its source depth, even when its projection grid was moved away from the camera.
     */
    public void cell(int i, int j, int argb, int priority) {
        if (cellDepth >= nearRatio) put(i, j, cellDepth, argb, priority);
    }

    /**
     * Which pixel of the grid a point falls on, as {i, j}, or null if it is behind the camera.
     */
    public int[] cellOf(float x, float y, float z) {
        if (!locate(x, y, z, at)) {
            return null;
        }
        return new int[] {(int) Math.floor(at[0]), (int) Math.floor(at[1])};
    }

    private void put(int i, int j, float lambda, int argb, int priority) {
        if ((argb >>> 24) == 0) {
            return;
        }
        long key = ((long) i << 32) ^ (j & 0xFFFFFFFFL);
        int slot = index.get(key);
        if (slot < 0) {
            if (count == colors.length) {
                int grown = count * 2;
                cells = Arrays.copyOf(cells, grown * 2);
                colors = Arrays.copyOf(colors, grown);
                priorities = Arrays.copyOf(priorities, grown);
                depths = Arrays.copyOf(depths, grown);
            }
            slot = count++;
            index.put(key, slot);
            cells[slot * 2] = i;
            cells[slot * 2 + 1] = j;
        } else if (priorities[slot] > priority || priorities[slot] == priority && depths[slot] <= lambda) {
            return;
        }
        colors[slot] = argb;
        priorities[slot] = priority;
        depths[slot] = lambda;
    }

    /**
     * How many pixels have been set.
     */
    public int count() {
        return count;
    }

    /**
     * Draws every pixel set.
     */
    public void draw(VertexConsumer buffer) {
        Vector3f center = new Vector3f();
        for (int k = 0; k < count; k++) {
            float lambda = depths[k];
            float i = cells[k * 2] + 0.5F;
            float j = cells[k * 2 + 1] + 0.5F;
            // the pixel's middle on the grid, then out along its line of sight to its own depth
            center.set(anchor).add(right.x * i * size + up.x * j * size, right.y * i * size + up.y * j * size, right.z * i * size + up.z * j * size)
                    .sub(eye).mul(lambda).add(eye);
            float half = size * 0.5F * lambda;
            float rx = right.x * half;
            float ry = right.y * half;
            float rz = right.z * half;
            float ux = up.x * half;
            float uy = up.y * half;
            float uz = up.z * half;
            int color = Glow.shaded(colors[k]);
            buffer.addVertex(pose, center.x - rx - ux, center.y - ry - uy, center.z - rz - uz).setColor(color);
            buffer.addVertex(pose, center.x + rx - ux, center.y + ry - uy, center.z + rz - uz).setColor(color);
            buffer.addVertex(pose, center.x + rx + ux, center.y + ry + uy, center.z + rz + uz).setColor(color);
            buffer.addVertex(pose, center.x - rx + ux, center.y - ry + uy, center.z - rz + uz).setColor(color);
        }
    }
}
