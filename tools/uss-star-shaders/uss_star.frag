#version 120

// The USS star surface: procedural convection cells + granulation (3D noise on the sphere - no UV seams, no
// pinched poles), sunspots, limb darkening with a limb color shift toward the shell color, an instability
// overdrive (the supernova build-up), a bright event rim for the halo stars, and a soft exposure curve.
uniform float u_Time;
uniform vec3 u_CoreColor;
uniform vec3 u_ShellColor;
uniform float u_Gain;
uniform float u_Activity;
uniform float u_Granule;
uniform float u_Spots;
uniform float u_Halo;
uniform vec3 u_CameraLocal;

varying vec3 v_Pos;

//#include uss_noise

void main() {
    vec3 n = normalize(v_Pos);
    vec3 v = normalize(u_CameraLocal - v_Pos);
    float mu = clamp(dot(n, v), 0.0, 1.0);

    // Bounded Lissajous drifts animate the noise domain (never an unbounded time term in the hash input).
    float t = u_Time * (0.003 + 0.02 * u_Activity);
    vec3 drift = vec3(sin(t * 1.3), cos(t * 0.9), sin(t * 0.7 + 1.0)) * 0.8;
    vec3 swirl = vec3(cos(t * 2.1 + 2.0), sin(t * 1.7), cos(t * 1.1 + 0.5)) * 0.5;

    float cells = uss_fbm(n * u_Granule + drift);
    float gran = uss_noise(n * u_Granule * 4.5 + swirl * 3.0);
    float heat = cells * 0.7 + gran * 0.3;
    heat = clamp(mix(heat, (heat - 0.5) * 2.2 + 0.5, u_Activity), 0.0, 1.0);

    float spot = smoothstep(0.6, 0.7, uss_fbm(n * 1.6 - drift * 0.3)) * u_Spots;
    heat *= 1.0 - 0.75 * spot;

    vec3 col = mix(u_ShellColor, u_CoreColor, smoothstep(0.2, 0.8, heat));
    col = mix(col, vec3(1.0), smoothstep(0.75, 1.0, heat) * 0.3);

    float limb = 0.35 + 0.65 * pow(mu, 0.6);
    col *= limb * (0.7 + 0.7 * heat);
    col = mix(u_ShellColor * limb, col, pow(mu, 0.25));

    float pulse = 1.0 + 0.15 * u_Activity * sin(u_Time * 0.2);
    col *= u_Gain * pulse;

    // Halo stars (near-black cores): the body stays dark and the light lives in a thin rim at the silhouette.
    col = mix(col, u_CoreColor * (0.4 + 0.3 * heat), u_Halo);
    col += u_ShellColor * pow(1.0 - mu, 4.0) * u_Halo * 1.5;

    gl_FragColor = vec4(uss_tonemap(col, 1.7), 1.0);
}
