#version 330 core

// The USS star body is the shared unit sphere. The model matrix scales the sphere to the star's radius.
//
// The fragment shader works in the sphere's object space. v_Pos is the unit-sphere point and the surface normal.
in vec3 a_Position;

uniform mat4 u_MVP;

out vec3 v_Pos;

void main() {
    v_Pos = a_Position;
    gl_Position = u_MVP * vec4(a_Position, 1.0);
}
