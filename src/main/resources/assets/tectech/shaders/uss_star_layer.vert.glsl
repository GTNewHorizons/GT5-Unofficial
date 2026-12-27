#version 120

// One textured USS star layer: the UV sphere scaled + rotated by the model matrix (the legacy layer transform).
// v_TexCoord keeps the legacy texture mapping; v_Pos (the unit-sphere point) drives the seam-free warp and the
// view-dependent shading.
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
