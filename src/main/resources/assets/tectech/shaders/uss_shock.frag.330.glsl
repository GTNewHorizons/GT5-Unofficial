#version 330 core

// The supernova shock front as an equatorial blast ring: a thin, bright leading edge broken into
// Rayleigh-Taylor-like fingers, a filamentary glowing wake behind it, and a color that cools as the front
// travels (blue-white -> the class color -> a dim ember red).
uniform float u_Time;
uniform vec3 u_Color;
uniform float u_Alpha;
uniform float u_Age;
uniform float u_Seed;
uniform float u_Extent;

in vec2 v_UV;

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
    float len = length(v_UV);
    if (len >= 1.0) discard;
    float r = len * u_Extent; // 1.0 = the nominal shock radius
    vec2 dir = v_UV / max(len, 0.0001);

    float fingers = uss_fbm(vec3(dir * 5.0, u_Seed));
    float edge = 1.0 - 0.10 * fingers - 0.03 * uss_noise(vec3(dir * 23.0, u_Seed + 4.0));
    float front = exp(-pow((r - edge) / 0.02, 2.0)) + exp(-pow((r - edge) / 0.07, 2.0)) * 0.35;

    float inside = 1.0 - smoothstep(edge - 0.01, edge, r);
    float fil = uss_fbm(vec3(v_UV * u_Extent * 7.0, u_Seed + fract(u_Time * 0.0005) * 6.0));
    float wake = inside * exp(-(edge - r) * 4.0) * (0.2 + 0.8 * smoothstep(0.4, 0.75, fil)) * 0.9;

    vec3 hot = vec3(0.85, 0.92, 1.0);
    vec3 ember = u_Color * vec3(1.0, 0.55, 0.4);
    vec3 frontCol = mix(mix(hot, u_Color, smoothstep(0.0, 0.45, u_Age)), ember, smoothstep(0.55, 1.0, u_Age));
    vec3 wakeCol = mix(mix(u_Color, hot, 0.35 * (1.0 - u_Age)), ember, u_Age);
    vec3 col = frontCol * front * 1.6 + wakeCol * wake;

    fragColor = vec4(uss_tonemap(col * u_Alpha, 1.8), 1.0);
}
