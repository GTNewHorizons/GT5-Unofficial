#version 120

// The faint spherical part of the blast: a Fresnel rim (bright where the shell is seen edge-on, transparent
// where it is seen face-on) broken up by noise, so the expanding ejecta read as a gas bubble, not a solid ball.
uniform vec3 u_Color;
uniform float u_Alpha;
uniform float u_Age;
uniform float u_Seed;
uniform vec3 u_CameraLocal;

varying vec3 v_Pos;

//#include uss_noise

void main() {
    vec3 n = normalize(v_Pos);
    vec3 v = normalize(u_CameraLocal - v_Pos);
    float rim = pow(1.0 - abs(dot(n, v)), 4.0);
    float breakup = smoothstep(0.45, 0.8, uss_fbm(n * 4.0 + vec3(u_Seed)));
    vec3 tint = mix(vec3(0.85, 0.92, 1.0), u_Color, smoothstep(0.0, 0.5, u_Age));
    gl_FragColor = vec4(uss_tonemap(tint * rim * (0.1 + 1.1 * breakup) * u_Alpha, 1.5), 1.0);
}
