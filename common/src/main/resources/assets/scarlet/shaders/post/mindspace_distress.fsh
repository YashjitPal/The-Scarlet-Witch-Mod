#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D InSampler;
layout(std140) uniform Assembly { vec4 Frame; vec4 Suit; };
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float noise(vec2 cell) {
    vec3 n = fract(cell.xyx * vec3(.1031,.11369,.13787));
    n += dot(n,n.yzx + 19.19);
    return fract((n.x+n.y)*n.z);
}

void main() {
    vec2 uv = texCoord;
    float t = Frame.z, strength = Suit.a;
    float row = floor(uv.y*46.);
    float frame = floor(t*.43);
    float band = noise(vec2(row,frame));
    float sweep = exp(-12.*abs(uv.y-fract(t*.021)));
    float tear = smoothstep(.72,.95,band) * (.44+sweep);
    float shift = floor((band-.74)*tear*Frame.x*.085*strength*Frame.w)/Frame.x;
    vec2 sampleUV = clamp(uv+vec2(shift,0.),0.,1.);
    vec3 c = texture(InSampler,sampleUV).rgb;
    c.b = mix(c.b,texture(InSampler,clamp(sampleUV+vec2(3.*tear/Frame.x,0.),0.,1.)).b,strength*Frame.w);
    float packets = step(.81,noise(vec2(floor(uv.x*72.),row+frame*37.)));
    float trace = step(.92,fract(uv.y*46.))*packets*tear;
    float dusk = smoothstep(0.,8.,t)*smoothstep(0.,.42,strength);
    float lamp = smoothstep(.58,.94,max(c.r,max(c.g,c.b)))*smoothstep(.03,.24,c.r-c.b);
    vec3 shadow = c*vec3(.24,.38,.43);
    c = mix(c,shadow,dusk*(1.-.73*lamp));
    fragColor = vec4(c+Suit.rgb*(trace*.50+sweep*.014)*strength*Frame.w,1.);
}
