"""Draw every Voidcraft cover texture and the frame tiers (16x16 pixel art) without any image library.

Usage (from the repository root):
    python tools/voidcraft-tier-textures/gen.py src/main/resources/assets/tectech/textures

The generator writes mounted and in-flight covers into blocks/iconsets and cover items into items/iconsets.
  * VC_COVER_<function>, _MK2, _MK3 - the ten utility covers in all three marks.
  * VC_COVER_<part> - the engine and power ladder (one cover per family).
The generator writes frames into blocks/iconsets only:
  * VC_FRAME / VC_FRAME_2 / VC_FRAME_3 - the three frame tiers (a hollow framebox).

The art rules:
  * Each cover is the outward face of the hardware, seen head-on at block scale: a nozzle is a bell seen from the end, a
    scanner is a dish with its feed, a cargo pod is a container door. No symbols, no side views.
  * One shared plate is bevelled and has corner rivets. The hardware fills the plate edge to edge.
  * The tier reads from the material. Badges are labels.
      Mk I  (UIV) - brushed light steel.
      Mk II (UMV) - gunmetal with bronze fittings.
      Mk III (UXV) - dark composite with glowing seams.
  * Glow only where it is physical: exhaust throats, plasma, charged seams, lenses.
"""

import math
import struct
import sys
import zlib
from collections.abc import Callable
from dataclasses import dataclass
from pathlib import Path


Pixel = tuple[int, int, int, int]
Image = list[list[Pixel]]


def png(path: Path, rows: Image) -> None:
    """rows: 16 rows of 16 (r, g, b, a) tuples."""
    height, width = len(rows), len(rows[0])
    raw = b''.join(b'\x00' + bytes(c for px_ in row for c in px_) for row in rows)

    def chunk(tag: bytes, data: bytes) -> bytes:
        body = tag + data
        return struct.pack('>I', len(data)) + body + struct.pack('>I', zlib.crc32(body) & 0xFFFFFFFF)

    data = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
    data += chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b'')
    path.write_bytes(data)


# ---- drawing primitives ----


def rgb(h: int, a: int = 255) -> Pixel:
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)


CLEAR: Pixel = (0, 0, 0, 0)


def canvas(fill: int | None) -> Image:
    return [[rgb(fill) if fill is not None else CLEAR for _ in range(16)] for _ in range(16)]


def px(
    img: Image,
    x: int,
    y: int,
    color: int,
) -> None:
    if 0 <= x < 16 and 0 <= y < 16:
        img[y][x] = rgb(color)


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
            px(img, x, y, color)


def outline(
    img: Image,
    x0: int,
    y0: int,
    x1: int,
    y1: int,
    color: int,
) -> None:
    for x in range(x0, x1 + 1):
        px(img, x, y0, color)
        px(img, x, y1, color)
    for y in range(y0, y1 + 1):
        px(img, x0, y, color)
        px(img, x1, y, color)


def hline(
    img: Image,
    x0: int,
    x1: int,
    y: int,
    color: int,
) -> None:
    for x in range(x0, x1 + 1):
        px(img, x, y, color)


def vline(
    img: Image,
    x: int,
    y0: int,
    y1: int,
    color: int,
) -> None:
    for y in range(y0, y1 + 1):
        px(img, x, y, color)


def mix(a: int, b: int, t: float) -> int:
    t = max(0.0, min(1.0, t))
    r = int(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t)
    g = int(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t)
    bl = int((a & 255) * (1 - t) + (b & 255) * t)
    return (r << 16) | (g << 8) | bl


def dist(
    x: int,
    y: int,
    cx: float,
    cy: float,
) -> float:
    return math.hypot(x + 0.5 - cx, y + 0.5 - cy)


def disc(
    img: Image,
    cx: float,
    cy: float,
    r: float,
    color: int,
    inner: float = -1.0,
) -> None:
    """Filled disc (or a ring when inner >= 0) centred at (cx, cy) in pixel-edge coordinates."""
    for y in range(16):
        for x in range(16):
            d = dist(x, y, cx, cy)
            if (inner <= d <= r) if inner >= 0 else d <= r:
                px(img, x, y, color)


def radial(
    img: Image,
    cx: float,
    cy: float,
    r0: float,
    r1: float,
    c_in: int,
    c_out: int,
    rmin: float = 0.0,
) -> None:
    """A radial gradient: c_in up to r0, blending to c_out at r1."""
    for y in range(16):
        for x in range(16):
            d = dist(x, y, cx, cy)
            if rmin <= d <= r1:
                t = 0.0 if d <= r0 else (d - r0) / max(0.001, r1 - r0)
                px(img, x, y, mix(c_in, c_out, t))


def ring(
    img: Image,
    cx: float,
    cy: float,
    r_out: float,
    r_in: float,
    color: int,
    lit: int | None = None,
    shade: int | None = None,
) -> None:
    """A turned ring: lit / shade tint the upper-left / lower-right halves."""
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            if r_in <= d <= r_out:
                c = color
                if lit is not None and dx + dy < -1.2:
                    c = lit
                elif shade is not None and dx + dy > 1.2:
                    c = shade
                px(img, x, y, c)


def raised(
    img: Image,
    x0: int,
    y0: int,
    x1: int,
    y1: int,
    fill: int,
    light: int,
    dark: int,
) -> None:
    """A raised panel: lit top-left edge, shaded bottom-right edge."""
    rect(img, x0, y0, x1, y1, fill)
    hline(img, x0, x1, y0, light)
    vline(img, x0, y0, y1, light)
    hline(img, x0, x1, y1, dark)
    vline(img, x1, y0, y1, dark)


def recess(
    img: Image,
    x0: int,
    y0: int,
    x1: int,
    y1: int,
    fill: int,
    light: int,
    dark: int,
) -> None:
    """A recessed pocket has a shaded top-left edge and a lit bottom-right edge."""
    rect(img, x0, y0, x1, y1, fill)
    hline(img, x0, x1, y0, dark)
    vline(img, x0, y0, y1, dark)
    hline(img, x0 + 1, x1, y1, light)
    vline(img, x1, y0 + 1, y1, light)


# ---- the three materials ----


@dataclass(frozen=True)
class Mat:
    base: int
    light: int
    dark: int
    seam: int
    rivet: int
    hw: int
    hw_l: int
    hw_d: int
    deep: int
    fit: int
    fit_l: int
    fit_d: int
    glow: int
    core: int


UtilityDraw = Callable[[Mat, int], Image]
LadderDraw = Callable[[], Image]


MK1 = Mat(  # MK1 has a brushed light steel finish
    base=0x8C93A3,
    light=0xC4CAD6,
    dark=0x565C6A,
    seam=0x6C7282,
    rivet=0xB6BCC8,
    hw=0xA0A6B2,
    hw_l=0xD4D9E2,
    hw_d=0x5A606C,
    deep=0x23252C,
    fit=0x7A8090,
    fit_l=0xB0B6C2,
    fit_d=0x4A4F5C,
    glow=0xFFB060,
    core=0xFFF0D0,
)
MK2 = Mat(  # MK2 has a gunmetal finish with bronze fittings
    base=0x4A4E5C,
    light=0x767C8E,
    dark=0x262830,
    seam=0x363944,
    rivet=0xB08850,
    hw=0x6A6F80,
    hw_l=0x9AA0B0,
    hw_d=0x30333C,
    deep=0x16171C,
    fit=0xA07A48,
    fit_l=0xD8B070,
    fit_d=0x5A4028,
    glow=0xFFA040,
    core=0xFFF0D0,
)
MK3 = Mat(  # MK3 has a dark composite finish with seam light
    base=0x1E1C26,
    light=0x3E3A4A,
    dark=0x0C0B10,
    seam=0x2A2734,
    rivet=0x5A2A3A,
    hw=0x3A3646,
    hw_l=0x5E5870,
    hw_d=0x16141C,
    deep=0x08070B,
    fit=0x96142A,
    fit_l=0xE0304A,
    fit_d=0x4A0A16,
    glow=0xFF5A6A,
    core=0xFFE0E6,
)
MATS = {1: MK1, 2: MK2, 3: MK3}


def hull(m: Mat, rivets: bool = True) -> Image:
    """The shared cover plate is bevelled and has rivets in the corners."""
    img = canvas(m.base)
    hline(img, 0, 15, 0, m.light)
    vline(img, 0, 0, 15, m.light)
    hline(img, 0, 15, 15, m.dark)
    vline(img, 15, 0, 15, m.dark)
    if rivets:
        for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
            px(img, x, y, m.rivet)
    return img


# ---- the ten utility functions (all three marks) ----


def armor(m: Mat, mk: int) -> Image:
    img = hull(m, rivets=False)
    if mk == 1:
        # the armor has two overlapping hull plates and a rivet row along each overlap
        for y0 in (1, 8):
            raised(img, 1, y0, 14, y0 + 6, m.base, m.light, m.dark)
            for x in range(2, 14, 3):
                px(img, x, y0 + 1, m.rivet)
        hline(img, 1, 14, 8, m.dark)
    elif mk == 2:
        # the armor has four bolted sub-plates with bronze corner bolts
        for x0, y0 in ((1, 1), (8, 1), (1, 8), (8, 8)):
            raised(img, x0, y0, x0 + 6, y0 + 6, m.hw, m.hw_l, m.hw_d)
            for bx, by in ((x0 + 1, y0 + 1), (x0 + 5, y0 + 1), (x0 + 1, y0 + 5), (x0 + 5, y0 + 5)):
                px(img, bx, by, m.fit)
    else:
        # staggered ceramic tiles have faint light in the seams between them
        rect(img, 1, 1, 14, 14, m.fit_d)
        for row in range(4):
            y0 = 1 + row * 3 + (1 if row else 0)
            y1 = min(14, y0 + 2 - (0 if row else 1))
            off = 0 if row % 2 == 0 else 3
            for col in range(-1, 3):
                x0 = 1 + off + col * 6
                xa, xb = max(1, x0), min(14, x0 + 4)
                if xa <= xb:
                    raised(img, xa, y0, xb, y1, m.hw, m.hw_l, m.hw_d)
        px(img, 7, 7, m.fit_l)
    return img


def pod(m: Mat, mk: int) -> Image:
    img = hull(m, rivets=False)
    if mk == 1:
        # the container end has two steel doors and corner castings. The doors have locking bars with handles
        rect(img, 1, 1, 14, 14, m.hw)
        vline(img, 8, 1, 14, m.hw_d)
        for y in (3, 6, 9, 12):
            hline(img, 1, 14, y, m.base)
        for x in (3, 6, 10, 13):
            vline(img, x, 2, 13, m.hw_l)
            px(img, x + (1 if x < 8 else -1), 8, m.fit_d)
    elif mk == 2:
        # the reinforced gunmetal container has bronze lock bars and a hazard band across the doors
        rect(img, 1, 1, 14, 14, m.hw)
        vline(img, 8, 1, 14, m.deep)
        for x in (3, 6, 10, 13):
            vline(img, x, 2, 13, m.fit)
            px(img, x, 2, m.fit_l)
        for x in range(1, 15):
            px(img, x, 11, 0xE0B020 if (x // 2) % 2 == 0 else 0x24252A)
    else:
        # dark composite doors have a glowing stasis seam between them
        rect(img, 1, 1, 14, 14, 0x24222C)
        for x in (2, 5, 10, 13):
            vline(img, x, 2, 13, m.hw_l)
        vline(img, 7, 1, 14, m.deep)
        vline(img, 8, 1, 14, m.fit_l)
        px(img, 8, 7, m.core)
        px(img, 8, 8, m.core)
        for y in (3, 12):
            hline(img, 1, 14, y, m.light)
    for x, y in ((1, 1), (13, 1), (1, 13), (13, 13)):
        rect(img, x, y, x + 1, y + 1, m.hw_d)
    return img


def fuel(m: Mat, mk: int) -> Image:
    img = hull(m)
    fluid, fluid_l = (0x3A90D8, 0x9AD8FF)
    if mk == 1:
        # the domed tank end cap has a bolt ring, a filler valve, and a sight glass
        ring(img, 8, 8, 7.2, 6.2, m.hw, lit=m.hw_l, shade=m.hw_d)
        radial(img, 7, 7, 0.5, 6.2, m.hw_l, m.hw_d)
        for k in range(8):
            a = k * math.pi / 4
            px(img, int(8 + 6.7 * math.cos(a)), int(8 + 6.7 * math.sin(a)), m.rivet)
        rect(img, 7, 7, 8, 8, m.fit_d)
        px(img, 7, 7, m.fit_l)
        rect(img, 10, 10, 11, 12, m.deep)
        rect(img, 10, 11, 11, 12, fluid)
    elif mk == 2:
        # two tank caps sit side by side with bronze valves and a feed manifold
        for cx in (4.5, 11.5):
            ring(img, cx, 6, 3.6, 2.8, m.hw, lit=m.hw_l, shade=m.hw_d)
            radial(img, cx - 0.5, 5.5, 0.3, 2.8, m.hw_l, m.hw_d)
            px(img, int(cx), 6, m.fit)
        rect(img, 2, 11, 13, 13, m.fit_d)
        hline(img, 2, 13, 11, m.fit)
        hline(img, 2, 13, 12, m.fit_l)
        rect(img, 7, 9, 8, 13, m.deep)
        rect(img, 7, 11, 8, 13, fluid)
        px(img, 7, 11, fluid_l)
    else:
        # a spherical pressure vessel has a glowing fill window
        ring(img, 8, 8, 7.2, 6.4, m.hw, lit=m.hw_l, shade=m.hw_d)
        radial(img, 7, 7, 0.5, 6.4, m.hw_l, m.deep)
        rect(img, 6, 4, 9, 12, m.deep)
        rect(img, 7, 7, 8, 11, 0x4CC0FF)
        px(img, 7, 7, 0xC0F0FF)
        ring(img, 8, 8, 7.2, 6.8, m.fit)
    return img


def cell(m: Mat, mk: int) -> Image:
    img = hull(m)
    n = 2 if mk == 1 else 3
    pitch = 12 / n
    for j in range(n):
        for i in range(n):
            cx, cy = 2 + pitch * (i + 0.5), 2 + pitch * (j + 0.5)
            r = pitch / 2 - 0.3
            ring(img, cx, cy, r, r - 0.9, m.hw, lit=m.hw_l, shade=m.hw_d)
            disc(img, cx, cy, r - 0.9, m.hw_d)
            if mk == 3:
                disc(img, cx, cy, r - 0.9, m.fit_l, inner=r - 1.5)
            px(img, int(cx), int(cy), m.fit_l if mk > 1 else 0xD0B040)
    if mk == 2:
        # the terminals are linked by bronze bus bars
        for j in range(n):
            hline(img, 3, 12, int(2 + pitch * (j + 0.5)), m.fit_d)
        for j in range(n):
            for i in range(n):
                px(img, int(2 + pitch * (i + 0.5)), int(2 + pitch * (j + 0.5)), m.fit_l)
    return img


def mining(m: Mat, mk: int) -> Image:
    img = hull(m)
    if mk == 1:
        # the mining cover has three drill heads seen end-on. Fluted cones sit in recessed collars
        for cx, cy in ((5, 5), (11, 5), (8, 11)):
            ring(img, cx, cy, 3.2, 2.4, m.hw_d, lit=m.hw, shade=m.deep)
            radial(img, cx, cy, 0.3, 2.4, 0xF4F6F8, 0x50565F)
            for k in range(3):
                a = k * 2 * math.pi / 3
                px(img, int(cx + 1.4 * math.cos(a)), int(cy + 1.4 * math.sin(a)), m.hw_d)
            px(img, cx, cy, 0xF4F6F8)
    elif mk == 2:
        # the rotary cutting wheel has a toothed rim around a bronze hub
        disc(img, 8, 8, 7.0, m.hw_d)
        for k in range(12):
            a = k * math.pi / 6
            px(img, int(8 + 6.5 * math.cos(a)), int(8 + 6.5 * math.sin(a)), 0xE0E4EA)
        ring(img, 8, 8, 5.8, 4.4, m.hw, lit=m.hw_l, shade=m.hw_d)
        for k in range(6):
            a = k * math.pi / 3 + 0.3
            px(img, int(8 + 3.6 * math.cos(a)), int(8 + 3.6 * math.sin(a)), m.hw)
        disc(img, 8, 8, 2.4, m.fit)
        disc(img, 7.6, 7.6, 1.2, m.fit_l)
    else:
        # the mining laser head has a heavy collar around a hot red-orange lens
        ring(img, 8, 8, 7.3, 5.6, m.hw, lit=m.hw_l, shade=m.hw_d)
        for k in range(4):
            a = k * math.pi / 2 + math.pi / 4
            px(img, int(8 + 6.4 * math.cos(a)), int(8 + 6.4 * math.sin(a)), m.fit_l)
        radial(img, 8, 8, 0.6, 5.6, 0xFFF0D0, 0x801010)
        ring(img, 8, 8, 5.6, 5.0, m.deep)
        px(img, 7, 7, 0xFFFFFF)
    return img


def siphon(m: Mat, mk: int) -> Image:
    img = hull(m)
    # the intake funnel is seen end-on. The inlet sits at the narrow end of the concentric throat rings
    ring(img, 8, 8, 7.4, 6.4, m.hw, lit=m.hw_l, shade=m.hw_d)
    for r, t in ((6.4, 0.0), (5.0, 0.35), (3.6, 0.7)):
        ring(img, 8, 8, r, r - 1.0, mix(m.hw, m.deep, t))
    if mk == 1:
        radial(img, 8, 8, 0.3, 2.6, 0x5A3020, m.deep)
    else:
        radial(img, 8, 8, 0.4, 2.6, m.core if mk == 3 else 0xFFD090, 0xC04010)
    if mk >= 2:
        # the mouth has magnetic intake coils around it
        for x0, y0, x1, y1 in ((6, 0, 9, 1), (6, 14, 9, 15), (0, 6, 1, 9), (14, 6, 15, 9)):
            rect(img, x0, y0, x1, y1, m.fit)
            px(img, x0, y0, m.fit_l)
    return img


def dish(m: Mat, mk: int) -> Image:
    img = hull(m)
    face = {1: (0xF0F2F6, 0x9AA0AC), 2: (0xC8CCD4, 0x6A707C), 3: (0x5E5870, 0x1E1C26)}[mk]
    r = 6.8
    radial(img, 6.5, 6.5, 0.5, r + 1.5, face[0], face[1])
    for y in range(16):
        for x in range(16):
            if dist(x, y, 8, 8) > r:
                img[y][x] = img[y][x] if dist(x, y, 8, 8) > r + 0.6 else rgb(m.hw_d)
    # rebuild the plate outside the dish rim
    base = hull(m)
    for y in range(16):
        for x in range(16):
            if dist(x, y, 8, 8) > r + 0.6:
                img[y][x] = base[y][x]
    if mk >= 2:
        # the dish has panel ribs
        for k in range(8):
            a = k * math.pi / 4
            for rr in (3.0, 4.5, 6.0):
                px(img, int(8 + rr * math.cos(a)), int(8 + rr * math.sin(a)), face[1])
    # the focus has feed struts and a feed horn
    for k in range(3):
        a = k * 2 * math.pi / 3 - math.pi / 2
        for t in range(2, 7):
            px(img, int(8 + t * math.cos(a)), int(8 + t * math.sin(a)), m.hw_d)
    disc(img, 8, 8, 1.6, m.hw)
    px(img, 7, 7, m.fit_l if mk > 1 else m.hw_l)
    return img


def fabricator(m: Mat, mk: int) -> Image:
    img = hull(m)
    # the build bed has gantry rails at the top and bottom. The print heads are on a cross bar
    recess(img, 1, 3, 14, 12, m.deep, m.hw, m.dark)
    for y in range(4, 12, 2):
        for x in range(2, 14, 2):
            px(img, x, y, mix(m.deep, m.hw_d, 0.6))
    raised(img, 1, 1, 14, 2, m.hw, m.hw_l, m.hw_d)
    raised(img, 1, 13, 14, 14, m.hw, m.hw_l, m.hw_d)
    vline(img, 9, 1, 14, m.hw_l)
    heads = (6,) if mk == 1 else (4, 10)
    for hy in heads:
        raised(img, 8, hy - 1, 10, hy + 1, m.fit, m.fit_l, m.fit_d)
        px(img, 9, hy, m.core if mk == 3 else m.hw_d)
    if mk == 3:
        # the bed has a laser-sintered trace
        hline(img, 3, 7, 8, m.fit_l)
        px(img, 8, 8, m.core)
    else:
        # the bed has a half-printed part
        raised(img, 3, 7, 6, 10, m.hw_l, 0xFFFFFF, m.hw)
    return img


def droneBay(m: Mat, mk: int) -> Image:
    img = hull(m)
    # the hangar hatch has a door half open over a docked drone and landing lights along the sill
    recess(img, 2, 2, 13, 13, m.deep, m.hw, m.dark)
    raised(img, 2, 2, 13, 6, m.hw, m.hw_l, m.hw_d)  # the slid-back door is raised
    for x in range(3, 13, 2):
        px(img, x, 4, m.hw_d)
    drones = (7.5,) if mk == 1 else (5.0, 10.5)
    for cx in drones:
        rect(img, int(cx) - 1, 9, int(cx) + 1, 10, m.hw_l)
        px(img, int(cx) - 2, 9, m.hw)
        px(img, int(cx) + 2, 9, m.hw)
        px(img, int(cx), 11, m.hw_d)
    light = 0x60E060 if mk < 3 else m.fit_l
    for x in range(3, 13, 3 if mk == 1 else 2):
        px(img, x, 13, light)
    return img


def repair(m: Mat, mk: int) -> Image:
    img = hull(m)
    # the service bay is recessed. Clamshell doors are folded open and a manipulator arm has a welding tip
    rect(img, 2, 2, 13, 13, m.deep)
    for y in range(2, 14):
        stripe = 0xE0B020 if mk < 3 else m.fit
        px(img, 2, y, stripe if y % 4 < 2 else 0x2A2A2A)
        px(img, 13, y, stripe if y % 4 < 2 else 0x2A2A2A)
    raised(img, 3, 2, 4, 13, m.hw, m.hw_l, m.hw_d)
    raised(img, 11, 2, 12, 13, m.hw, m.hw_l, m.hw_d)
    tip = 0x8CF0FF if mk < 3 else m.core
    arms = ((7, 1),) if mk == 1 else ((6, 1), (9, -1))
    for ax, d in arms:
        rect(img, ax - 1, 12, ax + 1, 12, m.fit if mk > 1 else m.hw)
        vline(img, ax, 7, 11, m.hw_l)
        hline(img, ax, ax + d * 2, 6, m.hw_l)
        px(img, ax + d * 2, 7, tip)
    return img


UTILITIES: dict[str, UtilityDraw] = {
    'ARMOR': armor,
    'POD': pod,
    'FUEL_STORAGE': fuel,
    'CELL': cell,
    'MINING': mining,
    'SIPHON': siphon,
    'DISH': dish,
    'FABRICATOR': fabricator,
    'DRONE_BAY': droneBay,
    'REPAIR': repair,
}


# ---- the engines (one family each) ----


def plasmaNozzle() -> Image:
    # UIV has a 2x2 cluster of small nozzles seen end-on. A faint warm glow is deep in each throat
    m = MK1
    img = hull(m)
    rect(img, 2, 2, 13, 13, m.seam)
    for cx, cy in ((5, 5), (11, 5), (5, 11), (11, 11)):
        ring(img, cx, cy, 3.1, 2.1, m.hw, lit=m.hw_l, shade=m.hw_d)
        radial(img, cx, cy, 0.4, 2.1, 0xFFB060, 0x1A1C22)
    return img


def ionDrive() -> Image:
    # UIV has an ion engine with a shroud ring and a perforated accelerator grid. Blue glow is visible through the holes
    m = MK1
    img = hull(m)
    ring(img, 8, 8, 7.4, 6.2, m.hw, lit=m.hw_l, shade=m.hw_d)
    radial(img, 8, 8, 0, 6.2, 0x505868, 0x343844)
    for y in range(3, 14):
        for x in range(3, 14):
            d = dist(x, y, 8, 8)
            if (x + y) % 2 == 0 and d < 5.4:
                px(img, x, y, mix(0xB8F0FF, 0x2A70C8, d / 5.4))
    rect(img, 13, 2, 14, 3, m.fit)  # the neutralizer has a cathode
    px(img, 13, 2, 0x9ADCFF)
    return img


def fusionRocket() -> Image:
    # UIV has one wide bell seen end-on with a steel lip and an orange-white throat. Cooling-channel rings darken inward
    m = MK1
    img = hull(m)
    disc(img, 8, 8, 7.6, 0x30323A)
    ring(img, 8, 8, 7.6, 6.7, m.hw, lit=m.hw_l, shade=m.hw_d)
    ring(img, 8, 8, 6.7, 5.9, 0x5A4A3E)
    ring(img, 8, 8, 5.2, 4.6, 0x6A5444)
    ring(img, 8, 8, 3.8, 3.3, 0x7A5A44)
    radial(img, 8, 8, 0.6, 3.3, 0xFFF4D8, 0xE06A20)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px(img, x, y, m.rivet)
    return img


def magnetoplasmaDrive() -> Image:
    # UMV has a helicon plasma source seen end-on. Bronze coil windings surround a blue-white plasma core
    m = MK2
    img = hull(m)
    disc(img, 8, 8, 7.4, m.deep)
    for k in range(16):
        a = k * math.pi / 8
        for rr in (5.6, 6.4, 7.0):
            px(img, int(8 + rr * math.cos(a)), int(8 + rr * math.sin(a)), m.fit if k % 2 else m.fit_l)
    ring(img, 8, 8, 5.0, 4.2, m.hw, lit=m.hw_l, shade=m.hw_d)
    radial(img, 8, 8, 0.6, 4.2, 0xF0FAFF, 0x2050C0)
    # the helicon antenna has straps across the throat
    for x in (6, 10):
        px(img, x, 4, m.fit_l)
        px(img, x, 12, m.fit_l)
    return img


def fusionTorch() -> Image:
    # UMV has a big regeneratively cooled bell with a bronze lip and radial cooling tubes. A white-hot throat is central
    m = MK2
    img = hull(m)
    disc(img, 8, 8, 7.6, 0x2A2420)
    for k in range(24):
        a = k * math.pi / 12
        for rr in (4.0, 5.0, 6.0):
            px(img, int(8 + rr * math.cos(a)), int(8 + rr * math.sin(a)), 0x5A4030 if k % 2 else 0x7A5838)
    ring(img, 8, 8, 7.6, 6.8, m.fit, lit=m.fit_l, shade=m.fit_d)
    radial(img, 8, 8, 1.0, 3.6, 0xFFFFFF, 0xFF8A30)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px(img, x, y, m.rivet)
    return img


def lightSail() -> Image:
    # UMV has a stowed sail. Mirror-foil petals are folded around a central spool hub
    m = MK2
    img = hull(m)
    rect(img, 1, 1, 14, 14, m.deep)
    for y in range(1, 15):
        for x in range(1, 15):
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            a = math.atan2(dy, dx)
            petal = int(((a + math.pi) / (2 * math.pi)) * 8) % 8
            d = math.hypot(dx, dy)
            if d <= 7.0:
                shade = 0.15 + 0.6 * ((petal % 2) * 0.5 + (d / 7.0) * 0.5)
                px(img, x, y, mix(0xF4F8FF, 0x7A8AA6, shade))
    for k in range(8):
        a = k * math.pi / 4 - math.pi
        for t in range(1, 7):
            px(img, int(8 + t * math.cos(a)), int(8 + t * math.sin(a)), m.hw_d)
    disc(img, 8, 8, 1.8, m.fit)
    px(img, 7, 7, m.fit_l)
    return img


def antimatterTorch() -> Image:
    # UXV has a magnetic nozzle without a bell. Four superconducting coil blocks surround an open throat with a violet
    # core
    m = MK3
    img = hull(m)
    disc(img, 8, 8, 7.5, 0x121018)
    ring(img, 8, 8, 7.4, 6.6, m.hw, lit=m.hw_l)
    for x0, y0, x1, y1 in ((6, 1, 9, 3), (6, 12, 9, 14), (1, 6, 3, 9), (12, 6, 14, 9)):
        rect(img, x0, y0, x1, y1, 0x4A3E5E)
        outline(img, x0, y0, x1, y1, 0x2A2236)
        if y1 - y0 < x1 - x0:
            hline(img, x0 + 1, x1 - 1, (y0 + y1) // 2, 0xB070FF)
        else:
            vline(img, (x0 + x1) // 2, y0 + 1, y1 - 1, 0xB070FF)
    radial(img, 8, 8, 0.5, 4.4, 0xFFECFF, 0x301048)
    ring(img, 8, 8, 4.6, 4.0, 0x7A40C0)
    return img


def fieldDrive() -> Image:
    # UXV has a smooth emitter plate with eight emitter studs around a recessed lens and a refraction rim
    m = MK3
    img = hull(m)
    disc(img, 8, 8, 7.3, m.hw_d)
    ring(img, 8, 8, 7.3, 6.5, m.hw, lit=m.hw_l)
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        x, y = int(8 + 5.6 * math.cos(a)), int(8 + 5.6 * math.sin(a))
        px(img, x, y, 0x9AF0FF)
    radial(img, 8, 8, 0.5, 4.2, 0x101826, 0x04060A)
    ring(img, 8, 8, 4.2, 3.5, 0x2A6A8A)
    px(img, 6, 6, 0x60C0E0)
    px(img, 9, 10, 0x1A4A60)
    return img


# ---- the power sources ----


def solarPanel() -> Image:
    # UIV has photovoltaic cells with silver busbars and finger lines. A sky reflection is on the upper rows
    m = MK1
    img = hull(m, rivets=False)
    for y in range(1, 15):
        for x in range(1, 15):
            if x in (5, 10) or y in (5, 10):
                px(img, x, y, 0x9AA4B8)
            else:
                c = 0x2A3E7C if (x + y) % 3 else 0x24366E
                if y < 4:
                    c = 0x3A5296
                px(img, x, y, c)
    for y in range(1, 15):
        for x in (2, 7, 12):
            if y not in (5, 10):
                px(img, x, y, 0x34488A)
    return img


def fissionReactor() -> Image:
    # UIV has a reactor head from above with a bolted lid and coolant nozzles. Control-rod drives form a grid on the lid
    m = MK1
    img = hull(m)
    ring(img, 8, 8, 7.4, 6.4, m.hw, lit=m.hw_l, shade=m.hw_d)
    radial(img, 6.5, 6.5, 0.5, 7.0, 0x9AA0AC, 0x4A505C)
    ring(img, 8, 8, 4.4, 3.8, 0x3A3E48)
    for k in range(12):
        a = k * math.pi / 6
        px(img, int(8 + 6.9 * math.cos(a)), int(8 + 6.9 * math.sin(a)), m.rivet)
    for j in range(3):
        for i in range(3):
            x, y = 5 + i * 2, 5 + j * 2
            px(img, x, y, m.hw_l)
            px(img, x + 1, y + 1, m.hw_d)
            px(img, x + 1, y, 0x3A3E48)
    # Cherenkov glow is visible through the inspection port
    px(img, 7, 7, 0x60B0FF)
    px(img, 8, 8, 0x3A80E0)
    for x, y in ((2, 8), (13, 8)):
        rect(img, x, y - 1, x, y + 1, m.fit)
    return img


def stellarConcentrator() -> Image:
    # UMV has angled mirror facets focused onto a hot central receiver
    m = MK2
    img = hull(m)
    rect(img, 1, 1, 14, 14, m.hw_d)
    for j in range(3):
        for i in range(3):
            if i == 1 and j == 1:
                continue
            x0, y0 = 1 + i * 5, 1 + j * 5
            for y in range(y0, y0 + 4):
                for x in range(x0, x0 + 4):
                    t = ((x - x0) + (y - y0)) / 6.0
                    px(img, x, y, mix(0xF0F6FF, 0x7088B0, t))
    radial(img, 8, 8, 0.4, 2.2, 0xFFFFE0, 0xE07020)
    ring(img, 8, 8, 2.6, 2.1, m.fit)
    return img


def fusionReactor() -> Image:
    # UMV has a compact tokamak from above with field-coil segments over the torus. Plasma light is visible through the
    # ring
    m = MK2
    img = hull(m)
    rect(img, 1, 1, 14, 14, 0x2E3038)
    ring(img, 8, 8, 6.8, 2.6, m.hw)
    ring(img, 8, 8, 5.2, 4.0, 0xFFA040)
    ring(img, 8, 8, 4.8, 4.4, 0xFFE8B0)
    for k in range(8):
        a = k * math.pi / 4
        for r in (3.0, 3.8, 5.6, 6.4):
            px(img, int(8 + r * math.cos(a)), int(8 + r * math.sin(a)), m.fit)
    radial(img, 8, 8, 0, 2.4, 0x3A3E4A, 0x22242C)
    px(img, 7, 7, m.hw_l)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px(img, x, y, m.rivet)
    return img


def dysonReceiver() -> Image:
    # UMV has a rectenna with a fine field of dipole elements on a dark backing and a bronze frame
    m = MK2
    img = hull(m, rivets=False)
    outline(img, 1, 1, 14, 14, m.fit)
    hline(img, 1, 14, 1, m.fit_l)
    rect(img, 2, 2, 13, 13, 0x1A1C24)
    for y in range(3, 13, 2):
        for x in range(3, 13, 3):
            px(img, x, y, 0xC0C8D8)
            px(img, x + 1, y, 0x8A92A4)
        px(img, 2 + (y % 4), y + 1, 0x2A2E3A)
    px(img, 13, 2, 0x80FFB0)
    return img


def antimatterReactor() -> Image:
    # UXV has a Penning-trap containment sphere with three coil bands. The violet trapped core is at the seams
    m = MK3
    img = hull(m)
    radial(img, 6.0, 6.0, 0.5, 8.0, 0x8A80A0, 0x0C0B10)
    for y in range(16):
        for x in range(16):
            if dist(x, y, 8, 8) > 7.0:
                img[y][x] = hull(m)[y][x]
    for y in (3, 12):
        for x in range(16):
            if dist(x, y, 8, 8) <= 6.6:
                px(img, x, y, 0x5A3A8A)
    for x in range(16):
        if dist(x, 7, 8, 8) <= 6.9:
            px(img, x, 7, 0x8A50D0)
            px(img, x, 8, 0x5A3A8A)
    disc(img, 8, 8, 2.0, 0xC080FF)
    disc(img, 8, 8, 1.1, 0xFFF0FF)
    ring(img, 8, 8, 7.4, 6.9, m.hw_d)
    return img


def hawkingCollector() -> Image:
    # UXV has a dark collector lens in a heavy collar and a thin bright ring. The lens bends light through the ring
    m = MK3
    img = hull(m)
    ring(img, 8, 8, 7.4, 5.8, m.hw, lit=m.hw_l, shade=m.hw_d)
    for k in range(6):
        a = k * math.pi / 3
        px(img, int(8 + 6.6 * math.cos(a)), int(8 + 6.6 * math.sin(a)), m.fit)
    disc(img, 8, 8, 5.8, 0x020204)
    ring(img, 8, 8, 4.2, 3.5, 0xFFB060)
    ring(img, 8, 8, 3.5, 3.0, 0x803010)
    for x, y in ((5, 6), (10, 9)):
        px(img, x, y, 0xFFE0B0)
    return img


LADDER: dict[str, LadderDraw] = {
    'VC_COVER_NOZZLE': plasmaNozzle,
    'VC_COVER_ION_DRIVE': ionDrive,
    'VC_COVER_FUSION_ROCKET': fusionRocket,
    'VC_COVER_MAGNETOPLASMA_DRIVE': magnetoplasmaDrive,
    'VC_COVER_FUSION_TORCH': fusionTorch,
    'VC_COVER_LIGHT_SAIL': lightSail,
    'VC_COVER_ANTIMATTER_TORCH': antimatterTorch,
    'VC_COVER_FIELD_DRIVE': fieldDrive,
    'VC_COVER_SOLAR_PANEL': solarPanel,
    'VC_COVER_FISSION_REACTOR': fissionReactor,
    'VC_COVER_STELLAR_CONCENTRATOR': stellarConcentrator,
    'VC_COVER_FUSION_REACTOR': fusionReactor,
    'VC_COVER_DYSON_RECEIVER': dysonReceiver,
    'VC_COVER_ANTIMATTER_REACTOR': antimatterReactor,
    'VC_COVER_HAWKING_COLLECTOR': hawkingCollector,
}


# ---- the frame tiers: a hollow framebox in the tier's colours ----


def frame(
    edge: int,
    light: int,
    dark: int,
    corner: int,
    corner_light: int,
    glow: int | None = None,
) -> Image:
    img = canvas(None)
    outline(img, 0, 0, 15, 15, edge)
    outline(img, 1, 1, 14, 14, edge)
    hline(img, 0, 15, 0, light)
    vline(img, 0, 0, 15, light)
    hline(img, 1, 14, 14, dark)
    vline(img, 14, 1, 14, dark)
    hline(img, 0, 15, 15, dark)
    vline(img, 15, 0, 15, dark)
    for x, y in ((0, 0), (12, 0), (0, 12), (12, 12)):
        rect(img, x, y, x + 3, y + 3, corner)
        hline(img, x, x + 3, y, corner_light)
        vline(img, x, y, y + 3, corner_light)
        if glow is not None:
            px(img, x + 1 + (x > 0), y + 1 + (y > 0), glow)
    if glow is not None:
        # the crimson inner seam contrasts with the dark frame. The frame is readable against the void
        hline(img, 4, 11, 1, corner_light)
        hline(img, 4, 11, 14, corner)
        vline(img, 1, 4, 11, corner_light)
        vline(img, 14, 4, 11, corner)
    return img


FRAMES: dict[str, Image] = {
    # Mk I (UIV): light steel with blue corner brackets
    'VC_FRAME': frame(0x9AA2B4, 0xD4DAE6, 0x5C6274, 0x3C6CC8, 0x7AA6F0),
    # Mk II (UMV): gunmetal with red corner brackets
    'VC_FRAME_2': frame(0x6A7082, 0x9AA0B0, 0x22242C, 0xD03A3A, 0xFF7A6E),
    # the Mk III (UXV) frame has a black finish and crimson corners. Each corner has a glowing node
    'VC_FRAME_3': frame(0x4A4054, 0x6A607A, 0x24202C, 0x96142A, 0xE0304A, glow=0xFFF0F0),
}


def covers() -> dict[str, Image]:
    out: dict[str, Image] = {}
    for name, draw in UTILITIES.items():
        out[f'VC_COVER_{name}'] = draw(MK1, 1)
        out[f'VC_COVER_{name}_MK2'] = draw(MK2, 2)
        out[f'VC_COVER_{name}_MK3'] = draw(MK3, 3)
    for name, draw_ladder in LADDER.items():
        out[name] = draw_ladder()
    return out


if __name__ == '__main__':
    root = Path(sys.argv[1])
    blocks = root / 'blocks' / 'iconsets'
    items = root / 'items' / 'iconsets'
    for name, img in covers().items():
        png(blocks / f'{name}.png', img)
        png(items / f'{name}.png', img)
        print('wrote', name)
    for name, img in FRAMES.items():
        png(blocks / f'{name}.png', img)
        print('wrote', name)
