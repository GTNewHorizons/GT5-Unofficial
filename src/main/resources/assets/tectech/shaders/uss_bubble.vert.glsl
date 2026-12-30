#version 120

// The USS star body is the shared unit sphere. The model matrix scales the sphere to the star's radius.
//
// The fragment shader works in the sphere's object space. v_Pos is the unit-sphere point and the surface normal.
attribute vec3 a_Position;

uniform mat4 u_ModelMatrix;

varying vec3 v_Pos;

void main() {
    v_Pos = a_Position;
    gl_Position = gl_ModelViewProjectionMatrix * u_ModelMatrix * vec4(a_Position, 1.0);
}
