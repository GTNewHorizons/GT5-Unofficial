#version 120

// The USS star surface for ordinary stars uses the high-resolution main texture and class core tint.
//
// The class core tint has the legacy look.
//
// A slow "boiling" warp is applied to the texture lookup with bounded 3D noise on the sphere.
//
// Limb darkening is multiplicative. The limb color shift is toward the class shell color.
//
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

    // The warp field uses bounded Lissajous drifts. The noise input has bounded values.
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
