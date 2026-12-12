package com.yashjit.scarlet.client.fx;

import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.client.render.PixelSprite;
import com.yashjit.scarlet.client.render.Pixels;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Open brush arcs for chaos, pinions and four-point stars for celestial magic. */
public final class HexSigil {
    private HexSigil() {}

    /** A palm-sized seal has room for a few bold strokes. Leave the palm and the release axis open. */
    public static void palm(PixelSprite s, Vector3f c, Vector3f u, Vector3f v, float r, float time,
                            float alpha, int detail, Pixels.Ramp ramp) {
        boolean celestial = ramp == Pixels.Ramp.WICCAN;
        int sectors = celestial ? 4 : 2;
        int dark = Glow.withAlpha(ramp.color(Pixels.CRIMSON), alpha * 0.80F);
        for (int layer = 0; layer < 2; layer++) {
            float turn = time * (layer == 0 ? 0.034F : -0.049F) + layer * 0.93F;
            float radius = r * (layer == 0 ? 1 : 0.69F);
            for (int i = 0; i < sectors; i++) {
                float start = turn + Mth.TWO_PI * i / sectors;
                int steps = celestial ? 12 : 23;
                Vector3f last = null, lastRim = null;
                for (int k = 0; k <= steps; k++) {
                    float t = k / (float)steps;
                    float a = start + t * Mth.TWO_PI / sectors * (celestial ? 0.83F : 0.90F);
                    float sweep = celestial ? 1 : 0.89F + 0.14F * Mth.sin(2.3F * t + layer * 0.6F);
                    Vector3f at = point(c, u, v, a, radius * sweep);
                    Vector3f rim = point(c, u, v, a, radius * sweep + r * 0.066F);
                    if (last != null) {
                        s.line(lastRim, rim, dark, 0, 1);
                        int step = t < 0.13F ? Pixels.HOT : t < 0.40F ? Pixels.PINK : t < 0.76F ? Pixels.BRIGHT : Pixels.SCARLET;
                        s.line(last, at, Glow.withAlpha(ramp.color(step), alpha), 2, !celestial && t < 0.38F ? 2 : 1);
                    }
                    last = at;
                    lastRim = rim;
                }
                if (layer == 0 && detail > 0) {
                    Vector3f axis = new Vector3f(u).mul(Mth.cos(start)).fma(Mth.sin(start), v);
                    Vector3f tangent = new Vector3f(v).mul(Mth.cos(start)).fma(-Mth.sin(start), u);
                    Vector3f root = new Vector3f(c).fma(radius * 0.99F, axis);
                    if (celestial) {
                        rune(s, root, tangent, axis, r * (detail == 2 ? 0.21F : 0.14F), 0, ramp, alpha);
                    } else {
                        s.line(root, new Vector3f(root).fma(0.18F * r, tangent).fma(-0.14F * r, axis),
                                Glow.withAlpha(ramp.color(Pixels.PINK), alpha), 3, 1);
                    }
                    if (detail == 2) {
                        Vector3f tip = new Vector3f(c).fma(radius * 1.30F, axis);
                        s.plot(tip.x, tip.y, tip.z, Glow.withAlpha(ramp.color(Pixels.PINK), alpha * 0.83F), 3);
                    }
                }
            }
        }
    }

    public static void draw(PixelSprite sprite, Vector3f center, Vector3f across, Vector3f up, float radius,
                            float time, float strength, int detail, Pixels.Ramp ramp) {
        boolean stars = ramp == Pixels.Ramp.WICCAN;
        int sectors = stars ? 4 : 3;
        for (int band = 0; band < (detail >= 2 ? 3 : 2); band++) {
            float turn = time * (band == 1 ? -0.044F : 0.031F) + band * 1.35F;
            float scale = radius * (0.65F + band * 0.20F);
            for (int k = 0; k < sectors; k++) {
                float start = turn + Mth.TWO_PI * k / sectors;
                Vector3f last = null;
                for (int j = 0; j <= 14; j++) {
                    float t = j / 14F;
                    float a = start + t * Mth.TWO_PI / sectors * (band == 1 ? 0.95F : 0.79F);
                    float r = stars ? scale : scale * (0.94F + 0.10F * Mth.sin(t * Mth.PI + k + band));
                    Vector3f at = point(center, across, up, a, r);
                    if (last != null) {
                        int heat = j < 3 && band == 1 ? Pixels.HOT : j < 6 ? Pixels.PINK : j < 10 ? Pixels.BRIGHT : Pixels.SCARLET;
                        sprite.line(last, at, Glow.withAlpha(ramp.color(heat), strength), 2, j > 3 && j < 9 && band == 1 ? 2 : 1);
                    }
                    last = at;
                }
                if (detail > 0 && band == 1) {
                    Vector3f glyph = point(center, across, up, start, radius * 1.12F);
                    rune(sprite, glyph, across, up, radius * (stars ? 0.17F : 0.13F), k, ramp, strength);
                }
            }
        }
    }

    public static void rune(PixelSprite sprite, Vector3f c, Vector3f u, Vector3f v, float size, int index,
                            Pixels.Ramp ramp, float alpha) {
        Vector3f top = new Vector3f(c).fma(size, v), foot = new Vector3f(c).fma(-size, v);
        Vector3f left = new Vector3f(c).fma(-size * 0.68F, u), right = new Vector3f(c).fma(size * 0.68F, u);
        int edge = Glow.withAlpha(ramp.color(Pixels.BRIGHT), alpha);
        int hot = Glow.withAlpha(ramp.color(Pixels.PINK), alpha);
        sprite.line(left, top, edge, 2, 1);
        sprite.line(top, right, hot, 3, 1);
        if ((index & 1) == 0) {
            sprite.line(right, foot, edge, 2, 1);
            sprite.line(foot, left, edge, 2, 1);
        } else {
            sprite.line(top, foot, edge, 2, 1);
            sprite.line(left, c, hot, 3, 1);
        }
    }

    private static Vector3f point(Vector3f c, Vector3f u, Vector3f v, float angle, float r) {
        return new Vector3f(c).fma(r * Mth.cos(angle), u).fma(r * Mth.sin(angle), v);
    }
}
