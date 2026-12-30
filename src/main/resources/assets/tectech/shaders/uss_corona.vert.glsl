#version 120

// The corona uses one quad with a_Position.xy in [-1, 1].
//
// u_Center is the silhouette circle's centre. u_Right and u_Up span the plane perpendicular to the camera-to-star ray.
//
// u_Scale is the quad's half size in blocks. The vectors are in the TESR's camera-relative frame.
attribute vec3 a_Position;

uniform vec3 u_Center;
uniform vec3 u_Right;
uniform vec3 u_Up;
uniform float u_Scale;

uniform mat4 u_ModelMatrix;

varying vec2 v_UV;

void main() {
    v_UV = a_Position.xy;
    vec3 world = u_Center + (u_Right * a_Position.x + u_Up * a_Position.y) * u_Scale;
    gl_Position = gl_ModelViewProjectionMatrix * u_ModelMatrix * vec4(world, 1.0);
}
