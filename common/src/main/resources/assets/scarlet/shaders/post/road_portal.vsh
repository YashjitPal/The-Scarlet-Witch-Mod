#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform Portal {
    mat4 HatchToClip;
};
layout(location = 0) out vec2 planeDepth;

void main() {
    int corner = gl_VertexIndex % 3;
    int edge = (gl_VertexIndex / 3 + corner - 1) % 5;
    float angle = float(edge) * 1.2566370614;
    vec2 point = corner == 0 ? vec2(0.0) : vec2(sin(angle), -cos(angle));
    vec4 clip = HatchToClip * vec4(point.x, 0.0, point.y, 1.0);
    planeDepth = clip.zw;
    // Keep the opening on screen as it passes inside the camera's near plane.
    // The fragment shader supplies the real depth for testing against the lid and rim.
    gl_Position = vec4(clip.xy, 0.5 * clip.w, clip.w);
}
