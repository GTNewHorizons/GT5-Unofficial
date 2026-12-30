#version 330 core

// The supernova shock front is one flat quad with a_Position.xy in [-1, 1].
//
// The quad is in the star's equatorial XZ plane.
//
// The model matrix scales the quad to the front's extent around the star centre.
in vec3 a_Position;

uniform mat4 u_MVP;

out vec2 v_UV;

void main() {
    v_UV = a_Position.xy;
    gl_Position = u_MVP * vec4(a_Position.x, 0.0, a_Position.y, 1.0);
}
