#version 120

// The supernova shock front: one flat quad (a_Position.xy in [-1, 1]) laid in the star's equatorial (XZ) plane;
// the model matrix scales it to the front's extent around the star centre.
attribute vec3 a_Position;

uniform mat4 u_ModelMatrix;

varying vec2 v_UV;

void main() {
    v_UV = a_Position.xy;
    gl_Position = gl_ModelViewProjectionMatrix * u_ModelMatrix * vec4(a_Position.x, 0.0, a_Position.y, 1.0);
}
