#version 330 core

// The faint spherical part of the blast: a Fresnel rim (bright where the shell is seen edge-on, transparent
// where it is seen face-on) broken up by noise, so the expanding ejecta read as a gas bubble, not a solid ball.
uniform vec3 u_Color;
uniform float u_Alpha;
uniform float u_Age;
uniform float u_Seed;
uniform vec3 u_CameraLocal;

in vec3 v_Pos;

// --- uss_noise: hash-based 3D value noise + 4-octave fBm (shared by the USS star shaders) ---
// Inputs stay small (unit-sphere positions x a few, bounded Lissajous drifts), so the float hash keeps its
// precision for the whole session - no unbounded time term ever reaches it.
layout(location = 0) out vec4 fragColor;

float uss_hash(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float uss_noise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    vec3 u = f * f * (3.0 - 2.0 * f);
    float n000 = uss_hash(i);
    float n100 = uss_hash(i + vec3(1.0, 0.0, 0.0));
    float n010 = uss_hash(i + vec3(0.0, 1.0, 0.0));
    float n110 = uss_hash(i + vec3(1.0, 1.0, 0.0));
    float n001 = uss_hash(i + vec3(0.0, 0.0, 1.0));
    float n101 = uss_hash(i + vec3(1.0, 0.0, 1.0));
    float n011 = uss_hash(i + vec3(0.0, 1.0, 1.0));
    float n111 = uss_hash(i + vec3(1.0, 1.0, 1.0));
    return mix(
        mix(mix(n000, n100, u.x), mix(n010, n110, u.x), u.y),
        mix(mix(n001, n101, u.x), mix(n011, n111, u.x), u.y),
        u.z);
}

float uss_fbm(vec3 p) {
    float sum = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 4; i++) {
        sum += amp * uss_noise(p);
        p = p * 2.03 + vec3(1.7, 9.2, 3.1);
        amp *= 0.5;
    }
    return sum / 0.9375;
}

// Soft exposure curve: overdriven light rolls off toward white instead of clipping to a flat blob.
vec3 uss_tonemap(vec3 c, float exposure) {
    return vec3(1.0) - exp(-c * exposure);
}
// --- end uss_noise ---

void main() {
    vec3 n = normalize(v_Pos);
    vec3 v = normalize(u_CameraLocal - v_Pos);
    float rim = pow(1.0 - abs(dot(n, v)), 4.0);
    float breakup = smoothstep(0.45, 0.8, uss_fbm(n * 4.0 + vec3(u_Seed)));
    vec3 tint = mix(vec3(0.85, 0.92, 1.0), u_Color, smoothstep(0.0, 0.5, u_Age));
    fragColor = vec4(uss_tonemap(tint * rim * (0.1 + 1.1 * breakup) * u_Alpha, 1.5), 1.0);
}
