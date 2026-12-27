#version 120

// The gateway opening: a unit quad (x, y in [-1, 1]) spanned over the opening by u_Right / u_Up (half-extent
// vectors) around u_Center, all camera-relative. The fragment stage needs the view ray (the camera sits at the
// origin of this frame) and the position across the opening.
attribute vec3 a_Position;

uniform vec3 u_Center;
uniform vec3 u_Right;
uniform vec3 u_Up;

uniform mat4 u_ModelMatrix;

varying vec3 v_Ray;
varying vec2 v_Uv;

void main() {
    vec3 world = u_Center + u_Right * a_Position.x + u_Up * a_Position.y;
    v_Ray = world;
    v_Uv = a_Position.xy;
    gl_Position = gl_ModelViewProjectionMatrix * u_ModelMatrix * vec4(world, 1.0);
}
