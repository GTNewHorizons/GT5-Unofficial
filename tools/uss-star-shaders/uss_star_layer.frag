#version 120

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

varying vec2 v_TexCoord;
varying vec3 v_Pos;

//#include uss_noise

void main() {
    vec3 n = normalize(v_Pos);
    vec3 v = normalize(u_CameraLocal - v_Pos);
    float mu = clamp(dot(n, v), 0.0, 1.0);

    // Bounded Lissajous drifts animate the warp field (never an unbounded time term in the noise input).
    float t = u_Time * 0.004;
    vec3 drift = vec3(sin(t * 1.3), cos(t * 0.9), sin(t * 0.7 + 1.0));
    vec2 warp = vec2(uss_noise(n * 3.0 + drift), uss_noise(n * 3.0 + drift.zxy + 7.1)) - 0.5;
    warp += (vec2(uss_noise(n * 7.0 - drift), uss_noise(n * 7.0 - drift.yzx + 3.7)) - 0.5) * 0.5;

    vec4 texel = texture2D(u_Texture, v_TexCoord + warp * u_Flow);
    vec4 color = texel * u_Tint;
    if (color.a < 0.1) discard;

    color.rgb = mix(color.rgb, texel.rgb * u_RimTint, u_RimShift * pow(1.0 - mu, 1.5));
    color.rgb *= mix(1.0, 0.55 + 0.45 * pow(mu, 0.6), u_Limb);

    gl_FragColor = color;
}
