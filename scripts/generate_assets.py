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

    fur = (18, 18, 22, 255)
    fur_deep = (12, 12, 15, 255)
    fur_soft = (28, 28, 35, 255)
    ear_inner = (212, 124, 146, 255)
    nose = (232, 144, 162, 255)
    cream = (244, 239, 228, 255)
    cream_soft = (214, 206, 192, 255)

    eye_gold = (250, 214, 72, 255)
    eye_bright = (255, 240, 142, 255)
    eye_edge = (224, 174, 42, 255)
    pupil = (10, 10, 14, 255)

    # Голова котика (0,0 .. 32,16)
    fill_rect(buf, w, 0, 0, 32, 16, fur)
    fill_rect(buf, w, 8, 0, 8, 8, fur_soft)
    fill_rect(buf, w, 8, 13, 8, 3, fur_soft)
    # Носик и белые щёчки-усики
    set_px(buf, w, 11, 13, nose)
    set_px(buf, w, 12, 13, nose)
    set_px(buf, w, 9, 14, cream_soft)
    set_px(buf, w, 14, 14, cream_soft)
    set_px(buf, w, 11, 14, cream)
    set_px(buf, w, 12, 14, cream)

    # Ножки с белыми носочками
    fill_rect(buf, w, 0, 16, 16, 16, fur)
    fill_rect(buf, w, 0, 29, 16, 3, cream)
    fill_rect(buf, w, 0, 28, 16, 1, fur_soft)

    # Тело с милым белым галстучком-пятнышком на грудке
    fill_rect(buf, w, 16, 16, 24, 16, fur)
    fill_rect(buf, w, 32, 20, 8, 12, fur_deep)
    fill_rect(buf, w, 22, 20, 4, 2, cream)
    fill_rect(buf, w, 23, 22, 2, 4, cream)
    set_px(buf, w, 23, 26, cream_soft)

    # Передние лапки с белыми подушечками
    fill_rect(buf, w, 40, 16, 16, 16, fur)
    fill_rect(buf, w, 40, 29, 16, 3, cream)
    fill_rect(buf, w, 40, 28, 16, 1, fur_soft)

    # Левое ушко (0,32)
    fill_rect(buf, w, 0, 32, 10, 5, fur)
    set_px(buf, w, 2, 34, ear_inner)
    set_px(buf, w, 3, 34, ear_inner)
    set_px(buf, w, 2, 35, ear_inner)

    # Правое ушко (12,32)
    fill_rect(buf, w, 12, 32, 10, 5, fur)
    set_px(buf, w, 14, 34, ear_inner)
    set_px(buf, w, 15, 34, ear_inner)
    set_px(buf, w, 15, 35, ear_inner)

    # Хвостик (основание 24,32 + пушистый белый кончик 38,32)
    fill_rect(buf, w, 24, 32, 12, 6, fur)
    fill_rect(buf, w, 38, 32, 12, 6, fur)
    fill_rect(buf, w, 40, 32, 2, 2, cream)
    fill_rect(buf, w, 42, 34, 2, 2, cream)

    # Огромные милые глаза (0,42)
    fill_rect(buf, w, 0, 42, 8, 4, eye_gold)
    fill_rect(buf, w, 1, 43, 3, 1, eye_bright)
    fill_rect(buf, w, 1, 45, 3, 1, eye_edge)

    # Зрачок (10,42)
    fill_rect(buf, w, 10, 42, 4, 3, pupil)

    # Верхнее веко (0,48) и нижнее веко (10,48)
    fill_rect(buf, w, 0, 48, 8, 4, fur)
    fill_rect(buf, w, 1, 51, 3, 1, fur_deep)
    fill_rect(buf, w, 10, 48, 8, 3, fur)
    fill_rect(buf, w, 11, 49, 3, 1, fur_soft)

    write_png(out_path, w, h, buf)


def build_spawn_egg(out_path: Path) -> None:
    w, h = 16, 16
    transparent = (0, 0, 0, 0)
    buf = [transparent] * (w * h)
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


if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    build_borya_skin(root / "src/main/resources/assets/borya/textures/entity/borya.png")
    build_spawn_egg(root / "src/main/resources/assets/borya/textures/item/borya_spawn_egg.png")
    print("Generated Borya v1.4.0 cat textures.")
