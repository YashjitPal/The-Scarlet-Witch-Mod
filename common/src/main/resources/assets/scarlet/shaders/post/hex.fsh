#version 330
#extension GL_ARB_separate_shader_objects : require

// The Hex, drawn over the finished world.
// From outside only its wall shows, with everything inside looking as it really is; inside one, the whole view is in
// its era. A home a fallen Hex has left standing slips through the eras wherever it is seen from.

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;
uniform sampler2D HandDepthSampler;

layout(std140) uniform HexView {
    // clip space to camera-relative world space
    mat4 InvProjView;
    // xyz: center relative to the camera, w: radius, out to the middle of each wall
    vec4 Shapes[4];
    // x: era, y: how brightly the front burns, z: warning flicker, w: the static of an era change
    vec4 Styles[4];
    // x: 1 + index of the Hex around the camera (0 for none), y: how far into it the view has turned, z: its era, w: count
    vec4 Camera;
    // x: seconds, yz: screen size, w: old-TV framing
    vec4 Params;
    // xyz: where a wall was struck or passed through, relative to the camera; w: ticks since, negative for none
    vec4 Ripples[8];
    // how hard each was struck, four to a vec4
    vec4 RippleStrength[2];
    // per Hex, xyz: where its caster took hold of its wall to part it, relative to the camera; w: how far each edge of
    // the opening stands from there, in blocks, below 0 for none
    vec4 Tears[4];
    // the Hex around the camera changing era, x: the era before, y: how far out from its middle the new one has spread,
    // z: the band behind that it comes in over, w: 1 while it spreads
    vec4 EraChange;
    // the view coming through a wall, x: seconds since, below 0 for none; y: 1 going in, 0 coming out; z: how strongly
    // it shows, less with flashing turned down; w: 1 for the picture to tear and roll, 0 with camera shake turned down
    vec4 Crossing;
    // homes fallen Hexes have left standing: xyz the lowest corner of the box around each, relative to the camera, w how
    // wildly it glitches (0 for none)
    vec4 RemnantLow[2];
    // xyz the highest corner, w a seed of its own
    vec4 RemnantHigh[2];
    // where each is in stepping back through the eras, x: the era it is leaving, y: the era sweeping round it, z: how far
    // round it the sweep has come, w: where round it the sweep set off from, in radians
    vec4 RemnantStyle[2];
    // xyz: where the camera is in the world's grid of blocks, as its position modulo 256; w: how far out the world is
    // drawn, in blocks
    vec4 Grid;
    // the Hex around the camera winding back, x: how strongly (0 for not), y: how fast, 1 to 4 times, z: seconds since
    // it began; w: how far the stopped show has set in around the camera, out past where the Hex's caster can see
    vec4 Rewind;
    vec4 MagicStorm;
};

// Seconds the view takes to come through a wall.
const float CROSS_SECONDS = 1.6;

const int MAX_RIPPLES = 8;

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

const vec3 LUMA = vec3(0.299, 0.587, 0.114);
// Texels to a block of the wall: as blocky as Minecraft's own textures, like the glitches of everything the Hex makes.
const float WALL_TEXELS = 8.0;
// Blocks of wall each run of tearing bars is laid out along.
const float BAR_RUN = 8.0;
// Blocks between the scanlines rolling down the wall.
const float SCAN_GAP = 12.0;
// The Hex's shape, as HexShape has it: six walls standing straight up without end. Opposite walls face the same way,
// so three directions cover all six.
const int WALLS = 6;
const vec2 FACES[3] = vec2[3](vec2(0.0, 1.0), vec2(0.8660254, 0.5), vec2(0.8660254, -0.5));

// Where the eye is, relative to the camera. View bobbing moves it a little off the camera with every step, so it is
// found from the same matrix the world was drawn with: the one point every ray of the screen starts from.
vec3 eyePosition() {
    vec4 eye = InvProjView * vec4(0.0, 0.0, 1.0, 0.0);
    return eye.xyz / eye.w;
}

// The direction the eye looks through a point of the screen.
vec3 ray(vec2 uv, vec3 eye) {
    vec4 point = InvProjView * vec4(uv * 2.0 - 1.0, 0.5, 1.0);
    return normalize(point.xyz / point.w - eye);
}

// Which way wall j faces, out across the ground.
vec2 faceDirection(int j) {
    return (j < 3 ? 1.0 : -1.0) * FACES[j % 3];
}

// Where a ray from origin along dir is inside a Hex, as distances along it: x going in, y coming out (x >= y when it
// misses), and the walls it goes in and comes out through, z and w. The ray is inside where it is inside all six.
vec4 traceHex(vec3 origin, vec3 dir, vec3 center, float radius) {
    vec2 from = (origin - center).xz;
    vec4 span = vec4(-1.0e9, 1.0e9, 0.0, 0.0);
    for (int j = 0; j < WALLS; j++) {
        vec2 f = faceDirection(j);
        float toward = dot(f, dir.xz);
        float room = radius - dot(f, from);
        if (abs(toward) < 1.0e-9) {
            // running along this wall: inside it all the way, or never
            if (room < 0.0) {
                return vec4(1.0, 0.0, 0.0, 0.0);
            }
            continue;
        }
        float t = room / toward;
        if (toward < 0.0) {
            if (t > span.x) {
                span.x = t;
                span.z = float(j);
            }
        } else if (t < span.y) {
            span.y = t;
            span.w = float(j);
        }
    }
    return span;
}

// How far out a point is, as a share of the way from the center to the wall it faces: under 1 inside.
float shapeLevel(vec3 local, float radius) {
    return max(abs(local.z), max(abs(dot(local.xz, FACES[1])), abs(dot(local.xz, FACES[2])))) / radius;
}

// How much of a wall shows at a height over the cast point: all of it up to rise, thinning out over fall until it is
// gone into the sky.
float wallFade(float height, float rise, float fall) {
    return 1.0 - smoothstep(rise, rise + fall, height);
}

// From outside, a Hex stands tall over everything, the bigger the taller.
float outsideFade(float height, float radius) {
    return wallFade(height, radius + 16.0, radius * 1.5 + 32.0);
}

// From inside, the walls are gone well before they would meet overhead in the distance, so the sky above stays open.
float insideFade(float height, float radius) {
    return wallFade(height, radius * 0.3 + 4.0, radius + 8.0);
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec3 desaturate(vec3 color, float saturation) {
    return mix(vec3(dot(color, LUMA)), color, saturation);
}

float vignette(vec2 uv, float strength) {
    vec2 d = (uv - 0.5) * vec2(1.15, 1.0);
    return 1.0 - strength * smoothstep(0.2, 0.8, length(d));
}

// Keep Minecraft's shadow detail in dim rooms. Fade in the film contrast and grain as the scene gets brighter.
float filmLuma(float luma, float contrast, float grain) {
    return mix(luma, contrast, smoothstep(0.1, 0.5, luma)) + grain * 0.045 * smoothstep(0.0, 0.15, luma);
}

vec3 filmLook(vec3 color, int era, vec2 uv, vec2 screen, float time) {
    vec2 pixel = uv * screen;
    float grain = hash12(floor(pixel) + floor(time * 24.0) * vec2(37.0, 17.0)) - 0.5;
    if (era == 0) {
        // 1950s: black and white like a brightly lit sitcom stage on film: deep blacks, bright whites rolling off softly,
        // a little grain and a gentle vignette
        float luma = dot(color, LUMA);
        float l = smoothstep(0.03, 0.97, luma);
        l = mix(l, l * l * (3.0 - 2.0 * l), 0.4);
        return filmLuma(luma, l, grain) * vec3(1.0, 0.99, 0.96) * vignette(uv, 0.4);
    }
    if (era == 1) {
        // 1960s: crisp, high-contrast black and white
        float luma = dot(color, LUMA);
        float l = clamp((luma - 0.5) * 1.4 + 0.5, 0.0, 1.0);
        return vec3(filmLuma(luma, l, grain)) * vignette(uv, 0.25);
    }
    if (era == 2) {
        // 1970s: warm, saturated film
        vec3 warm = desaturate(color * vec3(1.08, 1.0, 0.84), 1.3);
        return (warm * 0.9 + vec3(0.06, 0.04, 0.02) + grain * 0.05) * vignette(uv, 0.3);
    }
    if (era == 3) {
        // 1980s: bright color on VHS, with bleeding chroma, scanlines and a rolling tracking band
        float band = smoothstep(0.97, 1.0, fract(uv.y * 0.7 - time * 0.12));
        vec2 wobble = vec2(band * 5.0 * sin(time * 43.0 + uv.y * 310.0) / screen.x, 0.0);
        float shift = 1.6 / screen.x;
        vec3 tape = vec3(
                texture(InSampler, uv + wobble + vec2(shift, 0.0)).r,
                texture(InSampler, uv + wobble).g,
                texture(InSampler, uv + wobble - vec2(shift, 0.0)).b);
        tape = desaturate(tape, 1.35) * 1.06;
        tape *= 0.93 + 0.07 * sin(pixel.y * 3.14159);
        tape += band * 0.22 * (hash12(pixel + floor(time * 30.0)) - 0.35);
        return tape + grain * 0.06;
    }
    if (era == 4) {
        // 2000s: the flat look of a sitcom camera
        vec3 flattened = (color - 0.5) * 0.9 + 0.5;
        return desaturate(flattened, 0.9) * vec3(0.98, 1.0, 1.03);
    }
    return color;
}

vec3 eraLook(vec3 scene, int era, vec2 uv, vec2 screen, float time) {
    if (era == 5) {
        return scene;
    }
    vec3 film = clamp(filmLook(scene, era, uv, screen, time), 0.0, 1.0);
    // The grade and vignette can both lower the brightness of a finished Minecraft frame.
    // Mix back just enough white to retain its original luma, including at the edges of the picture.
    float graded = dot(film, LUMA);
    float lift = max(0.0, dot(scene, LUMA) - graded) / max(1.0 - graded, 0.00001);
    return mix(film, vec3(1.0), lift);
}

// Winding back, as the set an era is played on would throw the picture about: 1950s film yanked back through the
// projector, jumping and rolling with its frame line and weaving in the gate; a 1960s broadcast rolling as its vertical
// hold goes and tearing as the horizontal one does; 1970s film and tape juddering; 1980s videotape squashed and skewed as
// the heads race back over it, bands of it slipping sideways as they crawl up; a 2000s disc holding, then jumping back
// in blocks. A stream scrubs back smoothly. amount: how strongly; speed: 1 to 4 times; t: seconds since it began;
// motion: 0 with camera shake turned down. seam: where the frame line rolls through the screen, for the look to draw.
vec2 rewindWarp(vec2 uv, int era, float amount, float speed, float t, float time, vec2 screen, float motion, out float seam) {
    seam = -1.0;
    if (amount <= 0.0) {
        return uv;
    }
    float frame = floor(time * 18.0);
    if (era <= 1) {
        float roll = fract(t * (era == 0 ? 0.55 : 0.32) * speed);
        float jump = era == 0 ? (hash12(vec2(frame, 3.0)) - 0.5) * 0.05 : 0.0;
        float shift = (roll + jump) * amount * motion;
        seam = motion > 0.0 ? 1.0 - fract(shift) : -1.0;
        uv.y = fract(uv.y + shift);
        uv.x += sin(time * 11.0 + frame) * 0.004 * amount * motion;
        if (era == 1) {
            uv.x += pow(uv.y, 4.0) * 0.07 * amount * motion * sin(uv.y * 30.0 + time * 9.0);
        }
        return uv;
    }
    if (era == 2) {
        uv.y += (hash12(vec2(floor(time * 12.0), 7.0)) - 0.5) * 0.014 * amount * motion;
        uv.x += sin(time * 5.0) * 0.003 * amount * motion;
        return uv;
    }
    if (era == 3) {
        uv.y = (uv.y - 0.5) * (1.0 + 0.08 * amount) + 0.5;
        uv.x += (uv.y - 0.5) * 0.035 * amount;
        float band = fract(uv.y * 2.5 - t * 1.6 * speed);
        float slip = step(0.82, band) * (hash12(vec2(floor(uv.y * 90.0), floor(time * 30.0))) - 0.5);
        uv.x += slip * 0.06 * amount;
        return uv;
    }
    if (era == 4 && fract(time * 2.0 * speed) < 0.35 * amount) {
        vec2 block = vec2(16.0) * clamp(screen.y / 480.0, 1.0, 3.0);
        uv = (floor(uv * screen / block) + 0.5) * block / screen;
    }
    return uv;
}

// What winding back lays over the picture: the projector's flicker, scratches, dust and dark frame line rolling through
// in the 1950s and 1960s; a smear to one side and the odd dropout across 1970s tape; bands of snow and white streaks on
// videotape; a slight dim on a disc or a stream. flash: how strongly flicker shows, less with flashing turned down.
vec3 rewindLook(vec3 color, vec2 uv, vec2 screenUv, vec2 pixel, int era, float amount, float speed, float t, float time, vec2 screen,
                float flash, float seam) {
    if (amount <= 0.0) {
        return color;
    }
    float frame = floor(time * 18.0);
    if (era <= 1) {
        color *= 1.0 + (hash12(vec2(frame, 1.0)) - 0.5) * 0.6 * amount * flash;
        for (int k = 0; k < 2; k++) {
            float x = hash12(vec2(frame, 5.0 + float(k) * 7.0));
            float line = 1.0 - smoothstep(0.0, 1.2 / screen.x, abs(screenUv.x - x));
            color = mix(color, vec3(k == 0 ? 0.92 : 0.08), line * step(0.45, hash12(vec2(frame, 9.0 + float(k)))) * 0.65 * amount);
        }
        float dust = step(0.9975, hash12(floor(pixel / 3.0) + frame * vec2(13.0, 7.0)));
        color = mix(color, vec3(era == 0 ? 0.04 : 0.9), dust * amount);
        if (seam >= 0.0) {
            float d = abs(screenUv.y - seam);
            d = min(d, 1.0 - d);
            color *= 1.0 - (1.0 - smoothstep(0.0, 0.035, d)) * amount;
        }
        return color;
    }
    if (era == 2) {
        vec3 smear = texture(InSampler, clamp(uv + vec2(0.012, 0.0), 0.0, 1.0)).rgb;
        color = mix(color, eraLook(smear, 2, uv, screen, time), 0.35 * amount);
        color *= mix(vec3(1.0), vec3(1.08, 0.98, 0.84), amount);
        float dropout = step(0.985, hash12(vec2(floor(screenUv.y * 140.0), floor(time * 20.0))));
        return mix(color, vec3(0.95, 0.9, 0.8), dropout * amount * 0.8 * flash);
    }
    if (era == 3) {
        float band = fract(screenUv.y * 2.5 - t * 1.6 * speed);
        float inBand = smoothstep(0.78, 0.86, band) * (1.0 - smoothstep(0.95, 1.0, band));
        float snow = hash12(pixel + floor(time * 60.0) * vec2(17.0, 31.0));
        color = mix(color, vec3(snow), inBand * 0.55 * amount);
        float streak = step(0.993, hash12(vec2(floor(screenUv.y * 220.0), floor(time * 40.0))));
        return mix(color, vec3(1.0), streak * amount * 0.7 * flash);
    }
    return color * (1.0 - 0.12 * amount);
}

// Where a color lies around the wheel, 0 to 1 from red.
float hueOf(vec3 c) {
    float hi = max(c.r, max(c.g, c.b));
    float lo = min(c.r, min(c.g, c.b));
    float d = hi - lo;
    if (d < 1.0e-4) {
        return 0.0;
    }
    float h = hi == c.r ? mod((c.g - c.b) / d, 6.0) : hi == c.g ? (c.b - c.r) / d + 2.0 : (c.r - c.g) / d + 4.0;
    return h / 6.0;
}

// The threshold of a 4 by 4 ordered dither at a cell, 0 to 1, the dither the mod's pixel magic fades by.
float bayer4(vec2 cell) {
    const float ORDER[16] = float[16](0.0, 8.0, 2.0, 10.0, 12.0, 4.0, 14.0, 6.0, 3.0, 11.0, 1.0, 9.0, 15.0, 7.0, 13.0, 5.0);
    vec2 m = mod(cell, 4.0);
    return ORDER[int(m.y) * 4 + int(m.x)] / 16.0;
}

// Which texel of the world a pixel shows, on the face it lies on: a sixteenth of a block close by, as Minecraft's own
// textures are, coarser further off so a texel is never smaller than a pixel. xy: the texel across its face, z: a seed
// for its block. The sky and your hand, which have no blocks, get small squares of the screen instead.
vec3 texelCell(vec3 position, vec3 dir, vec3 normal, float footprint, vec2 pixel, bool onScreen) {
    if (onScreen) {
        vec2 square = floor(pixel / 3.0);
        return vec3(square, hash12(floor(square / 5.0) + vec2(41.0, 13.0)));
    }
    vec3 world = position + Grid.xyz;
    float size = exp2(ceil(log2(max(footprint * 1.5 * 16.0, 1.0)))) / 16.0;
    vec3 texel = floor(world / size);
    vec2 across = normal.x > normal.y && normal.x > normal.z ? texel.zy : normal.y > normal.z ? texel.xz : texel.xy;
    // the block of air before the face, the same for all of it
    vec3 block = floor(world - dir * 0.01);
    return vec3(across, hash12(block.xz * 1.37 + block.y * vec2(5.3, 2.9)));
}

// Color coming into a black and white picture the way the Hex paints it: texel by texel over every block, each texel of
// a face taking its color at its own moment in a crisp ordered dither, so the world's own textures are painted over a
// pixel at a time. A pale wash comes first, as if tinted by hand, then the colors for real: the most vivid first, the
// reds ahead of the rest, the dull walls and roads last, each block in its own time. k runs from 0, all grey, to 1, all
// color; run backwards it drains out the same way, the vivid reds lingering longest. glint is how freshly the texel has
// turned, 1 the moment it does and gone soon after.
vec3 colorIn(vec3 grey, vec3 color, float k, vec3 cell, out float glint) {
    float hi = max(color.r, max(color.g, color.b));
    float lo = min(color.r, min(color.g, color.b));
    float saturation = hi > 1.0e-4 ? (hi - lo) / hi : 0.0;
    float hue = hueOf(color);
    float fromRed = min(hue, 1.0 - hue) * 2.0;
    float dither = bayer4(cell.xy);
    float delay = clamp(0.34 * (1.0 - saturation) + 0.14 * fromRed + (cell.z - 0.5) * 0.14, 0.0, 0.56);
    float washAt = 0.03 + 0.18 * dither + cell.z * 0.05;
    float bloomAt = delay + 0.32 * dither;
    float washed = step(washAt, k);
    float bloomed = step(bloomAt, k);
    glint = bloomed * (1.0 - smoothstep(0.0, 0.07, k - bloomAt));
    vec3 wash = grey + (color - vec3(dot(color, LUMA))) * 0.4;
    return mix(mix(grey, wash, washed), color, bloomed);
}

// The look of a point of the Hex while one era gives way to the next: k from 0, still the era before, to 1, all the new
// one. Into or out of black and white the color comes or goes texel by texel; from one era in color to another the
// picture turns over texel by texel in the same dither. Each texel glints warm white as it turns.
vec3 eraChange(vec3 world, int before, int after, float k, vec3 cell, vec2 uv, vec2 screen, float time) {
    vec3 prior = eraLook(world, before, uv, screen, time);
    vec3 next = eraLook(world, after, uv, screen, time);
    bool wasGrey = before <= 1;
    bool isGrey = after <= 1;
    float glint;
    vec3 look;
    if (wasGrey && !isGrey) {
        look = colorIn(prior, next, k, cell, glint);
    } else if (!wasGrey && isGrey) {
        look = colorIn(next, prior, 1.0 - k, cell, glint);
    } else {
        float at = 0.06 + 0.82 * (0.7 * bayer4(cell.xy) + 0.3 * cell.z);
        look = k >= at ? next : prior;
        glint = step(at, k) * (1.0 - smoothstep(0.0, 0.07, k - at)) * 0.6;
    }
    return mix(look, vec3(1.0, 0.95, 0.9), glint * 0.38);
}

// How big a texel of the wall is where it is seen with this footprint: an eighth of a block close by, doubling as the
// wall recedes, so a texel never shrinks below a pixel and shimmers.
float wallTexel(float footprint) {
    return exp2(ceil(log2(max(footprint * 1.5 * WALL_TEXELS, 1.0)))) / WALL_TEXELS;
}

// One band of rows, each rows texels high, where bars of red light tear across the wall: whether a bar covers this
// point, and how hot it burns, 0 scarlet to 1 white. They come and go frame by frame, more of them the higher chance.
vec2 tearingBar(vec2 p, vec2 texel, float cell, float rows, float frame, float chance, float salt) {
    float row = floor(texel.y / rows);
    float run = floor(p.x / BAR_RUN);
    vec2 key = vec2(row * 1.31 + salt, run * 2.07 - salt) + frame * vec2(3.71, 1.93);
    if (hash12(key) < 1.0 - chance) {
        return vec2(0.0);
    }
    float start = (run + hash12(key + 11.0) * 0.5) * BAR_RUN;
    float end = start + (0.1 + hash12(key + 23.0) * 0.4) * BAR_RUN;
    float x = (texel.x + 0.5) * cell;
    float pick = hash12(key + 37.0);
    return vec2(step(start, x) * step(x, end), pick > 0.8 ? 1.0 : pick > 0.4 ? 0.5 : 0.0);
}

// How the wall glitches at a point, all of it on its texel grid, the way everything the Hex makes glitches. x: the snow
// of a dead channel, faint and everywhere; y: red glitch light, bars tearing across the wall and pixels flickering over
// it; z: how hot that light burns, 0 scarlet to 1 white; w: scanlines rolling down it, each with a fading trail. Now and
// then a patch of it breaks up hard for a few frames, its snow thick and jumping sideways: burst is 1 there. All of it
// comes thicker the more the wall is lit.
vec4 glitchAt(vec2 p, float footprint, float time, float lit, float seed, out float burst) {
    float cell = wallTexel(footprint);
    vec2 texel = floor(p / cell);
    float frame = mod(floor(time * 15.0), 997.0);
    float slow = mod(floor(time * 15.0 / 4.0), 997.0);
    // the patches, three blocks by two, laid out unevenly row by row
    float band = floor(p.y / 2.0);
    vec2 tile = vec2(floor(p.x / 3.0 + hash12(vec2(band, seed)) * 3.0), band);
    burst = step(0.988 - 0.04 * lit, hash12(tile + slow * vec2(7.3, 2.9) + seed));
    vec2 jumped = texel + burst * vec2(floor(hash12(tile + frame * 1.7) * 7.0) - 3.0, 0.0);
    float snow = hash12(jumped + mod(floor(time * 24.0), 997.0) * vec2(13.1, 7.7) + seed);
    // red pixels flickering, now and then two side by side, a torn bit of a line
    float chance = 0.004 + 0.03 * lit + 0.03 * burst;
    float lone = step(1.0 - chance, hash12(texel + frame * vec2(5.3, 11.9) + seed + 71.0));
    float pair = step(1.0 - chance * 0.5, hash12(vec2(floor(texel.x / 2.0), texel.y) + frame * vec2(9.1, 3.3) + seed + 131.0));
    float pixel = max(lone, pair);
    float pixelHeat = hash12(texel + frame * 2.3 + seed) > 0.7 ? 1.0 : 0.5;
    // bars tearing across it, a texel thick, two, or three
    vec2 bar = tearingBar(p, texel, cell, 1.0, frame, 0.010 + 0.05 * lit, seed);
    vec2 thick = tearingBar(p, texel, cell, 2.0, frame, 0.006 + 0.04 * lit, seed + 17.0);
    vec2 thicker = tearingBar(p, texel, cell, 3.0, frame, 0.003 + 0.03 * lit, seed + 31.0);
    float red = max(max(bar.x, thick.x), max(thicker.x, pixel));
    float heat = max(max(bar.x * bar.y, thick.x * thick.y), max(thicker.x * thicker.y, pixel * pixelHeat));
    // a scanline every so far, rolling down, a texel thick with its trail fading above it
    float above = mod((texel.y + 0.5) * cell + time * 2.4 + seed * 5.0, SCAN_GAP);
    float scan = above < cell ? 1.0 : 0.3 * max(0.0, 1.0 - above / 3.0);
    return vec4(snow, red, heat, scan);
}

// How a point of a wall is stirred by the blows it has taken: x the red rings racing out from each, y the white-hot
// flash where it struck, z the red glow it leaves behind for a while.
vec3 rippleAt(vec3 hit) {
    vec3 stir = vec3(0.0);
    for (int i = 0; i < MAX_RIPPLES; i++) {
        float age = Ripples[i].w;
        if (age < 0.0) {
            continue;
        }
        float strength = RippleStrength[i / 4][i % 4];
        float d = length(hit - Ripples[i].xyz);
        float reach = 6.0 + 22.0 * strength;
        float width = 0.8 + 0.12 * age;
        float fade = exp(-age / (10.0 + 16.0 * strength));
        float front = (d - reach * (1.0 - exp(-age / 10.0))) / width;
        stir.x += strength * fade * exp(-front * front);
        // a second, fainter ring a little behind the first
        float echo = (d - reach * 0.6 * (1.0 - exp(-max(age - 4.0, 0.0) / 10.0))) / (width * 1.5);
        stir.x += 0.55 * strength * fade * exp(-echo * echo) * step(4.0, age);
        stir.y += strength * exp(-d * (0.8 - 0.4 * strength)) * exp(-age / 4.0);
        stir.z += strength * exp(-d / (4.0 + 7.0 * strength)) * exp(-age / 35.0);
    }
    return min(stir, vec3(1.0, 1.5, 1.0));
}

// Texels to a block where the Hex parts: chunky, like Minecraft's own textures.
const float TEXEL = 8.0;

// Blocks short of its wall's corners that an opening's edges stop, as Hexes has it.
const float PART_MARGIN = 2.0;

// Where a caster is parting their Hex: a seam of light runs up the wall from where they took hold, and the wall pulls
// apart from it like curtains, from the ground up, as wide as they choose but never past its corners. Drawn on the
// wall's own texel grid. x: no wall here; y: how hot the burning edge is here, in flat bands like Minecraft fire (0
// none, 1 crimson, 2 scarlet, 3 white-hot); z: the wall bunched up just beyond the edge.
vec3 openingAt(vec3 hit, int face, vec3 center, float radius, vec4 tear, float time) {
    float pulled = tear.w;
    if (pulled < 0.0) {
        return vec3(0.0);
    }
    // only the wall that was taken hold of parts; the opening ends at its corners
    vec2 held = (tear.xyz - center).xz;
    int heldFace = 0;
    float best = -1.0e9;
    for (int j = 0; j < WALLS; j++) {
        float d = dot(faceDirection(j), held);
        if (d > best) {
            best = d;
            heldFace = j;
        }
    }
    if (face != heldFace) {
        return vec3(0.0);
    }
    vec2 f = faceDirection(face);
    vec2 along = vec2(-f.y, f.x);
    vec2 texel = floor(vec2(dot((hit - tear.xyz).xz, along), hit.y - center.y) * TEXEL);
    float frame = floor(time * 8.0);
    float side = texel.x < 0.0 ? 1.0 : 0.0;
    // each edge stops short of the corner on its side
    float halfSide = radius * 0.5773503;
    float fromMiddle = dot(held, along);
    float limit = max(0.0, min(pulled, (side > 0.5 ? halfSide + fromMiddle : halfSide - fromMiddle) - PART_MARGIN));
    // the edges step in whole texels, jagged and crawling like flames
    float jag = floor(hash12(vec2(texel.y, frame + side * 31.0)) * 3.0) + floor(hash12(vec2(floor(texel.y / 4.0), floor(time * 3.0) + side * 17.0)) * 4.0);
    float edge = (abs(texel.x + 0.5) - jag) / TEXEL - limit;
    if (edge < 0.0) {
        // now and then a hot texel still clinging just inside, about to drop away
        float ember = step(0.94, hash12(texel + frame * 3.1)) * step(-0.4, edge);
        return vec3(1.0 - ember, 2.0 * ember, 0.0);
    }
    float heat = edge + hash12(texel + frame * 1.7) * 0.22;
    float level = heat < 0.18 ? 3.0 : heat < 0.42 ? 2.0 : heat < 0.75 ? 1.0 : 0.0;
    float bunched = edge < 1.5 ? 1.0 : edge < 3.0 ? 0.5 : 0.0;
    return vec3(0.0, level, bunched);
}

// The wall: mostly clear, but glitching the way everything the Hex makes glitches, on a grid of eighths of a block: the
// faint snow of a dead channel all over it, bars of red light tearing across it, red pixels flickering over it, a patch
// of it now and then breaking up hard, and scanlines rolling down it. It is bright where it is seen edge-on and up the
// corners where one wall meets the next. Where it has been struck it flares red, rings of red run out across it, and it
// glitches harder there. Where its caster parts it, it stands open between two burning edges.
vec4 wallLayer(vec3 hit, float travel, vec3 center, float radius, int face, vec3 dir, float pixelAngle, float time, vec4 style,
               float strength, vec4 tear) {
    vec3 local = hit - center;
    vec2 f = faceDirection(face);
    float facing = abs(dot(dir.xz, f));
    float rim = pow(1.0 - facing, 3.0);
    float flare = style.y;
    float footprint = travel * pixelAngle / max(facing, 0.2);

    // the corners: how near the next wall over is
    float nearest = 1.0e9;
    for (int j = 0; j < WALLS; j++) {
        if (j != face) {
            nearest = min(nearest, radius - dot(faceDirection(j), local.xz));
        }
    }
    float ridge = 1.0 - smoothstep(0.0, footprint * 1.5 + 0.1, max(nearest, 0.0));

    vec3 stir = rippleAt(hit);
    vec2 surface = vec2(dot(local.xz, vec2(-f.y, f.x)), local.y);
    float burst;
    vec4 glitch = glitchAt(surface, footprint, time, flare + stir.x + stir.y, float(face) * 7.31, burst);
    // with flashing turned down, the red glitches show less
    float red = glitch.y * mix(0.45, 1.0, clamp((Crossing.z - 0.45) / 0.55, 0.0, 1.0));

    float alpha = 0.03 + 0.35 * rim + (0.05 + 0.12 * burst) * glitch.x + 0.5 * red + 0.25 * glitch.w + 0.4 * ridge;
    vec3 color = mix(vec3(0.94, 0.93, 0.98), vec3(1.0, 0.62, 0.7), clamp(rim * 0.4, 0.0, 1.0));
    color *= 0.82 + 0.3 * glitch.x;
    color = mix(color, vec3(1.0, 0.9, 0.93), ridge * 0.6);
    // the scanlines white-hot, their trails scarlet
    vec3 scan = glitch.w > 0.99 ? vec3(1.0, 0.9, 0.925) : vec3(1.0, 0.45, 0.55);
    color = mix(color, scan, min(1.0, glitch.w * 1.5));
    vec3 hot = glitch.z > 0.75 ? vec3(1.0, 0.9, 0.925) : glitch.z > 0.25 ? vec3(1.0, 0.2, 0.333) : vec3(0.878, 0.078, 0.235);
    color = mix(color, hot, red);

    // spreading out or rushing back in, it burns scarlet, as brightly seen from inside as out
    float vivid = flare * (0.16 + 0.4 * rim + 0.4 * red + 0.3 * ridge);
    color = mix(color, mix(vec3(1.0, 0.36, 0.45), vec3(1.0, 0.85, 0.88), max(red * 0.8, ridge)), flare * 0.7);

    // struck: it reddens where it was hit and in the rings running out from there, white-hot right at the blow, and
    // the red lingers in the glitches around it. However hard it is hit, what stands inside still shows through.
    vivid += min(0.6, 0.8 * stir.x + 0.35 * stir.z + 0.6 * stir.z * red + 0.4 * stir.x * red) + 1.0 * stir.y;
    color = mix(color, vec3(1.0, 0.08, 0.16), clamp(stir.x + stir.y + 0.9 * stir.z, 0.0, 1.0));
    color = mix(color, vec3(1.0, 0.88, 0.9), clamp(0.7 * stir.y * stir.y, 0.0, 0.7));

    float warning = style.z;
    if (warning > 0.0) {
        float roll = hash12(vec2(floor(time * 12.0), 3.0));
        alpha *= roll < warning * 0.6 ? 0.15 : 1.0 + warning * 0.5;
    }

    // changing era, the whole wall flares with static
    float channel = style.w;
    color = mix(color, vec3(glitch.x), channel * 0.8);
    alpha = mix(alpha, 0.75, channel * 0.8);

    // parted: nothing where it stands open, the bunched wall reddening toward the edges, and the edges themselves
    // burning in flat bands of crimson, scarlet and white
    vec3 parted = openingAt(hit, face, center, radius, tear, time);
    alpha = alpha * (1.0 - parted.x) + 0.22 * parted.z;
    vivid *= 1.0 - parted.x;
    color = mix(color, vec3(1.0, 0.3, 0.36), 0.55 * parted.z);
    // faint as the wall itself is from inside, its flaring, its wounds and its parting never are
    alpha = alpha * strength + vivid * mix(0.75, 1.0, strength);
    if (parted.y > 0.0) {
        color = parted.y > 2.5 ? vec3(1.0, 0.93, 0.88) : parted.y > 1.5 ? vec3(1.0, 0.27, 0.33) : vec3(0.74, 0.05, 0.15);
        alpha = max(alpha, parted.y > 2.5 ? 0.97 : parted.y > 1.5 ? 0.9 : 0.8);
    }
    return vec4(clamp(color, 0.0, 1.0), clamp(alpha, 0.0, 0.97));
}

// The snow of a set between channels, with bars rolling up through it.
vec3 channelStatic(vec2 uv, vec2 pixel, float time) {
    float s = hash12(floor(pixel / 2.0) + floor(time * 30.0) * vec2(7.0, 3.0));
    float bars = 0.75 + 0.25 * smoothstep(0.0, 0.25, abs(fract(uv.y * 2.0 + time * 3.0) - 0.5));
    return vec3(s * bars);
}

// 0 below a, rising to 1 by b, holding, and falling back to 0 from c to d.
float window(float x, float a, float b, float c, float d) {
    return smoothstep(a, b, x) * (1.0 - smoothstep(c, d, x));
}

// The colors of the spectrum around a wheel: red at 0, then yellow, green, blue and violet.
vec3 spectrum(float h) {
    return clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
}

// The picture split into its spectrum as if through a prism: copies of it from red to violet, each thrown a little
// further aside, most toward the edges of the view.
vec3 prism(vec2 uv, float spread, float time) {
    vec2 away = uv - 0.5;
    vec3 sum = vec3(0.0);
    vec3 weight = vec3(0.0);
    for (int i = 0; i < 6; i++) {
        float k = float(i) / 5.0;
        vec3 tint = spectrum(k * 0.8);
        vec2 offset = (away * 0.09 + vec2(0.018 * sin(time * 6.0 + k * 4.0), 0.0)) * (k - 0.5) * spread;
        sum += texture(InSampler, clamp(uv + offset, 0.0, 1.0)).rgb * tint;
        weight += tint;
    }
    return sum / max(weight, vec3(1.0e-3));
}

// The world seen in its heat: cold violet and blue through to red, and white-hot.
vec3 thermal(float l) {
    vec3 c = spectrum(0.72 * (1.0 - l));
    return mix(c * (0.3 + 0.7 * smoothstep(0.0, 0.35, l)), vec3(1.0), smoothstep(0.82, 1.0, l));
}

// The world as if x-rayed: dark where it was bright, its outlines glowing pale blue.
vec3 xray(vec2 uv, vec2 screen, float l) {
    vec2 d = 1.5 / screen;
    float gx = dot(texture(InSampler, uv + vec2(d.x, 0.0)).rgb - texture(InSampler, uv - vec2(d.x, 0.0)).rgb, LUMA);
    float gy = dot(texture(InSampler, uv + vec2(0.0, d.y)).rgb - texture(InSampler, uv - vec2(0.0, d.y)).rgb, LUMA);
    float edge = clamp(length(vec2(gx, gy)) * 5.0, 0.0, 1.0);
    return vec3(0.3, 0.55, 0.85) * (1.0 - l) * 0.5 + vec3(0.8, 0.93, 1.0) * edge;
}

// The snow of a color set with no signal: grey speckles with a little of every color in them.
vec3 snow(vec2 pixel, float time) {
    vec2 cell = floor(pixel / 2.0);
    float frame = floor(time * 30.0);
    float grey = hash12(cell + frame * vec2(7.0, 3.0));
    vec3 tint = vec3(hash12(cell + frame * 1.31 + 11.0), hash12(cell + frame * 1.73 + 23.0), hash12(cell + frame * 2.11 + 37.0));
    return mix(vec3(grey), tint, 0.35);
}

// How far the view is into rolling once as it comes through, as a set does losing its hold: 0 to 1.
float crossingRoll(float p, float motion) {
    return smoothstep(0.24, 0.44, p) * motion;
}

// Where the beam painting the new picture in has come down to, coming through: from over the top of the view at the
// start to under its bottom at the end.
float beamHeight(float p) {
    return 1.03 - 1.06 * smoothstep(0.42, 0.9, p);
}

// Whether the beam has painted a row of the screen yet.
float paintedBy(float beam, float y) {
    return smoothstep(beam - 0.002, beam + 0.002, y);
}

// Where a point of the screen shows from while the view comes through a wall: rippling with the field, lines torn
// sideways as the signal breaks up, rolling once, and bulging like the glass of a picture tube as the picture becomes
// one.
vec2 crossingWarp(vec2 uv, float p, float time, float strength, float motion) {
    float field = window(p, 0.0, 0.1, 0.45, 0.7) * strength;
    float torn = window(p, 0.15, 0.3, 0.5, 0.75) * strength * motion;
    float bulge = window(p, 0.4, 0.62, 0.78, 1.0) * strength;
    vec2 q = uv;
    q.x += (sin(q.y * 38.0 + time * 31.0) * 0.004 + sin(q.y * 9.0 - time * 13.0) * 0.006) * field * (0.3 + 0.7 * motion);
    float row = floor(q.y * 72.0);
    float frame = floor(time * 24.0);
    float tear = step(0.72, hash12(vec2(row, frame)));
    q.x += (hash12(vec2(row * 1.7, frame + 5.0)) - 0.5) * 0.09 * tear * torn;
    q.y = fract(q.y + crossingRoll(p, motion));
    vec2 c = q * 2.0 - 1.0;
    c *= 1.0 + bulge * 0.1 * dot(c, c);
    return c * 0.5 + 0.5;
}

// The view coming through a wall, over the picture. It breaks up into the spectrum: band by band the world flashes
// into its heat, x-rayed, or split as through a prism, with rainbow light running across it. The snow of a set between
// channels tears through it and swallows it, it rolls, and then a beam runs down the screen painting the picture on
// the far side in, line by line, as a television's is, the phosphor glowing behind it and its scanlines fading.
vec3 crossingLook(vec3 color, vec2 uv, vec2 screenUv, vec2 pixel, float p, float time, vec2 screen, float strength, float motion) {
    float field = window(p, 0.0, 0.1, 0.45, 0.72) * strength;
    float noise = window(p, 0.16, 0.34, 0.52, 0.85) * strength;
    float beam = beamHeight(p);
    float painted = paintedBy(beam, screenUv.y);
    float rough = 1.0 - painted;
    vec3 scene = texture(InSampler, uv).rgb;
    float l = dot(scene, LUMA);
    // bands of it, their edges stepping raggedly across the view, each a few frames in one part of the spectrum
    float row = floor(uv.y * 9.0 + (hash12(vec2(floor(uv.x * 6.0), floor(time * 9.0))) - 0.5) * 0.6 - time * 2.3);
    float pick = hash12(vec2(row, floor(time * 11.0)));
    vec3 split = prism(uv, 0.4 + field * 1.4, time);
    vec3 view = pick < 0.2 ? mix(thermal(l), split, 0.3) * 0.9 : pick < 0.36 ? xray(uv, screen, l) : split;
    color = mix(color, view, field * mix(0.2, 0.92, rough));
    float streak = pow(0.5 + 0.5 * sin((uv.x * 0.7 + uv.y) * 17.0 - time * 13.0), 12.0);
    color += spectrum(uv.x * 0.5 + uv.y * 0.35 - time * 0.8) * streak * field * 0.4 * rough;
    // the snow, tearing through in bands, and everywhere at its worst
    float strip = smoothstep(0.35, 0.65, hash12(vec2(floor(uv.y * 26.0 + time * 7.0), floor(time * 15.0))));
    float everywhere = window(p, 0.28, 0.36, 0.44, 0.52);
    color = mix(color, snow(pixel, time), noise * rough * max(strip, everywhere) * 0.85);
    // the black bar between frames, rolling through
    float roll = crossingRoll(p, motion);
    if (roll > 0.0 && roll < 1.0) {
        color *= smoothstep(0.0, 0.035, abs(screenUv.y - (1.0 - roll)));
    }
    // the beam, white-hot, and the phosphor still glowing just behind it
    if (beam > -0.03 && beam < 1.03) {
        float dy = screenUv.y - beam;
        float line = exp(-pow(dy * screen.y / 3.0, 2.0));
        float afterglow = painted * exp(-max(dy, 0.0) * 10.0);
        color += vec3(1.0, 0.94, 0.96) * line * 0.85 * strength + vec3(1.0, 0.3, 0.42) * afterglow * 0.15 * strength;
    }
    // scanlines over the fresh picture, fading as it settles
    float lines = 0.8 + 0.2 * sin(pixel.y * 3.14159);
    color *= mix(1.0, lines, clamp((painted * (1.0 - smoothstep(0.85, 1.0, p)) + rough * noise) * strength, 0.0, 1.0));
    // and the flash of passing through the field itself
    float flash = (1.0 - smoothstep(0.0, 0.08, p)) * 0.5 * strength;
    return mix(color, vec3(0.96, 0.9, 1.0), flash);
}

// Of the way round a sweep comes to a point of a fallen Hex's home, how much is its height on the house, as Remnants
// has it.
const float REMNANT_UP = 0.18;

// A home left standing after its Hex fell, or drawn in past, stepping back through the eras one at a time with its
// blocks: each era sweeps round the house and up it in turn, the picture turning over it texel by texel as an era
// spreads over a Hex, a line of scarlet running round it ahead of the new era, and holds a moment before the next. Down
// to black and white, it goes a block at a time. Grain crawls over it. color: the picture as it really is, local: where
// the point is in the box around it, size: the box's size, style: x the era it is leaving, y the era sweeping round it,
// z how far round the sweep has come, w where round it the sweep set off from.
vec3 remnantLook(vec3 color, vec3 local, vec3 size, vec3 cell, vec2 uv, vec2 pixel, vec2 screen, float time, float amount, vec4 style) {
    vec3 fromMiddle = local - size * 0.5;
    float around = fract((atan(fromMiddle.z, fromMiddle.x) - style.w) / 6.2831853);
    float up = clamp(local.y / max(size.y, 1.0), 0.0, 1.0);
    float reached = style.z - (around * (1.0 - REMNANT_UP) + up * REMNANT_UP);
    float k = clamp(reached / 0.06, 0.0, 1.0);
    vec3 look = eraChange(color, int(style.x + 0.5), int(style.y + 0.5), k, cell, uv, screen, time);
    // the line of scarlet running round it ahead of the new era, glittering texel by texel
    float edge = exp(-reached * reached / 0.0007) * step(style.z, 0.999);
    float glitter = hash12(cell.xy + cell.z * 61.0 + floor(time * 14.0) * vec2(5.0, 9.0));
    look += vec3(1.0, 0.16, 0.24) * edge * (0.12 + 0.6 * step(0.8, glitter));
    float grain = hash12(floor(pixel / 2.0) + floor(time * 30.0) * vec2(7.0, 3.0));
    return mix(look, vec3(grain), 0.04 * amount);
}

vec4 over(vec4 below, vec4 above) {
    float a = above.a + below.a * (1.0 - above.a);
    vec3 c = (above.rgb * above.a + below.rgb * below.a * (1.0 - above.a)) / max(a, 1.0e-4);
    return vec4(c, a);
}

// The rounded 4:3 screen of an old set; outside it is black. Coming in, its edges close in from past the edges of the
// view.
float televisionMask(vec2 uv, vec2 screen, float amount, float roundness) {
    if (amount <= 0.0) {
        return 1.0;
    }
    float aspect = screen.x / screen.y;
    float target = 4.0 / 3.0;
    vec2 p = uv - 0.5;
    if (aspect > target) {
        p.x *= aspect / target;
    } else {
        p.y *= target / aspect;
    }
    p /= mix(1.45, 1.0, smoothstep(0.0, 1.0, amount));
    vec2 q = abs(p) - vec2(0.5 - roundness);
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - roundness;
    float inside = 1.0 - smoothstep(-0.003, 0.003, d);
    return mix(1.0, inside, smoothstep(0.0, 0.25, amount));
}

// Out past where the Hex's caster can see, the show has stopped: the picture drains and dims, the signal frays into a
// little snow, and a faint bright band rolls slowly down it, as on a set left on with nothing on the air.
vec3 unwatchedLook(vec3 color, vec2 uv, vec2 pixel, float time, float amount) {
    color = mix(color, vec3(dot(color, LUMA)), 0.5 * amount);
    color *= 1.0 - 0.2 * amount;
    float band = fract(uv.y * 0.7 - time * 0.06);
    color += vec3(0.06) * amount * smoothstep(0.0, 0.05, band) * (1.0 - smoothstep(0.05, 0.16, band));
    return mix(color, snow(pixel, time), 0.1 * amount);
}

// The wall is drawn as far out as the world is and no further, fading as the world does toward the edge of what is drawn.
float drawnOut(vec3 at, vec3 eye) {
    float across = length((at - eye).xz);
    return 1.0 - smoothstep(Grid.w * 0.8, Grid.w, across);
}

void main() {
    float time = Params.x;
    vec2 screen = Params.yz;
    vec2 pixel = texCoord * screen;

    // coming through a wall, the picture itself is thrown about: everything is drawn from where it now shows from
    float p = Crossing.x >= 0.0 ? Crossing.x / CROSS_SECONDS : 2.0;
    bool coming = p < 1.0;
    vec2 uv = coming ? crossingWarp(texCoord, p, time, Crossing.z, Crossing.w) : texCoord;
    // winding back, the picture inside is thrown about the way the era's set would show it
    float rewind = Rewind.x * Camera.y;
    float seam;
    uv = rewindWarp(uv, int(Camera.z + 0.5), rewind, Rewind.y, Rewind.z, time, screen, Crossing.w, seam);
    // nothing shows past the edge of the bulging glass
    float tube = step(0.0, uv.x) * step(uv.x, 1.0) * step(0.0, uv.y) * step(uv.y, 1.0);
    uv = clamp(uv, 0.0, 1.0);
    vec3 scene = texture(InSampler, uv).rgb;

    float depth = texture(DepthSampler, uv).r;
    bool hand = texture(HandDepthSampler, uv).r > 0.0;
    float ndcDepth = depth;
#ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    ndcDepth = depth * 2.0 - 1.0;
#endif
    vec4 world = InvProjView * vec4(uv * 2.0 - 1.0, ndcDepth, 1.0);
    vec3 position = world.xyz / world.w;
    // which way the surface faces, from how it turns between pixels: worked out before anything branches, as it must be
    vec3 normal = abs(cross(dFdx(position), dFdy(position)));
    vec3 eye = eyePosition();
    float dist = length(position - eye);
    vec3 dir = ray(uv, eye);
    float pixelAngle = length(ray(uv + vec2(0.0, 1.0 / screen.y), eye) - dir);
    if (depth <= 0.0) {
        dist = 1.0e9;
    }
    if (hand) {
        dist = 0.0;
    }

    int count = int(Camera.w + 0.5);
    int around = int(Camera.x + 0.5) - 1;
    float crossing = 0.0;
    // how much of what is seen lies out past a tear in the wall around you, the world as it really is
    float throughTear = 0.0;
    vec4 wall = vec4(0.0);
    for (int i = 0; i < 4; i++) {
        if (i >= count) {
            break;
        }
        vec3 c = Shapes[i].xyz;
        float r = Shapes[i].w;
        // standing at an opening, holding it, is not standing in the wall
        crossing = max(crossing, (1.0 - smoothstep(0.0, 1.2, abs(shapeLevel(eye - c, r) - 1.0) * r)) * step(Tears[i].w, -0.5));
        vec4 span = traceHex(eye, dir, c, r);
        float t0 = span.x;
        float t1 = span.y;
        if (t0 >= t1 || t1 <= 0.0) {
            continue;
        }
        if (t0 < 0.0) {
            // from inside: the far side of the wall, faintly, wherever it stands before what you are looking at
            if (t1 < dist) {
                vec3 farSide = eye + dir * t1;
                int farFace = int(span.w + 0.5);
                // as in the show, those inside barely see it: a faint shimmer, unless it flares
                vec4 layer = wallLayer(farSide, t1, c, r, farFace, dir, pixelAngle, time, Styles[i], 0.28, Tears[i]);
                layer.a *= insideFade(farSide.y - c.y, r) * drawnOut(farSide, eye);
                wall = over(wall, layer);
                if (i == around) {
                    throughTear = max(throughTear, openingAt(farSide, farFace, c, r, Tears[i], time).x);
                }
            }
        } else if (t0 < dist) {
            // from outside: only the wall. What stands inside it looks just as it really is; the era is only seen
            // from within
            vec3 entry = eye + dir * t0;
            int entryFace = int(span.z + 0.5);
            float open = openingAt(entry, entryFace, c, r, Tears[i], time).x;
            if (open > 0.0 && t1 < dist) {
                // through where it stands open, the rest of the wall stands beyond it, just as plain to someone outside,
                // if a little fainter for being further off
                vec3 farSide = eye + dir * t1;
                float farContact = exp(-max(dist - t1, 0.0) * 3.0);
                vec4 far = wallLayer(farSide, t1, c, r, int(span.w + 0.5), dir, pixelAngle, time, Styles[i], 0.8, Tears[i]);
                far.rgb = mix(far.rgb, vec3(1.0, 0.8, 0.84), farContact * 0.5);
                far.a = clamp(far.a + farContact * 0.4, 0.0, 0.95) * outsideFade(farSide.y - c.y, r) * open * drawnOut(farSide, eye);
                wall = over(wall, far);
            }
            // burning brighter where the wall meets the ground and whatever stands in it, though not where it stands open
            float contact = exp(-max(dist - t0, 0.0) * 3.0) * (1.0 - open);
            vec4 layer = wallLayer(entry, t0, c, r, entryFace, dir, pixelAngle, time, Styles[i], 1.0, Tears[i]);
            layer.rgb = mix(layer.rgb, vec3(1.0, 0.8, 0.84), contact * 0.5);
            layer.a = clamp(layer.a + contact * 0.4, 0.0, 0.95) * outsideFade(entry.y - c.y, r) * drawnOut(entry, eye);
            wall = over(wall, layer);
        }
    }

    float insideAmount = Camera.y;
    if (coming) {
        // the picture on the far side of the wall is wherever the beam has painted it in
        float painted = paintedBy(beamHeight(p), texCoord.y);
        insideAmount = Crossing.y > 0.5 ? painted : 1.0 - painted;
    }
    if (around >= 0 && Styles[around].z > 0.0) {
        // a falling Hex flickers in and out of its era
        float roll = hash12(vec2(floor(time * 9.0), 11.0));
        insideAmount *= roll < Styles[around].z * 0.5 ? 0.0 : 1.0;
    }
    int insideEra = int(Camera.z + 0.5);

    vec3 color = scene;
    if (abs(MagicStorm.w) > 0.001 && !hand) {
        vec3 toCaster = MagicStorm.xyz - eye;
        float rayDistance = clamp(dot(toCaster, dir), 0.0, dist);
        float radius = length(toCaster - dir * rayDistance);
        float veil = abs(MagicStorm.w) * (1.0 - smoothstep(1.0, 16.0, radius)) * smoothstep(2.0, 18.0, dist);
        vec3 hue = MagicStorm.w > 0.0 ? vec3(0.23, 0.31, 0.57) : vec3(0.50, 0.13, 0.23);
        float band = sin(floor(pixel.y / 5.0) * 0.19 - time * 4.0);
        vec2 offset = vec2(round(band * 2.0), 0.0) / screen;
        color = mix(color, texture(InSampler, clamp(uv + offset, 0.0, 1.0)).rgb, veil * 0.46);
        color = mix(color, hue, 0.28 * veil);
        scene = color;
    }
    if (insideAmount > 0.0) {
        // everything in a Hex is in its era, magic and all: grey in a black and white world, its colors the era's own in
        // the rest. Out through where the wall stands open, the world is seen as it really is.
        vec3 front = vec3(0.0);
        vec3 inEra;
        if (around >= 0 && EraChange.w > 0.5) {
            // a new era spreading out from the middle: how far it has come in here, the sky last of all, over the last
            // stretch before the wall
            vec3 center = Shapes[around].xyz;
            bool sky = dist >= 1.0e8;
            vec3 local = hand ? -center : position - center;
            float level = sky ? Shapes[around].w : shapeLevel(local, 1.0);
            float ahead = EraChange.y - level;
            float k = clamp(ahead / EraChange.z, 0.0, 1.0);
            vec3 cell = texelCell(position, dir, normal, dist * pixelAngle, pixel, hand || sky);
            inEra = eraChange(scene, int(EraChange.x + 0.5), insideEra, k, cell, uv, screen, time);
            // the front itself is the Hex at work, between one era and the next: a thin line of scarlet running out over
            // the ground and everything on it, glittering texel by texel
            if (!sky) {
                float edge = exp(-ahead * ahead / 0.9);
                float glitter = hash12(cell.xy + cell.z * 61.0 + floor(time * 14.0) * vec2(5.0, 9.0));
                front = vec3(1.0, 0.16, 0.24) * edge * (0.06 + 0.55 * step(0.91, glitter));
            }
        } else {
            inEra = eraLook(scene, insideEra, uv, screen, time);
        }
        color = mix(color, inEra + front, insideAmount * (1.0 - throughTear));
    }
    // changing era: the picture drops into static for a moment, like a set changing channels
    float channel = around >= 0 ? Styles[around].w * insideAmount : 0.0;
    if (channel > 0.0) {
        color = mix(color, channelStatic(uv, pixel, time), channel * 0.9);
    }
    // the homes fallen Hexes have left standing, or Hexes drawn in past them, wherever they are seen from: each in its
    // own eras, whatever era the Hex still standing around it is in
    if (!hand && dist < 1.0e8) {
        for (int i = 0; i < 2; i++) {
            float amount = RemnantLow[i].w;
            if (amount <= 0.0 || any(lessThan(position, RemnantLow[i].xyz)) || any(greaterThan(position, RemnantHigh[i].xyz))) {
                continue;
            }
            vec3 cell = texelCell(position, dir, normal, dist * pixelAngle, pixel, false);
            color = remnantLook(scene, position - RemnantLow[i].xyz, RemnantHigh[i].xyz - RemnantLow[i].xyz, cell, uv, pixel, screen, time, amount,
                    RemnantStyle[i]);
        }
    }
    color = mix(color, wall.rgb, wall.a);

    if (crossing > 0.0) {
        // standing in the wall itself, the picture breaks up into its spectrum and its snow
        color = mix(color, prism(uv, 0.6 + crossing, time), crossing * 0.55);
        color = mix(color, snow(pixel, time), crossing * 0.4);
    }
    if (coming) {
        color = crossingLook(color, uv, texCoord, pixel, p, time, screen, Crossing.z, Crossing.w);
    }
    color = rewindLook(color, uv, texCoord, pixel, insideEra, rewind, Rewind.y, Rewind.z, time, screen, Crossing.z, seam);
    if (Rewind.w > 0.0) {
        color = unwatchedLook(color, uv, pixel, time, Rewind.w * insideAmount);
    }

    float television = Params.w;
    if (television > 0.0) {
        // coming in, the set's screen closes in around the picture as it is painted; going out, it opens away
        float framed = !coming ? insideAmount : Crossing.y > 0.5 ? smoothstep(0.5, 0.95, p) : 1.0 - smoothstep(0.42, 0.9, p);
        float roundness = insideEra <= 3 ? 0.055 : 0.0;
        color *= televisionMask(texCoord, screen, television * framed, roundness);
    }
    fragColor = vec4(color * tube, 1.0);
}
