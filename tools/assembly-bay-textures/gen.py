"""Draw the Assembly Bay Casing textures (16x16 pixel art) without any image library.

Usage (from the repository root):
    python tools/assembly-bay-textures/gen.py src/main/resources/assets/gregtech/textures/blocks/iconsets

Palette: white hull, black frame, light-blue light. The light strip is a 4-frame animated "breathing" strip.
"""

import struct
import sys
import zlib
from pathlib import Path


Pixel = tuple[int, int, int, int]
Image = list[list[Pixel]]

OUT = Path(sys.argv[1])


def png(path: Path, rows: Image) -> None:
    """rows: list of rows, each a list of (r, g, b, a) tuples."""
    height, width = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px in row for c in px) for row in rows)

    def chunk(tag: bytes, data: bytes) -> bytes:
        body = tag + data
        return struct.pack('>I', len(data)) + body + struct.pack('>I', zlib.crc32(body) & 0xFFFFFFFF)

    data = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
    data += chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b'')
    path.write_bytes(data)
    print('wrote', path.name)


def rgb(h: int, a: int = 255) -> Pixel:
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)


def canvas(fill: int) -> Image:
    return [[rgb(fill) for _ in range(16)] for _ in range(16)]


def rect(
    img: Image,
    x0: int,
    y0: int,
    x1: int,
    y1: int,
    color: int,
) -> None:
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            img[y][x] = rgb(color)


def outline(
    img: Image,
    x0: int,
    y0: int,
    x1: int,
    y1: int,
    color: int,
) -> None:
    for x in range(x0, x1 + 1):
        img[y0][x] = img[y1][x] = rgb(color)
    for y in range(y0, y1 + 1):
        img[y][x0] = img[y][x1] = rgb(color)


def bevel(img: Image, light: int, dark: int) -> None:
    """A 1px bevel: light top/left, dark bottom/right."""
    for i in range(16):
        img[0][i] = img[i][0] = rgb(light)
        img[15][i] = img[i][15] = rgb(dark)


# white hull plating has a soft panel and bevel. The plating also has a recessed seam and four rivet heads
hull = canvas(0xE9EEF2)
bevel(hull, 0xFBFDFE, 0xB9C3CC)
rect(hull, 2, 2, 13, 13, 0xE3E9EE)
outline(hull, 2, 2, 13, 13, 0xD3DBE2)
for x in range(3, 13):
    hull[8][x] = rgb(0xCDD5DC)
    hull[9][x] = rgb(0xF4F7F9)
for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
    hull[y][x] = rgb(0xAEB8C1)
png(OUT / 'VOIDCRAFT_BAY_HULL.png', hull)

# --- deck plating: light grey 4x4 tiles with grooves and anti-slip dots ---
deck = canvas(0xD5DCE2)
bevel(deck, 0xE6EBEF, 0xA9B3BC)
for i in range(1, 15):
    deck[7][i] = deck[i][7] = rgb(0xB3BCC4)
    deck[8][i] = deck[i][8] = rgb(0xE4E9ED)
for x, y in ((3, 3), (11, 3), (3, 11), (11, 11), (4, 4), (12, 4), (4, 12), (12, 12)):
    deck[y][x] = rgb(0xC3CBD2)
png(OUT / 'VOIDCRAFT_BAY_DECK.png', deck)

# --- black frame: near-black beam, inner bevel, a recessed channel with light-blue corner ticks ---
frame = canvas(0x181B20)
bevel(frame, 0x2B3038, 0x0B0D10)
outline(frame, 3, 3, 12, 12, 0x101317)
rect(frame, 4, 4, 11, 11, 0x1D2128)
for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
    frame[y][x] = rgb(0x4FC6F2)
for x, y in ((4, 3), (3, 4), (11, 3), (12, 4), (3, 11), (4, 12), (12, 11), (11, 12)):
    frame[y][x] = rgb(0x2C7FA3)
png(OUT / 'VOIDCRAFT_BAY_FRAME.png', frame)


# the light strip has a glowing light-blue tube in a white housing and four breathing frames
def lightFrame(level: int) -> Image:
    img = canvas(0xE9EEF2)
    bevel(img, 0xFBFDFE, 0xB9C3CC)
    rect(img, 1, 4, 14, 11, 0x9CA8B2)  # the housing has a recess
    glow = [0x3AA9DB, 0x5CC5F0, 0x8FDDFB, 0xC6F0FF]
    core = [0xBDEEFF, 0xD7F5FF, 0xEDFBFF, 0xFFFFFF]
    rows = [glow[max(0, level - 1)], glow[level], core[level], core[level], glow[level], glow[max(0, level - 1)]]
    for i, c in enumerate(rows):
        rect(img, 2, 5 + i, 13, 5 + i, c)
    return img


frames = [lightFrame(level) for level in (1, 2, 3, 2)]
png(OUT / 'VOIDCRAFT_BAY_LIGHT.png', [row for f in frames for row in f])
(OUT / 'VOIDCRAFT_BAY_LIGHT.png.mcmeta').write_bytes(b'{\n  "animation": {\n    "frametime": 10\n  }\n}\n')
print('wrote VOIDCRAFT_BAY_LIGHT.png.mcmeta')

# --- hologram projector (top face): black housing with a light-blue emitter lens ---
proj = canvas(0x181B20)
bevel(proj, 0x2B3038, 0x0B0D10)
for y in range(16):
    for x in range(16):
        d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
        if d <= 1.6:
            proj[y][x] = rgb(0xFFFFFF)
        elif d <= 3.0:
            proj[y][x] = rgb(0xA8E9FF)
        elif d <= 4.2:
            proj[y][x] = rgb(0x46BDEB)
        elif d <= 5.4:
            proj[y][x] = rgb(0x0F1215)
        elif d <= 6.4:
            proj[y][x] = rgb(0x2C7FA3)
png(OUT / 'VOIDCRAFT_BAY_PROJECTOR.png', proj)
