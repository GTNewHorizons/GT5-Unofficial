#version 330 core

// The USS star surface for ordinary stars: the star's high-resolution main texture x the class core tint (the
// legacy look) with
//  * a slow "boiling" warp of the texture lookup (3D noise on the sphere - seam-free, bounded in time),
//  * limb darkening (multiplicative only, so the hues stay as saturated as the legacy layers),
//  * a limb color shift toward the class shell color (the color the legacy outer shells used to add).
// The corona (uss_corona) supplies the glow beyond the rim.
uniform sampler2D u_Texture;
uniform vec4 u_Tint;
uniform vec3 u_RimTint;
uniform float u_Time;
uniform float u_Flow;
uniform float u_Limb;
uniform float u_RimShift;
uniform vec3 u_CameraLocal;

in vec2 v_TexCoord;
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
    float mu = clamp(dot(n, v), 0.0, 1.0);

    // Bounded Lissajous drifts animate the warp field (never an unbounded time term in the noise input).
    float t = u_Time * 0.004;
    vec3 drift = vec3(sin(t * 1.3), cos(t * 0.9), sin(t * 0.7 + 1.0));
    vec2 warp = vec2(uss_noise(n * 3.0 + drift), uss_noise(n * 3.0 + drift.zxy + 7.1)) - 0.5;
    warp += (vec2(uss_noise(n * 7.0 - drift), uss_noise(n * 7.0 - drift.yzx + 3.7)) - 0.5) * 0.5;

    vec4 texel = texture(u_Texture, v_TexCoord + warp * u_Flow);
    vec4 color = texel * u_Tint;
    if (color.a < 0.1) discard;

    color.rgb = mix(color.rgb, texel.rgb * u_RimTint, u_RimShift * pow(1.0 - mu, 1.5));
    color.rgb *= mix(1.0, 0.55 + 0.45 * pow(mu, 0.6), u_Limb);

    fragColor = color;
}
