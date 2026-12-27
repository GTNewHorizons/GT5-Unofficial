#version 330 core

// One textured USS star layer: the UV sphere scaled + rotated by the model matrix (the legacy layer transform).
// v_TexCoord keeps the legacy texture mapping; v_Pos (the unit-sphere point) drives the seam-free warp and the
// view-dependent shading.
in vec3 a_Position;
in vec2 a_UV;

uniform mat4 u_MVP;

out vec2 v_TexCoord;
out vec3 v_Pos;

void main() {
    v_TexCoord = a_UV;
    v_Pos = a_Position;
    gl_Position = u_MVP * vec4(a_Position, 1.0);
}
