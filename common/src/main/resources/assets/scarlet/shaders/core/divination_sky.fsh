#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

float hashCell(vec2 p) {
    vec3 h = fract(p.xyx * vec3(.1031, .1030, .0973));
    h += dot(h, h.yzx + 33.33);
    return fract((h.x + h.y) * h.z);
}

float noiseAt(vec2 p) {
    vec2 cell = floor(p);
    vec2 f = smoothstep(vec2(0), vec2(1), fract(p));
    return mix(mix(hashCell(cell), hashCell(cell + vec2(1,0)), f.x),
               mix(hashCell(cell + vec2(0,1)), hashCell(cell + 1.0), f.x), f.y);
}

void main() {
    int face = int(round(vertexColor.r * 255.0));
    vec3 ray = vec3(face < 3 ? 1.0 : -1.0, texCoord0);
    if (face % 3 == 1) ray = ray.zxy;
    if (face % 3 == 2) ray = ray.yzx;
    ray = normalize(ray);

    // A low cloud deck in perspective bunches up into narrower bands near the horizon.
    vec2 p = ray.xz / (.20 + max(0.0, ray.y)) * vec2(2.4, 3.7);
    p += vec2(1.4, -1.1) * noiseAt(p * .54 + 7.0);
    float cloud = .50 * noiseAt(p) + .29 * noiseAt(p * 2.13 + 3.4)
                + .14 * noiseAt(p * 4.31 - 8.1) + .07 * noiseAt(p * 8.79 + 5.3);
    float light = smoothstep(.30, .76, cloud);
    float sunward = smoothstep(-.1, .92, dot(ray, normalize(vec3(-.35, .17, .92))));
    float gold = exp(-abs(ray.y - .19) * 2.4) * (.47 + .53 * sunward);
    vec3 shadow = vec3(.136, .143, .099);
    vec3 bright = mix(vec3(.48, .45, .28), vec3(.77, .65, .33), gold);
    vec3 sky = mix(shadow, bright, light * (.74 + .26 * gold));

    float a = atan(ray.x, ray.z);
    float ridge = .032 + .022 * sin(a * 8.0) + .012 * sin(a * 17.0) + .004 * sin(a * 61.0);
    sky = mix(vec3(.23, .225, .155), sky, smoothstep(ridge - .005, ridge + .004, ray.y));
    vec3 night = vec3(sky.r * .16, sky.g * .14, sky.b * .85 + .045);
    float valleyLight = max(vertexColor.g, .82 * smoothstep(.03, .87, ray.z));
    fragColor = vec4(mix(night, sky, valleyLight), 1.0);
}
