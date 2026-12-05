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


def build_borya_skin(out_path: Path) -> None:
    w, h = 64, 64
    transparent = (0, 0, 0, 0)
    buf = [transparent] * (w * h)
    skin = (232, 191, 158, 255)
    skin_shade = (210, 165, 132, 255)
    hair = (74, 52, 38, 255)
    hair_dark = (54, 37, 27, 255)
    eye_white = (245, 248, 252, 255)
    eye_iris = (46, 118, 168, 255)
    hood = (56, 86, 108, 255)
    hood_trim = (214, 164, 78, 255)
    cloak = (62, 98, 122, 255)
    cloak_dark = (45, 73, 94, 255)
    scarf = (196, 84, 68, 255)
    belt = (92, 62, 42, 255)
    pants = (58, 64, 78, 255)
    boots = (76, 52, 36, 255)
    pack = (138, 96, 58, 255)
    pack_dark = (104, 70, 40, 255)
    pack_strap = (206, 168, 96, 255)

    fill_rect(buf, w, 0, 0, 32, 16, hair)
    fill_rect(buf, w, 8, 8, 8, 8, skin)
    fill_rect(buf, w, 8, 8, 8, 2, hair)
    set_px(buf, w, 8, 10, hair_dark)
    set_px(buf, w, 15, 10, hair_dark)
    set_px(buf, w, 9, 12, eye_white)
    set_px(buf, w, 10, 12, eye_iris)
    set_px(buf, w, 13, 12, eye_iris)
    set_px(buf, w, 14, 12, eye_white)
    set_px(buf, w, 11, 14, skin_shade)
    set_px(buf, w, 12, 14, skin_shade)
    fill_rect(buf, w, 40, 0, 8, 8, hood)
    fill_rect(buf, w, 32, 8, 8, 8, hood)
    fill_rect(buf, w, 48, 8, 8, 8, hood)
    fill_rect(buf, w, 56, 8, 8, 8, hood)
    fill_rect(buf, w, 40, 8, 8, 2, hood)
    fill_rect(buf, w, 40, 9, 8, 1, hood_trim)
    fill_rect(buf, w, 0, 16, 16, 16, pants)
    fill_rect(buf, w, 0, 28, 16, 4, boots)
    fill_rect(buf, w, 4, 16, 4, 4, cloak_dark)
    fill_rect(buf, w, 16, 16, 24, 16, cloak)
    fill_rect(buf, w, 20, 20, 8, 2, scarf)
    fill_rect(buf, w, 32, 20, 8, 2, scarf)
    fill_rect(buf, w, 16, 27, 24, 2, belt)
    set_px(buf, w, 23, 27, hood_trim)
    set_px(buf, w, 24, 27, hood_trim)
    fill_rect(buf, w, 40, 16, 16, 16, cloak_dark)
    fill_rect(buf, w, 40, 28, 16, 4, skin)
    fill_rect(buf, w, 40, 27, 16, 1, hood_trim)
    fill_rect(buf, w, 0, 32, 18, 11, pack)
    fill_rect(buf, w, 3, 32, 6, 3, pack_dark)
    fill_rect(buf, w, 3, 35, 6, 1, pack_strap)
    fill_rect(buf, w, 12, 35, 6, 1, pack_strap)
    set_px(buf, w, 5, 37, hood_trim)
    set_px(buf, w, 6, 37, hood_trim)
    write_png(out_path, w, h, buf)


def build_spawn_egg(out_path: Path) -> None:
    w, h = 16, 16
    transparent = (0, 0, 0, 0)
    buf = [transparent] * (w * h)
    outline = (28, 42, 54, 255)
    base = (62, 98, 122, 255)
    highlight = (92, 140, 170, 255)
    spot = (196, 84, 68, 255)
    gold = (214, 164, 78, 255)
    rows = {2: (6, 9), 3: (5, 10), 4: (4, 11), 5: (4, 11), 6: (3, 12), 7: (3, 12),
            8: (3, 12), 9: (3, 12), 10: (3, 12), 11: (4, 11), 12: (4, 11), 13: (5, 10)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            set_px(buf, w, x, y, outline if (y in (2, 13) or x in (x0, x1)) else base)
    for (x, y) in [(5, 5), (6, 4), (6, 5), (5, 6), (5, 7)]:
        set_px(buf, w, x, y, highlight)
    for (x, y) in [(9, 6), (10, 6), (10, 7), (7, 10), (8, 10), (8, 11)]:
        set_px(buf, w, x, y, spot)
    for (x, y) in [(6, 8), (7, 8), (8, 8), (9, 8)]:
        set_px(buf, w, x, y, gold)
    write_png(out_path, w, h, buf)


if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    build_borya_skin(root / "src/main/resources/assets/borya/textures/entity/borya.png")
    build_spawn_egg(root / "src/main/resources/assets/borya/textures/item/borya_spawn_egg.png")
    print("Generated textures for Borya.")
