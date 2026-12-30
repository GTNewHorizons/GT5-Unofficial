#version 120

// One textured USS star layer uses a UV sphere scaled and rotated by the model matrix.
//
// v_TexCoord has the legacy texture mapping.
//
// v_Pos is the unit-sphere point used for seam-free warp and view-dependent shading.
attribute vec3 a_Position;
attribute vec2 a_UV;

uniform mat4 u_ModelMatrix;

varying vec2 v_TexCoord;
varying vec3 v_Pos;

void main() {
    v_TexCoord = a_UV;
    v_Pos = a_Position;
    gl_Position = gl_ModelViewProjectionMatrix * u_ModelMatrix * vec4(a_Position, 1.0);
}
