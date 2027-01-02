# USS star shader sources

Templates for the Unstable Solar System star shaders (`uss_star`, `uss_corona`, `uss_shock`, `uss_bubble`).
The shared noise library (`uss_noise.glsl`) is inlined wherever a template contains `//#include uss_noise`, and
each template is emitted as both the GLSL 120 (legacy) and GLSL 330 core (Angelica) variant that
`ShaderRecipe` loads.

Edit the templates here, then regenerate from the repository root:

```
python tools/uss-star-shaders/gen.py src/main/resources/assets/tectech/shaders
```

The `uss_*.glsl` files are generated. Manual edits to the files are not allowed. Run the generation command to recreate the files.
