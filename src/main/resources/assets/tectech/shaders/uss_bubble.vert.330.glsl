#version 330 core

// The USS star body: the shared unit sphere, scaled by the model matrix to the star's radius. The fragment
// shader works in the sphere's object space (v_Pos = the unit-sphere point = the surface normal).
in vec3 a_Position;

uniform mat4 u_MVP;

out vec3 v_Pos;

void main() {
    v_Pos = a_Position;
    gl_Position = u_MVP * vec4(a_Position, 1.0);
}
