package com.yashjit.scarlet.client.fx;

import com.yashjit.scarlet.client.render.Glow;
import com.yashjit.scarlet.player.VisionAppearance.Outfit;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;

/** A pixel-scale surface used both over the live forehead and in the dimension loader. */
final class MindspaceCircuit implements AutoCloseable {
    private final Outfit outfit;
    private final boolean blank;
    private final int[] copper = new int[256], ceramic = new int[256];
    private DynamicTexture image;
    private int width, height;

    MindspaceCircuit(Outfit outfit, boolean blank) {
        this.outfit = outfit;
        this.blank = blank;
        for (int i = 0; i < 256; i++) {
            copper[i] = palette(i, 0x0B191F, outfit.color, 0xFFFCEA);
            ceramic[i] = palette(i, 0x050C19, 0x56869B, 0xD9F7FF);
        }
    }

    private static int palette(int i, int dark, int mid, int light) {
        return 0xFF000000 | (i < 188 ? Glow.mix(dark, mid, i / 188F) : Glow.mix(mid, light, (i - 188) / 67F));
    }

    void draw(GuiGraphicsExtractor g, double age, double cx, double cy, double distance, double reveal, double covered) {
        if (reveal >= 0.49) return;
        int w = Math.clamp((int)Math.round(208.0 * g.guiWidth() / g.guiHeight()), 128, 512);
        int h = Math.clamp((int)Math.round((double)w * g.guiHeight() / g.guiWidth()), 90, 360);
        if (image == null || w != width || h != height) {
            close();
            width = w;
            height = h;
            image = new DynamicTexture("Vision neural circuitry", w, h, true);
        }
        double iris = MindspacePassage.smooth((age - 2.65) / (covered - 2.65));
        double radius = h * 0.027 / distance + iris * iris * (w + h) * 2.2;
        double opening = MindspacePassage.smooth((age - 2.47) / 0.65);
        double glow = MindspacePassage.smooth((age - 0.42) / 1.0);
        double charge = MindspacePassage.smooth((age - 1.16) / 1.0) * (1 - opening);
        double flareWidth = h * 0.102 / distance;
        double flight = Math.max(0, age - 2.25);
        int travel = (int)(flight * 50);
        double driftX = Math.sin(flight * 0.68) * 0.038;
        double driftY = Math.sin(flight * 0.49) * 0.022;
        var pixels = image.getPixels();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double dx = x + 0.5 - cx * w, dy = y + 0.5 - cy * h;
                double edge = 0;
                if (age < covered) {
                    edge = switch (outfit) {
                        case QUEST -> Math.max(-dy*1.38, dy*0.76 + Math.abs(dx)*1.28);
                        case WHITE -> Math.max(Math.abs(dy)*1.12, Math.abs(dx)*0.86 + Math.abs(dy)*0.53);
                        default -> Math.abs(dx)*1.18 + Math.abs(dy)*0.92;
                    };
                }
                int pixel = 0;
                if (edge < radius && glow > 0 && Double.isFinite(dx)) {
                    double facet = edge / radius;
                    if (opening < 1 && facet >= opening || facet > 0.985) {
                        int tone = facet > 0.89 ? 125 : facet < 0.32 ? 254 : dx - dy*0.35 < 0 ? 229 : 179;
                        if (charge > 0 && facet > 0.45 && facet < 0.89) {
                            // Individual contacts in the bevel catch light as the socket powers up.
                            int band = (int)Math.floor((dx/radius*0.74 + dy/radius)*3);
                            tone += (int)(charge * ((band & 1) == 0 ? 23 : -50));
                        }
                        pixel = (copper[tone] & 0xFFFFFF) | ((int)(glow*245)<<24);
                    } else {
                        double u = dx/h*2 - driftX, v = dy/h*2 - driftY;
                        double ax = Math.abs(u)*0.82, ay = Math.abs(v);
                        double rim = Math.max(ax, ay);
                        pixel = tunnel(u, v, ax, ay, rim, travel);
                        if (reveal > 0) {
                            // Dark board material drops out first. Luminous traces persist as flying fragments.
                            int cell = (x/8*73 ^ y/6*151) & 63;
                            int brightness = Math.max((pixel >> 8) & 255, pixel & 255);
                            double hold = cell/63.0*0.12 + brightness/255.0*0.16;
                            int alpha = (int)(255*(1-MindspacePassage.smooth((reveal-hold)/0.21)));
                            pixel = (pixel & 0xFFFFFF) | (alpha << 24);
                        }
                    }
                } else if (charge > 0 && Math.abs(dx) < flareWidth) {
                    double spread = 1 - Math.abs(dx) / flareWidth;
                    double band = Math.max(0, 1 - Math.abs(dy) / (0.7 + radius*0.19));
                    double halo = Math.max(0, 1 - Math.hypot(dx,dy) / (radius*1.9));
                    double alpha = charge * (0.58*spread*spread*band + 0.31*halo*halo);
                    pixel = (copper[195] & 0xFFFFFF) | ((int)(alpha*255)<<24);
                }
                pixels.setPixel(x,y,pixel);
            }
        }
        if (age >= covered) packets(pixels, flight, driftX, driftY, 1-reveal);
        image.upload();
        g.blit(image.getTextureView(), image.getSampler(), 0, 0, g.guiWidth(), g.guiHeight(), 0, 1, 0, 1);
    }

    private int tunnel(double u, double v, double ax, double ay, double rim, int travel) {
        // Intersect the view ray with the four walls. Distance advances continuously through each circuit panel.
        double depth = 1.0 / Math.max(0.074, rim);
        if (rim <= 0.074) return destination(u/0.09, v/0.074, travel);
        boolean side = ax > ay;
        int face = side ? (u < 0 ? 0 : 2) : (v < 0 ? 1 : 3);
        double across = (side ? v : u*0.82) * depth;
        int lane = (int)((across + 1)*64);
        int z = (int)(depth*51) + travel;
        int panel = (z >> 7) + face;
        int uTex = (panel & 1) == 0 ? lane & 127 : 127 - (lane & 127);
        int vTex = z & 127;
        // Group the traces in parallel buses. Their two mirrored 45-degree turns feed the sockets.
        int bend = Math.clamp(Math.min(vTex - 27, 95 - vTex), 0, 14);
        int route = (uTex + bend) & 31, channel = route & 7;
        int lum = 15 + face*3 + ((uTex>>4 ^ vTex>>4)&1)*5;
        boolean signal = false;
        if (channel <= 2 && route < 24) {
            int packet = (z - travel*3 + ((uTex + bend) >> 3)*19 + face*29) & 127;
            signal = channel <= 1;
            lum = signal ? (route < 8 ? 97 : 60) : 11;
            if (signal && packet < 23) lum = 132 + (23-packet)*5;
        }
        // Inset processor packages have a ceramic lid, plated contacts, and a polarity mark.
        if (uTex >= 43 && uTex <= 84 && vTex >= 43 && vTex <= 83) {
            int fromEdge = Math.min(Math.min(uTex-43,84-uTex), Math.min(vTex-43,83-vTex));
            signal = false;
            if (fromEdge < 5) {
                boolean pin = (uTex < 48 || uTex > 79 ? vTex : uTex) % 5 < 2;
                lum = pin ? 130 : 15;
                signal = pin;
            } else {
                lum = fromEdge == 5 ? 114 : fromEdge == 6 ? 37 : 20;
                if (uTex > 53 && uTex < 72 && vTex >= 57 && vTex <= 70) {
                    int glyph = (uTex-54)/3;
                    if ((vTex == 58 || vTex == 63 || vTex == 69) && glyph % 3 != 1) lum = 94;
                }
                if (uTex > 72 && uTex < 77 && vTex > 50 && vTex < 55) { signal = true; lum = 192; }
            }
        }
        if (vTex < 3 || vTex > 123) { signal = false; lum = vTex == 2 ? 84 : 7; }
        // Spaced transverse gates mark forward motion, with a dark bevel below the lit lip.
        if ((panel & 3) == 1 && vTex < 11) {
            signal = true;
            lum = vTex < 2 ? 230 : vTex < 4 ? 133 : vTex < 7 ? 58 : 11;
            if ((lane & 31) < 3) lum /= 3;
        }
        if (Math.abs(across) > 0.96) {
            signal = true;
            lum = Math.abs(across) > 0.98 ? 173 : 43;
        }
        double fog = Math.clamp((depth - 1.65) / 9, 0, 0.98);
        lum = (int)(lum * (1-fog) + 43*fog);
        return (signal ? copper : ceramic)[lum];
    }

    /** Free packets on three layers between the walls. The transparent reveal exposes the real scene beneath them. */
    private void packets(NativeImage pixels, double flight, double driftX, double driftY, double remaining) {
        for (int i = 0; i < 46; i++) {
            double phase = i * 0.618034 + flight*(0.12 + i%3*0.047);
            double depth = 1.15 - (phase - Math.floor(phase));
            double lateral = ((i*47 % 101)/100.0 - 0.5) * 1.54;
            double vertical = ((i*71 % 89)/88.0 - 0.5) * 0.93;
            int x = (int)(width*0.5 + (lateral/depth + driftX)*height*0.5);
            int y = (int)((1 + vertical/depth + driftY)*height*0.5);
            int length = Math.clamp((int)(1.8/depth), 1, 9);
            int tone = (int)(90 + (1.16-depth)*136*remaining);
            for (int t = 0; t < length; t++) {
                int px = x - (int)(t*lateral), py = y - (int)(t*vertical);
                if (px < 0 || py < 0 || px+1 >= width || py >= height) continue;
                if (pixels.getPixel(px,py) >>> 24 != 255) continue;
                pixels.setPixel(px,py,(i % 3 == 0 ? ceramic : copper)[tone - t*8]);
                if (depth < 0.4 && t < length/2 && pixels.getPixel(px+1,py) >>> 24 == 255)
                    pixels.setPixel(px+1,py,ceramic[73]);
            }
        }
    }

    private int destination(double x, double y, int travel) {
        int px = (int)Math.floor(x*16), py = (int)Math.floor(y*16);
        int tone = 46 - Math.min(28, (Math.abs(px) + Math.abs(py))/2);
        if (blank) {
            if (Math.abs(py-4)*2+Math.abs(px) <= 12) {
                return copper[Math.abs(py-4)*2+Math.abs(px) >= 10 ? 191 : 85];
            }
        } else {
            // Stepped wings and the off-center spire echo the imported mansion's front elevation.
            int roof = px < -7 ? 1 : px < -4 ? -3 : px < 2 ? -7 : px < 6 ? -11 + Math.abs(px-4) : -4;
            if (Math.abs(px) <= 10 && py >= roof && py <= 8) {
                if (py == roof || py == 8 || (py+12)%5 == 0) return copper[185];
                return ceramic[(px+12)%4 == 0 ? 135 : 59];
            }
        }
        if (py > 8 && ((py + travel/9) & 3) == 0) tone += 20;
        return ceramic[tone];
    }

    @Override public void close() {
        if (image != null) {
            image.close();
            image = null;
        }
    }
}
