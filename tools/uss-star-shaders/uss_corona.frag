#version 120

// The corona: soft additive glow beyond the star's limb, with outward-streaming noise streamers. Halo stars
// instead get a thin bright ring hugging the silhouette. The star body's depth hides the quad inside the disc.
uniform float u_Time;
uniform vec3 u_CoreColor;
uniform vec3 u_ShellColor;
uniform float u_Inner;
uniform float u_Intensity;
uniform float u_Halo;

varying vec2 v_UV;

//#include uss_noise

void main() {
    float r = length(v_UV);
    if (r >= 1.0) discard;
    float rn = r / u_Inner; // 1.0 at the star's limb
    if (rn < 0.9) discard;
    float d = max(rn - 1.0, 0.0);
    vec2 dir = v_UV / max(r, 0.0001);

    // Outward-streaming streamers without an unbounded time term: two copies of the noise slide outward on
    // phases half a cycle apart and cross-fade, so each one is invisible while it wraps around.
    float ph = fract(u_Time * 0.002);
    float ph2 = fract(ph + 0.5);
    float w = abs(1.0 - 2.0 * ph);
    float s1 = uss_noise(vec3(dir * 3.0, d * 1.5 - ph * 2.0)) * 0.6 + uss_noise(vec3(dir * 9.0, d * 3.0 - ph * 4.0)) * 0.4;
    float s2 = uss_noise(vec3(dir * 3.0 + 17.0, d * 1.5 - ph2 * 2.0)) * 0.6
        + uss_noise(vec3(dir * 9.0 + 17.0, d * 3.0 - ph2 * 4.0)) * 0.4;
    float streak = mix(s1, s2, w);
    float glow = exp(-d * 4.0) * (0.55 + 0.6 * streak) + exp(-d * 1.2) * 0.18;

    float ring = exp(-pow((rn - 1.04) * 14.0, 2.0));
    glow = mix(glow, glow * 0.35 + ring * 1.6, u_Halo);
    glow *= 1.0 - smoothstep(0.7, 1.0, r);

    vec3 tint = mix(mix(u_CoreColor, u_ShellColor, 0.5), u_ShellColor, max(smoothstep(0.0, 1.0, d), u_Halo));
    gl_FragColor = vec4(uss_tonemap(tint * glow * u_Intensity, 1.5), 1.0);
}
