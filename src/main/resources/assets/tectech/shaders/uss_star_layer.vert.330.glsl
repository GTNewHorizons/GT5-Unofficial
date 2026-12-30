#version 330 core

// One textured USS star layer uses a UV sphere scaled and rotated by the model matrix.
//
// v_TexCoord has the legacy texture mapping.
//
// v_Pos is the unit-sphere point used for seam-free warp and view-dependent shading.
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
