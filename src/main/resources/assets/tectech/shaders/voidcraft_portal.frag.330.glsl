#version 330 core

// A window into the system. The view ray through each fragment is expressed in the opening's own frame (across,
// up, in) and projected onto planes far behind the opening, so the starfield and the star shift with real parallax
// as the player moves: the opening behaves like a hole into deep space, not a painted picture.
//
//   u_In        unit vector into the opening (toward the Eye of Harmony)
//   u_Right/Up  half-extent vectors of the opening (their directions span it)
//   u_Star      the system's star colour (rgb) and presence (a = 0: no star, the window shows empty space)
//   u_Time      seconds (twinkle, nebula drift)
//   u_Seed      per-gateway value in [0, 1)

in vec3 v_Ray;
in vec2 v_Uv;

uniform vec3 u_Right;
uniform vec3 u_Up;
uniform vec3 u_In;
uniform vec4 u_Star;
uniform float u_Time;
uniform float u_Seed;

layout(location = 0) out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 4; i++) {
        v += amp * noise(p);
        p = p * 2.03 + vec2(17.1, 9.2);
        amp *= 0.5;
    }
    return v;
}

// One layer of stars on a plane: cells of the projected coordinate, at most one star per cell.
vec3 starLayer(vec2 p, float density, float seed) {
    vec2 cell = floor(p * density);
    vec2 local = fract(p * density) - 0.5;
    float h = hash(cell + seed);
    if (h < 0.86) {
        return vec3(0.0);
    }
    vec2 offset = vec2(hash(cell + seed + 3.1), hash(cell + seed + 7.7)) - 0.5;
    float d = length(local - offset * 0.7);
    float size = mix(0.035, 0.09, hash(cell + seed + 1.3));
    float twinkle = 0.75 + 0.25 * sin(u_Time * (1.5 + 3.0 * h) + h * 40.0);
    float core = smoothstep(size, 0.0, d) * twinkle;
    vec3 tint = mix(vec3(0.75, 0.85, 1.0), vec3(1.0, 0.9, 0.75), hash(cell + seed + 5.5));
    return tint * core;
}

void main() {
    vec3 ray = normalize(v_Ray);
    vec3 right = normalize(u_Right);
    vec3 up = normalize(u_Up);
    vec3 dir = vec3(dot(ray, right), dot(ray, up), abs(dot(ray, u_In)));
    // The projected coordinate on a plane at unit depth behind the opening (grazing rays are clamped).
    vec2 p = dir.xy / max(dir.z, 0.08);

    // Deep space: a dark blue-black that brightens slightly toward the star.
    vec3 starRgb = u_Star.rgb;
    float present = u_Star.a;
    float r = length(p);
    vec3 col = mix(vec3(0.004, 0.006, 0.018), vec3(0.012, 0.016, 0.04), exp(-r * 0.6));

    // Nebula wisps tinted by the star, drifting slowly (the far plane: least parallax).
    float neb = fbm(p * 0.9 + vec2(u_Seed * 31.0, u_Time * 0.01));
    neb = smoothstep(0.45, 0.95, neb);
    vec3 nebTint = mix(vec3(0.20, 0.10, 0.45), starRgb, 0.55 * present);
    col += nebTint * neb * 0.22;

    // Three star layers at different depths: nearer layers move more as the player moves.
    col += starLayer(p * 0.35, 9.0, 11.0) * 0.55;
    col += starLayer(p * 0.6, 7.0, 23.0) * 0.8;
    col += starLayer(p * 1.0, 5.0, 37.0);

    // The system's star, far inside straight through the opening: a white core, a coloured halo, a wide glow.
    if (present > 0.0) {
        float core = exp(-pow(r / 0.045, 2.0));
        float halo = exp(-pow(r / 0.16, 2.0));
        float glow = exp(-r * 2.2);
        float flicker = 0.92 + 0.08 * sin(u_Time * 2.3 + u_Seed * 10.0);
        col += vec3(1.0) * core * 1.4;
        col += starRgb * halo * 0.9 * flicker;
        col += starRgb * glow * 0.18;
    }

    // The opening's rim: darker toward the frame (depth), with a thin shimmering energy edge.
    float edge = max(abs(v_Uv.x), abs(v_Uv.y));
    col *= mix(1.0, 0.45, smoothstep(0.7, 1.0, edge));
    vec3 rimTint = mix(vec3(0.35, 0.65, 1.0), starRgb, 0.5 * present);
    float shimmer = 0.6 + 0.4 * sin(u_Time * 3.0 + (v_Uv.x + v_Uv.y) * 6.0 + u_Seed * 20.0);
    col += rimTint * smoothstep(0.9, 1.0, edge) * 0.55 * shimmer;

    fragColor = vec4(col, 1.0);
}
