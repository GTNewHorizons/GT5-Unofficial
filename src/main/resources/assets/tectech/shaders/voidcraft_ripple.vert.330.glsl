#version 330 core

// The billboard triangle has local plane coordinates in a_Position with x, y, and z = 0.
//
// The triangle is equilateral with circumradius 1 and apex up.
//
// u_Right and u_Up are the camera's right and up axes. The billboard orientation is camera-facing.
in vec3 a_Position;

uniform vec3 u_Center;
uniform vec3 u_Right;
uniform vec3 u_Up;
uniform float u_Scale;

uniform mat4 u_MVP;

void main() {
    vec3 world = u_Center + (u_Right * a_Position.x + u_Up * a_Position.y) * u_Scale;
    gl_Position = u_MVP * vec4(world, 1.0);
}