#!/usr/bin/env python3
from pathlib import Path
import struct
import zlib

def write_png(path: Path, width: int, height: int, pixels: list[tuple[int, int, int, int]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    raw_rows = bytearray()
    for y in range(height):
        raw_rows.append(0)
        row_start = y * width
        for x in range(width):
            r, g, b, a = pixels[row_start + x]
            raw_rows.extend((r, g, b, a))

    def chunk(tag: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(tag + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw_rows), level=9)
    png_bytes = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")
    path.write_bytes(png_bytes)

def fill_rect(buf, img_w, x0, y0, w, h, color):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            buf[y * img_w + x] = color

def set_px(buf, img_w, x, y, color):
    buf[y * img_w + x] = color

def clamp_rgb(r, g, b):
    return (max(0, min(255, int(r))), max(0, min(255, int(g))), max(0, min(255, int(b))), 255)

def build_cat_skin(out_path: Path, base_rgb: tuple[int, int, int], light_accent: bool = True) -> None:
    w, h = 64, 64
    transparent = (0, 0, 0, 0)
    buf = [transparent] * (w * h)

    br, bg, bb = base_rgb
    fur = clamp_rgb(br, bg, bb)
    fur_deep = clamp_rgb(br * 0.72, bg * 0.72, bb * 0.72)
    fur_soft = clamp_rgb(br + (255 - br) * 0.16, bg + (255 - bg) * 0.16, bb + (255 - bb) * 0.16)

    ear_inner = (212, 124, 146, 255)
    nose = (232, 144, 162, 255)
    cream = (244, 239, 228, 255) if light_accent else (42, 42, 50, 255)
    cream_soft = (214, 206, 192, 255) if light_accent else (68, 68, 78, 255)

    eye_gold = (250, 214, 72, 255)
    eye_bright = (255, 240, 142, 255)
    eye_edge = (224, 174, 42, 255)
    pupil = (10, 10, 14, 255)

    fill_rect(buf, w, 0, 0, 32, 16, fur)
    fill_rect(buf, w, 8, 0, 8, 8, fur_soft)
    fill_rect(buf, w, 8, 13, 8, 3, fur_soft)
    set_px(buf, w, 11, 13, nose)
    set_px(buf, w, 12, 13, nose)
    set_px(buf, w, 9, 14, cream_soft)
    set_px(buf, w, 14, 14, cream_soft)
    set_px(buf, w, 11, 14, cream)
    set_px(buf, w, 12, 14, cream)

    fill_rect(buf, w, 0, 16, 16, 16, fur)
    fill_rect(buf, w, 0, 29, 16, 3, cream)
    fill_rect(buf, w, 0, 28, 16, 1, fur_soft)

    fill_rect(buf, w, 16, 16, 24, 16, fur)
    fill_rect(buf, w, 32, 20, 8, 12, fur_deep)
    fill_rect(buf, w, 22, 20, 4, 2, cream)
    fill_rect(buf, w, 23, 22, 2, 4, cream)
    set_px(buf, w, 23, 26, cream_soft)

    fill_rect(buf, w, 40, 16, 16, 16, fur)
    fill_rect(buf, w, 40, 29, 16, 3, cream)
    fill_rect(buf, w, 40, 28, 16, 1, fur_soft)

    fill_rect(buf, w, 0, 32, 10, 5, fur)
    set_px(buf, w, 2, 34, ear_inner)
    set_px(buf, w, 3, 34, ear_inner)
    set_px(buf, w, 2, 35, ear_inner)

    fill_rect(buf, w, 12, 32, 10, 5, fur)
    set_px(buf, w, 14, 34, ear_inner)
    set_px(buf, w, 15, 34, ear_inner)
    set_px(buf, w, 15, 35, ear_inner)

    fill_rect(buf, w, 24, 32, 12, 6, fur)
    fill_rect(buf, w, 38, 32, 12, 6, fur)
    fill_rect(buf, w, 40, 32, 2, 2, cream)
    fill_rect(buf, w, 42, 34, 2, 2, cream)

    fill_rect(buf, w, 0, 42, 8, 4, eye_gold)
    fill_rect(buf, w, 1, 43, 3, 1, eye_bright)
    fill_rect(buf, w, 1, 45, 3, 1, eye_edge)
    fill_rect(buf, w, 10, 42, 4, 3, pupil)

    fill_rect(buf, w, 0, 48, 8, 4, fur)
    fill_rect(buf, w, 1, 51, 3, 1, fur_deep)
    fill_rect(buf, w, 10, 48, 8, 3, fur)
    fill_rect(buf, w, 11, 49, 3, 1, fur_soft)

    write_png(out_path, w, h, buf)

def build_animal_skin(
    out_path: Path,
    fur_rgb: tuple[int, int, int],
    accent_rgb: tuple[int, int, int],
    paw_rgb: tuple[int, int, int],
    eye_rgb: tuple[int, int, int],
    nose_rgb: tuple[int, int, int],
    ear_inner_rgb: tuple[int, int, int],
    species: str
) -> None:
    w, h = 64, 64
    buf = [(0, 0, 0, 0)] * (w * h)

    br, bg, bb = fur_rgb
    fur = clamp_rgb(br, bg, bb)
    fur_deep = clamp_rgb(br * 0.78, bg * 0.78, bb * 0.78)
    fur_soft = clamp_rgb(br + (255 - br) * 0.14, bg + (255 - bg) * 0.14, bb + (255 - bb) * 0.14)
    accent = clamp_rgb(*accent_rgb)
    paw = clamp_rgb(*paw_rgb)
    nose = clamp_rgb(*nose_rgb)
    ear_in = clamp_rgb(*ear_inner_rgb)

    er, eg, eb = eye_rgb
    eye_main = clamp_rgb(er, eg, eb)
    eye_hi = clamp_rgb(er + (255 - er) * 0.45, eg + (255 - eg) * 0.45, eb + (255 - eb) * 0.45)
    eye_sh = clamp_rgb(er * 0.72, eg * 0.72, eb * 0.72)
    pupil = (12, 12, 16, 255)

    # Голова
    fill_rect(buf, w, 0, 0, 32, 16, fur)
    fill_rect(buf, w, 8, 0, 8, 8, fur_soft)
    if species in ("fox", "wolf"):
        fill_rect(buf, w, 8, 13, 8, 3, accent)
    elif species == "cow":
        fill_rect(buf, w, 9, 13, 6, 3, nose)
        fill_rect(buf, w, 8, 8, 3, 3, paw)
        fill_rect(buf, w, 13, 9, 3, 2, paw)
    elif species == "panda":
        fill_rect(buf, w, 9, 10, 2, 3, paw)
        fill_rect(buf, w, 13, 10, 2, 3, paw)
    set_px(buf, w, 11, 13, nose)
    set_px(buf, w, 12, 13, nose)
    set_px(buf, w, 11, 14, accent)
    set_px(buf, w, 12, 14, accent)

    # Ножки
    fill_rect(buf, w, 0, 16, 16, 16, fur)
    fill_rect(buf, w, 0, 28, 16, 4, paw)

    # Тело
    fill_rect(buf, w, 16, 16, 24, 16, fur)
    fill_rect(buf, w, 32, 20, 8, 12, fur_deep)
    fill_rect(buf, w, 21, 21, 6, 9, accent)
    if species == "cow":
        fill_rect(buf, w, 20, 20, 4, 4, paw)
        fill_rect(buf, w, 25, 25, 4, 4, paw)
        fill_rect(buf, w, 33, 22, 4, 5, paw)
    elif species == "panda":
        fill_rect(buf, w, 20, 20, 8, 3, paw)

    # Ручки
    fill_rect(buf, w, 40, 16, 16, 16, paw if species == "panda" else fur)
    fill_rect(buf, w, 40, 28, 16, 4, paw)

    # Ушки
    ear_base = paw if species in ("panda", "cow") else fur
    fill_rect(buf, w, 0, 32, 10, 5, ear_base)
    fill_rect(buf, w, 12, 32, 10, 5, ear_base)
    if species != "cow":
        set_px(buf, w, 2, 34, ear_in)
        set_px(buf, w, 3, 34, ear_in)
        set_px(buf, w, 14, 34, ear_in)
        set_px(buf, w, 15, 34, ear_in)

    # Хвост
    fill_rect(buf, w, 24, 32, 12, 6, fur)
    tip_col = accent if species == "fox" else (paw if species == "wolf" else fur_soft)
    fill_rect(buf, w, 38, 32, 12, 6, tip_col)

    # Глаза, зрачок и веки
    fill_rect(buf, w, 0, 42, 8, 4, eye_main)
    fill_rect(buf, w, 1, 43, 3, 1, eye_hi)
    fill_rect(buf, w, 1, 45, 3, 1, eye_sh)
    fill_rect(buf, w, 10, 42, 4, 3, pupil)
    fill_rect(buf, w, 0, 48, 8, 4, fur)
    fill_rect(buf, w, 1, 51, 3, 1, fur_deep)
    fill_rect(buf, w, 10, 48, 8, 3, fur)
    fill_rect(buf, w, 11, 49, 3, 1, fur_soft)

    write_png(out_path, w, h, buf)

def build_spawn_egg(out_path: Path) -> None:
    w, h = 16, 16
    buf = [(0, 0, 0, 0)] * (w * h)
    outline = (12, 12, 15, 255)
    base = (22, 22, 28, 255)
    amber = (250, 214, 72, 255)
    cream = (244, 239, 228, 255)
    rows = {2: (6, 9), 3: (5, 10), 4: (4, 11), 5: (4, 11), 6: (3, 12), 7: (3, 12),
            8: (3, 12), 9: (3, 12), 10: (3, 12), 11: (4, 11), 12: (4, 11), 13: (5, 10)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            set_px(buf, w, x, y, outline if (y in (2, 13) or x in (x0, x1)) else base)
    for (x, y) in [(5, 6), (6, 6), (5, 7), (6, 7), (9, 6), (10, 6), (9, 7), (10, 7)]:
        set_px(buf, w, x, y, amber)
    for (x, y) in [(6, 10), (7, 10), (8, 10), (9, 10), (7, 11), (8, 11)]:
        set_px(buf, w, x, y, cream)
    write_png(out_path, w, h, buf)

DYE_PALETTE = [
    (234, 236, 240), (232, 128, 42), (194, 82, 184), (88, 174, 224),
    (238, 200, 56), (124, 198, 52), (238, 146, 176), (74, 78, 86),
    (162, 166, 172), (36, 152, 166), (136, 62, 182), (56, 82, 182),
    (128, 84, 52), (78, 124, 46), (184, 48, 48), (18, 18, 22),
]

if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    tex_dir = root / "src/main/resources/assets/borya/textures/entity"
    skins_dir = tex_dir / "skins"

    build_cat_skin(tex_dir / "borya.png", (18, 18, 22), light_accent=True)
    for idx, rgb in enumerate(DYE_PALETTE):
        build_cat_skin(tex_dir / f"borya_dye_{idx}.png", rgb, light_accent=(idx != 0))

    build_animal_skin(skins_dir / "fox.png", (218, 112, 38), (246, 242, 234), (44, 34, 30), (112, 214, 118), (26, 22, 24), (240, 214, 190), "fox")
    build_animal_skin(skins_dir / "wolf.png", (164, 168, 176), (228, 230, 234), (92, 96, 104), (104, 194, 245), (30, 30, 34), (196, 158, 166), "wolf")
    build_animal_skin(skins_dir / "rabbit.png", (236, 226, 212), (250, 246, 240), (248, 238, 228), (222, 112, 142), (238, 134, 158), (238, 156, 176), "rabbit")
    build_animal_skin(skins_dir / "panda.png", (242, 242, 244), (234, 236, 240), (24, 24, 28), (110, 182, 96), (24, 24, 28), (48, 48, 54), "panda")
    build_animal_skin(skins_dir / "sheep.png", (244, 238, 226), (226, 206, 184), (156, 136, 118), (108, 172, 232), (226, 146, 162), (226, 172, 182), "sheep")
    build_animal_skin(skins_dir / "cow.png", (240, 238, 232), (244, 212, 218), (64, 48, 38), (146, 102, 64), (228, 152, 168), (82, 68, 58), "cow")

    build_spawn_egg(root / "src/main/resources/assets/borya/textures/item/borya_spawn_egg.png")
    print("Generated all cat dye textures + 6 anthropomorphic animal skins.")
