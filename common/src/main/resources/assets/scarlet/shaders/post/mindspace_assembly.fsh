#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
layout(std140) uniform Assembly {
    vec4 Frame; // buffer size, arrival progress, light intensity
    vec4 Suit;
};
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float hashCell(vec2 cell) {
    vec3 p = fract(cell.xyx * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float luma(vec3 color) {
    return dot(color, vec3(0.26, 0.57, 0.17));
}

float district(vec2 pos) {
    vec2 cell = floor(pos);
    vec2 f = smoothstep(vec2(0.0),vec2(1.0),fract(pos));
    return mix(mix(hashCell(cell),hashCell(cell+vec2(1,0)),f.x),
               mix(hashCell(cell+vec2(0,1)),hashCell(cell+vec2(1,1)),f.x), f.y);
}

void main() {
    float t = Frame.z;
    vec2 uv = texCoord;
    vec2 grid = vec2(256.0 * Frame.x/Frame.y, 256.0);
    vec2 p = floor(uv * grid);
    vec2 tile = floor(p / vec2(12.0, 7.0));
    float seed = hashCell(tile);
    float row = hashCell(vec2(0.0, tile.y));
    float settle = smoothstep(0.08, 0.62, t + 0.18*seed);

    // Each band travels out of the tunnel on a slightly different plane. Its fragments
    // keep their destination colors as they slide into their final screen positions.
    vec2 drift = vec2((row - 0.5)*0.13, (seed - 0.5)*0.055);
    vec2 source = clamp((uv-0.5)*(1.0 + (1.0-settle)*(0.4+0.32*row))
                        + 0.5 + (1.0-settle)*drift, 0.0, 1.0);
    vec2 stepUV = 1.0/grid;
    vec2 sampleUV = (floor(source*grid) + 0.5)*stepUV;
    vec3 sampleColor = texture(InSampler, sampleUV).rgb;
    vec3 right = texture(InSampler, sampleUV + vec2(stepUV.x*1.5,0.0)).rgb;
    vec3 above = texture(InSampler, sampleUV + vec2(0.0,stepUV.y*1.5)).rgb;
    float contours = smoothstep(0.10,0.77,length(sampleColor-right) + length(sampleColor-above));
    float light = luma(sampleColor);
    vec3 signal = mix(vec3(0.045,0.57,0.86), Suit.rgb, 0.27);
    vec3 metal = mix(vec3(0.025,0.23,0.43), sampleColor*0.36, 0.25);
    vec3 scaffold = mix(vec3(0.009,0.032,0.065), metal, light);

    // Draw the building, trees and clouds out of their actual edges. Short pulses
    // on two axes keep the featureless parts of the sky and ground assembling too.
    float rail = mod(p.x, 12.0) < 1.0 ? 1.0 : 0.0;
    float railRun = fract(p.y/72.0 - t*1.65 + hashCell(vec2(tile.x,0.0)));
    float bus = mod(p.y, 7.0) < 1.0 ? 1.0 : 0.0;
    float busRun = fract(p.x/96.0 + row - t*1.24);
    float spark = rail * smoothstep(0.78,0.98,railRun) + bus * smoothstep(0.89,0.99,busRun);
    float strength = mix(0.22, 1.0, smoothstep(0.04,0.37,t));
    // White stone and sunlit window frames gleam warm against the field of blue data.
    float neutral = 1.0 - smoothstep(0.05,0.26,max(sampleColor.r,max(sampleColor.g,sampleColor.b))
                                                     - min(sampleColor.r,min(sampleColor.g,sampleColor.b)));
    vec3 edgeLight = mix(signal,mix(vec3(1.0,0.69,0.32),Suit.rgb,0.17),neutral*smoothstep(0.32,0.75,light));
    // A second, receding copy of the contours converges on the live geometry as its packets settle.
    float apart = 1.0-smoothstep(0.16,0.60,t);
    vec2 echoUV = clamp((uv-0.5)*(1.0+0.12*apart) + 0.5 + vec2(-0.018,0.023)*apart,0.0,1.0);
    float echo = length(texture(InSampler,echoUV).rgb-texture(InSampler,echoUV+stepUV*2.0).rgb);
    scaffold += signal * smoothstep(0.12,0.65,echo)*apart*(0.15+0.25*railRun)*Frame.w;
    scaffold += edgeLight * contours * (0.55 + light*0.57) * strength;
    scaffold += signal * ((rail + bus)*0.032 + spark*(0.23+0.25*seed)) * Frame.w;

    // Light each cell from one contact, then expand its stored color across its face.
    vec2 local = fract(p/vec2(12.0,7.0));
    if (seed > 0.5) local.x = 1.0-local.x;
    float cluster = district(tile/vec2(4.8,3.5));
    float start = 0.26 + cluster*0.27 + seed*0.075 + row*0.035;
    float phase = (t-start)/0.41 - (local.x*0.23 + local.y*0.12);
    float enamel = smoothstep(-0.13,0.73,phase);
    float leading = smoothstep(-0.16,0.0,phase)*(1.0-smoothstep(0.0,0.26,phase));
    vec2 coarseUV = (floor(source*grid/4.0)*4.0 + 2.0)*stepUV;
    vec3 enamelColor = mix(texture(InSampler,coarseUV).rgb, sampleColor, smoothstep(0.38,0.78,t));
    vec3 assembled = mix(scaffold, enamelColor, enamel);
    assembled += leading * (signal*0.22 + edgeLight*contours*0.4) * Frame.w;

    vec3 live = texture(InSampler,uv).rgb;
    fragColor = vec4(mix(assembled,live,smoothstep(0.73,1.0,t)),1.0);
}
