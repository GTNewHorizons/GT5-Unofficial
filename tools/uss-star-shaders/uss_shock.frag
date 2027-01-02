#version 120

// The supernova shock front is an equatorial blast ring.
//
// A thin bright leading edge has Rayleigh-Taylor-like fingers. A filamentary glowing wake is behind the front.
//
// The front color is blue-white, then the class color, and then a dim ember red as age increases.
uniform float u_Time;
uniform vec3 u_Color;
uniform float u_Alpha;
uniform float u_Age;
uniform float u_Seed;
uniform float u_Extent;

varying vec2 v_UV;

//#include uss_noise

void main() {
    float len = length(v_UV);
    if (len >= 1.0) discard;
    float r = len * u_Extent; // The nominal shock radius is at 1.0.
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

    gl_FragColor = vec4(uss_tonemap(col * u_Alpha, 1.8), 1.0);
}
