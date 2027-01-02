#version 120

// The billboard triangle has local plane coordinates in a_Position with x, y, and z = 0.
//
// The triangle is equilateral with circumradius 1 and apex up.
//
// u_Right and u_Up are the camera's right and up axes. The billboard orientation is camera-facing.
attribute vec3 a_Position;

uniform vec3 u_Center;
uniform vec3 u_Right;
uniform vec3 u_Up;
uniform float u_Scale;

uniform mat4 u_ModelMatrix;

void main() {
    vec3 world = u_Center + (u_Right * a_Position.x + u_Up * a_Position.y) * u_Scale;
    gl_Position = gl_ModelViewProjectionMatrix * u_ModelMatrix * vec4(world, 1.0);
}