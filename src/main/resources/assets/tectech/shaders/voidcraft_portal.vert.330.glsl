#version 330 core

// The gateway opening is a unit quad with x and y in [-1, 1].
//
// u_Right and u_Up are half-extent vectors around u_Center. The vectors are camera-relative.
//
// The fragment stage uses the view ray and the position across the opening.
//
// The camera sits at the origin of this frame.
in vec3 a_Position;

uniform vec3 u_Center;
uniform vec3 u_Right;
uniform vec3 u_Up;

uniform mat4 u_MVP;

out vec3 v_Ray;
out vec2 v_Uv;

void main() {
    vec3 world = u_Center + u_Right * a_Position.x + u_Up * a_Position.y;
    v_Ray = world;
    v_Uv = a_Position.xy;
    gl_Position = u_MVP * vec4(world, 1.0);
}
