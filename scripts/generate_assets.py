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

    fur = (24, 24, 30, 255)
    fur_soft = (36, 36, 44, 255)
    ear_inner = (166, 98, 112, 255)
    nose = (196, 118, 132, 255)
    cream = (232, 224, 206, 255)
    scarf = (192, 72, 68, 255)
    scarf_gold = (224, 178, 76, 255)
    satchel = (128, 86, 52, 255)
    satchel_dark = (94, 62, 36, 255)
    eye_amber = (242, 206, 78, 255)
    eye_glow = (255, 228, 115, 255)
    pupil = (14, 14, 18, 255)

    # Head (0,0 .. 32,16)
    fill_rect(buf, w, 0, 0, 32, 16, fur)
    fill_rect(buf, w, 8, 13, 8, 3, fur_soft)
    # Cute pink cat nose + little muzzle mark on front face (8,8..16,16)
    set_px(buf, w, 11, 13, nose)
    set_px(buf, w, 12, 13, nose)
    set_px(buf, w, 11, 14, cream)
    set_px(buf, w, 12, 14, cream)

    # Legs (0,16 .. 16,32) with cream paw tips
    fill_rect(buf, w, 0, 16, 16, 16, fur)
    fill_rect(buf, w, 0, 29, 16, 3, cream)

    # Body (16,16 .. 40,32) with chest tuft and scarf
    fill_rect(buf, w, 16, 16, 24, 16, fur)
    fill_rect(buf, w, 20, 20, 8, 2, scarf)
    fill_rect(buf, w, 32, 20, 8, 2, scarf)
    fill_rect(buf, w, 23, 22, 2, 4, cream)
    set_px(buf, w, 23, 21, scarf_gold)
    set_px(buf, w, 24, 21, scarf_gold)

    # Arms (40,16 .. 56,32) with cream paw tips
    fill_rect(buf, w, 40, 16, 16, 16, fur)
    fill_rect(buf, w, 40, 29, 16, 3, cream)

    # Backpack satchel (texOffs(0, 32), 6x7x3)
    fill_rect(buf, w, 0, 32, 18, 10, satchel)
    fill_rect(buf, w, 3, 32, 6, 3, satchel_dark)
    set_px(buf, w, 5, 35, scarf_gold)
    set_px(buf, w, 6, 35, scarf_gold)

    # Ears (texOffs(20, 32) and (30, 32))
    fill_rect(buf, w, 20, 32, 10, 6, fur)
    fill_rect(buf, w, 22, 34, 2, 2, ear_inner)
    fill_rect(buf, w, 30, 32, 10, 6, fur)
    fill_rect(buf, w, 32, 34, 2, 2, ear_inner)

    # Tail (texOffs(20, 40), 2x2x6)
    fill_rect(buf, w, 20, 40, 16, 8, fur)
    fill_rect(buf, w, 22, 40, 2, 2, cream)

    # Eye sclera background (texOffs(0, 46), 3x3x1)
    fill_rect(buf, w, 0, 46, 8, 5, eye_amber)
    set_px(buf, w, 1, 47, eye_glow)
    set_px(buf, w, 2, 47, eye_glow)

    # Pupil (texOffs(10, 46), 1x2x1)
    fill_rect(buf, w, 10, 46, 4, 4, pupil)

    # Eyelid (texOffs(0, 52), 3x2x1)
    fill_rect(buf, w, 0, 52, 8, 4, fur)

    write_png(out_path, w, h, buf)


def build_spawn_egg(out_path: Path) -> None:
    w, h = 16, 16
    transparent = (0, 0, 0, 0)
    buf = [transparent] * (w * h)
    outline = (14, 14, 18, 255)
    base = (28, 28, 36, 255)
    amber = (242, 206, 78, 255)
    scarf = (192, 72, 68, 255)
    rows = {2: (6, 9), 3: (5, 10), 4: (4, 11), 5: (4, 11), 6: (3, 12), 7: (3, 12),
            8: (3, 12), 9: (3, 12), 10: (3, 12), 11: (4, 11), 12: (4, 11), 13: (5, 10)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            set_px(buf, w, x, y, outline if (y in (2, 13) or x in (x0, x1)) else base)
    for (x, y) in [(5, 6), (6, 6), (5, 7), (6, 7), (9, 6), (10, 6), (9, 7), (10, 7)]:
        set_px(buf, w, x, y, amber)
    for (x, y) in [(5, 10), (6, 10), (7, 10), (8, 10), (9, 10), (10, 10)]:
        set_px(buf, w, x, y, scarf)
    write_png(out_path, w, h, buf)


if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    build_borya_skin(root / "src/main/resources/assets/borya/textures/entity/borya.png")
    build_spawn_egg(root / "src/main/resources/assets/borya/textures/item/borya_spawn_egg.png")
    print("Generated cat-spirit textures for Borya v1.1.0.")
