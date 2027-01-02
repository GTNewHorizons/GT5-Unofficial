#version 120

// The supernova shock front is one flat quad with a_Position.xy in [-1, 1].
//
// The quad is in the star's equatorial XZ plane.
//
// The model matrix scales the quad to the front's extent around the star centre.
attribute vec3 a_Position;

uniform mat4 u_ModelMatrix;

varying vec2 v_UV;

void main() {
    v_UV = a_Position.xy;
    gl_Position = gl_ModelViewProjectionMatrix * u_ModelMatrix * vec4(a_Position.x, 0.0, a_Position.y, 1.0);
}
