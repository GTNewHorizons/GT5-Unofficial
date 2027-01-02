"""Expand the USS star shader templates into the repo's GLSL 120 + 330 core variants."""

import pathlib
import re
import sys


src = pathlib.Path(__file__).parent
out = pathlib.Path(sys.argv[1])
noise = (src / 'uss_noise.glsl').read_text(encoding='utf-8').rstrip('\n')

# (output name, vertex template, fragment template)
programs = [
    ('uss_star', 'uss_star.vert', 'uss_star.frag'),
    ('uss_corona', 'uss_corona.vert', 'uss_corona.frag'),
    ('uss_shock', 'uss_shock.vert', 'uss_shock.frag'),
    ('uss_bubble', 'uss_star.vert', 'uss_bubble.frag'),
    ('uss_star_layer', 'uss_star_layer.vert', 'uss_star_layer.frag'),
]


def expand(text: str) -> str:
    return text.replace('//#include uss_noise', noise)


def coreVert(text: str) -> str:
    text = text.replace('#version 120', '#version 330 core', 1)
    text = re.sub(r'^attribute ', 'in ', text, flags=re.M)
    text = re.sub(r'^varying ', 'out ', text, flags=re.M)
    text = text.replace('uniform mat4 u_ModelMatrix;', 'uniform mat4 u_MVP;')
    text = text.replace('gl_ModelViewProjectionMatrix * u_ModelMatrix', 'u_MVP')
    assert 'u_ModelMatrix' not in text and 'gl_ModelViewProjectionMatrix' not in text
    return text


def coreFrag(text: str) -> str:
    text = text.replace('#version 120', '#version 330 core', 1)
    text = re.sub(r'^varying ', 'in ', text, flags=re.M)
    # The output declaration goes right before the first function (after every global declaration).
    text = text.replace('\nfloat uss_hash', '\nlayout(location = 0) out vec4 fragColor;\n\nfloat uss_hash', 1)
    text = text.replace('gl_FragColor', 'fragColor')
    text = text.replace('texture2D(', 'texture(')
    assert 'layout(location = 0)' in text
    return text


for name, vert, frag in programs:
    v = (src / vert).read_text(encoding='utf-8')
    f = expand((src / frag).read_text(encoding='utf-8'))
    for path, body in (
        (out / f'{name}.vert.glsl', v),
        (out / f'{name}.frag.glsl', f),
        (out / f'{name}.vert.330.glsl', coreVert(v)),
        (out / f'{name}.frag.330.glsl', coreFrag(f)),
    ):
        path.write_bytes(body.replace('\r\n', '\n').encode('utf-8'))
        print('wrote', path.name)
