package com.yashjit.scarlet.config;

/** Top-left texels of the two 2-by-1 eye regions on the front of an 8-by-8 head. */
public record EyeAlignment(int leftX, int leftY, int rightX, int rightY, boolean mirror) {
    public static final EyeAlignment DEFAULT = new EyeAlignment(1, 4, 5, 4, true);

    public EyeAlignment {
        leftX = Math.clamp(leftX, 0, 6);
        leftY = Math.clamp(leftY, 0, 7);
        rightX = mirror ? 6 - leftX : Math.clamp(rightX, 0, 6);
        rightY = mirror ? leftY : Math.clamp(rightY, 0, 7);
    }

    public int x(boolean left) { return left ? leftX : rightX; }
    public int y(boolean left) { return left ? leftY : rightY; }

    public EyeAlignment move(boolean left, int x, int y) {
        if (left) return new EyeAlignment(x, y, rightX, rightY, mirror);
        return new EyeAlignment(mirror ? 6 - x : leftX, mirror ? y : leftY, x, y, mirror);
    }

    public EyeAlignment withMirror(boolean enabled, boolean anchorLeft) {
        return new EyeAlignment(enabled && !anchorLeft ? 6 - rightX : leftX,
                enabled && !anchorLeft ? rightY : leftY, rightX, rightY, enabled);
    }
}
