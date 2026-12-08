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

def clamp_rgb(r, g, b, a=255):
    return (max(0, min(255, int(r))), max(0, min(255, int(g))), max(0, min(255, int(b))), a)

def shade(rgb, factor):
    return clamp_rgb(rgb[0] * factor, rgb[1] * factor, rgb[2] * factor)

def tint(rgb, amt):
    return clamp_rgb(rgb[0] + (255 - rgb[0]) * amt, rgb[1] + (255 - rgb[1]) * amt, rgb[2] + (255 - rgb[2]) * amt)

def draw_box_uv(buf, w, x, y, dx, dy, dz, col_main, col_dark=None, col_top=None):
    if col_dark is None:
        col_dark = shade(col_main, 0.84)
    if col_top is None:
        col_top = tint(col_main, 0.12)
    # Top & bottom
    fill_rect(buf, w, x + dz, y, dx, dz, col_top)
    fill_rect(buf, w, x + dz + dx, y, dx, dz, col_dark)
    # Sides: right, front, left, back
    fill_rect(buf, w, x, y + dz, dz, dy, col_dark)
    fill_rect(buf, w, x + dz, y + dz, dx, dy, col_main)
    fill_rect(buf, w, x + dz + dx, y + dz, dz, dy, col_dark)
    fill_rect(buf, w, x + dz + dx + dz, y + dz, dx, dy, col_dark)

def build_cat_skin(out_path: Path, base_rgb: tuple[int, int, int], light_accent: bool = True) -> None:
    w, h = 64, 64
    buf = [(0, 0, 0, 0)] * (w * h)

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

def build_humanoid_animal_skin(
    out_path: Path,
    skin_rgb: tuple[int, int, int],
    hair_rgb: tuple[int, int, int],
    eye_rgb: tuple[int, int, int],
    top_rgb: tuple[int, int, int],
    trim_rgb: tuple[int, int, int],
    pants_rgb: tuple[int, int, int],
    boots_rgb: tuple[int, int, int],
    ear_rgb: tuple[int, int, int],
    ear_in_rgb: tuple[int, int, int],
    tail_rgb: tuple[int, int, int],
    tail_tip_rgb: tuple[int, int, int],
    species: str
) -> None:
    w, h = 64, 64
    buf = [(0, 0, 0, 0)] * (w * h)

    skin = clamp_rgb(*skin_rgb)
    skin_sh = shade(skin, 0.90)
    blush = (242, 168, 178, 255)
    hair = clamp_rgb(*hair_rgb)
    hair_dark = shade(hair, 0.78)
    hair_hi = tint(hair, 0.22)
    eye = clamp_rgb(*eye_rgb)
    eye_dark = shade(eye, 0.60)
    white = (252, 252, 254, 255)
    lash = (42, 32, 36, 255)

    top = clamp_rgb(*top_rgb)
    top_dark = shade(top, 0.80)
    trim = clamp_rgb(*trim_rgb)
    pants = clamp_rgb(*pants_rgb)
    boots = clamp_rgb(*boots_rgb)

    # 1. Голова (0,0) - стандартная 64x64 развёртка игрока
    draw_box_uv(buf, w, 0, 0, 8, 8, 8, skin, skin_sh, hair)
    # Волосы: макушка, затылок, виски и верх лба
    fill_rect(buf, w, 8, 0, 8, 8, hair)
    fill_rect(buf, w, 9, 1, 6, 2, hair_hi)
    fill_rect(buf, w, 24, 8, 8, 8, hair)
    fill_rect(buf, w, 25, 13, 6, 3, hair_dark)
    fill_rect(buf, w, 0, 8, 8, 4, hair)
    fill_rect(buf, w, 16, 8, 8, 4, hair)
    fill_rect(buf, w, 0, 12, 4, 4, hair_dark)
    fill_rect(buf, w, 20, 12, 4, 4, hair_dark)
    fill_rect(buf, w, 8, 8, 8, 2, hair)
    # Детали лица (x=8..15, y=8..15)
    set_px(buf, w, 9, 10, hair_dark)
    set_px(buf, w, 10, 10, hair_dark)
    set_px(buf, w, 13, 10, hair_dark)
    set_px(buf, w, 14, 10, hair_dark)
    # Большие аниме-глаза 2x2 на лице (белок+зрачок+блик)
    set_px(buf, w, 9, 11, white)
    set_px(buf, w, 10, 11, eye_dark)
    set_px(buf, w, 9, 12, eye)
    set_px(buf, w, 10, 12, eye_dark)
    set_px(buf, w, 10, 11, white)  # блик
    set_px(buf, w, 13, 11, eye_dark)
    set_px(buf, w, 14, 11, white)
    set_px(buf, w, 13, 12, eye_dark)
    set_px(buf, w, 14, 12, eye)
    set_px(buf, w, 13, 11, white)  # блик
    # Румянец и аккуратный носик/улыбка
    set_px(buf, w, 8, 13, blush)
    set_px(buf, w, 15, 13, blush)
    set_px(buf, w, 11, 13, skin_sh)
    set_px(buf, w, 12, 13, skin_sh)
    set_px(buf, w, 11, 14, lash)
    set_px(buf, w, 12, 14, lash)

    # 2. Второй слой головы / Чёлка и локоны (32,0)
    fill_rect(buf, w, 40, 0, 8, 8, hair)
    fill_rect(buf, w, 41, 1, 6, 2, hair_hi)
    fill_rect(buf, w, 56, 8, 8, 8, hair)
    fill_rect(buf, w, 32, 8, 8, 6, hair)
    fill_rect(buf, w, 48, 8, 8, 6, hair)
    # Чёлка на лбу (y=8..10)
    fill_rect(buf, w, 40, 8, 8, 2, hair)
    set_px(buf, w, 40, 10, hair_dark)
    set_px(buf, w, 43, 10, hair_hi)
    set_px(buf, w, 44, 10, hair)
    set_px(buf, w, 47, 10, hair_dark)
    if species == "cow":
        # Пятнышко на волосах
        fill_rect(buf, w, 41, 2, 3, 2, hair_dark)
        fill_rect(buf, w, 40, 8, 2, 2, trim)
    elif species == "panda":
        # Две милые шишки-пучки по бокам
        fill_rect(buf, w, 34, 6, 3, 3, hair_dark)
        fill_rect(buf, w, 51, 6, 3, 3, hair_dark)

    # 3. Тело (16,16) + Второй слой куртки/шарфа/жилетки (16,32)
    draw_box_uv(buf, w, 16, 16, 8, 12, 4, top, top_dark, trim)
    # Воротник/галстук/шарфик на груди
    fill_rect(buf, w, 22, 20, 4, 2, trim)
    fill_rect(buf, w, 23, 22, 2, 4, trim)
    # Пояс
    fill_rect(buf, w, 20, 29, 8, 1, boots)
    fill_rect(buf, w, 23, 29, 2, 1, trim)

    # Jacket 2-й слой (16,32) — воротничок/накидка/манжет
    fill_rect(buf, w, 20, 36, 8, 3, trim)
    fill_rect(buf, w, 22, 39, 4, 2, top_dark)
    fill_rect(buf, w, 20, 46, 8, 2, trim)
    fill_rect(buf, w, 32, 36, 8, 4, top_dark)
    if species == "cow":
        fill_rect(buf, w, 21, 40, 2, 4, pants)
        fill_rect(buf, w, 25, 40, 2, 4, pants)
    elif species == "fox":
        # Белый пушистый шарф/воротник как у кицунэ
        fill_rect(buf, w, 20, 36, 8, 2, white)
        fill_rect(buf, w, 22, 38, 4, 2, trim)

    # 4. Руки: Правая (40,16 + рукав 40,32) и Левая (32,48 + рукав 48,48)
    for ax, ay, sx, sy in [(40, 16, 40, 32), (32, 48, 48, 48)]:
        draw_box_uv(buf, w, ax, ay, 4, 12, 4, top, top_dark, top)
        # Кисти рук (нижние 3 пикселя цвета кожи)
        fill_rect(buf, w, ax, ay + 13, 16, 3, skin)
        fill_rect(buf, w, ax + 4, ay + 12, 4, 4, skin)
        # Манжеты на 2-м слое рукава
        fill_rect(buf, w, sx, sy + 10, 16, 3, trim)

    # 5. Ноги: Правая (0,16 + 0,32) и Левая (16,48 + 0,48)
    for lx, ly, px, py in [(0, 16, 0, 32), (16, 48, 0, 48)]:
        draw_box_uv(buf, w, lx, ly, 4, 12, 4, pants, shade(pants, 0.85), pants)
        # Сапожки / носочки снизу
        fill_rect(buf, w, lx, ly + 12, 16, 4, boots)
        fill_rect(buf, w, lx + 4, ly + 12, 4, 4, boots)
        fill_rect(buf, w, lx + 8, ly, 4, 4, boots)
        # Отвороты сапожек на 2-м слое
        fill_rect(buf, w, px, py + 10, 16, 2, trim)

    # 6. Ушки и хвостик в СВОБОДНОЙ колонке UV (56..64, 16..48) — 100% не пересекается со скином игрока!
    ear_c = clamp_rgb(*ear_rgb)
    ear_i = clamp_rgb(*ear_in_rgb)
    tail_c = clamp_rgb(*tail_rgb)
    tail_t = clamp_rgb(*tail_tip_rgb)

    # Ушки (56, 16) размер 2x3x1 -> UV 6x4
    fill_rect(buf, w, 56, 16, 6, 4, ear_c)
    set_px(buf, w, 57, 17, ear_i)
    set_px(buf, w, 58, 17, ear_i)
    set_px(buf, w, 57, 18, ear_i)
    # Второе ушко (56, 21)
    fill_rect(buf, w, 56, 21, 6, 4, ear_c)
    set_px(buf, w, 57, 22, ear_i)
    set_px(buf, w, 58, 22, ear_i)
    set_px(buf, w, 58, 23, ear_i)
    # Хвост основание (56, 26) размер 2x2x2 -> UV 8x4
    fill_rect(buf, w, 56, 26, 8, 4, tail_c)
    # Хвост кончик (56, 32) размер 2x2x2 -> UV 8x4
    fill_rect(buf, w, 56, 32, 8, 4, tail_t)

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

    # Человекоподобные милые персонажи в стиле игрока
    build_humanoid_animal_skin(
        skins_dir / "fox.png",
        skin_rgb=(252, 225, 204), hair_rgb=(224, 112, 42), eye_rgb=(72, 178, 96),
        top_rgb=(196, 56, 56), trim_rgb=(246, 238, 224), pants_rgb=(54, 44, 52), boots_rgb=(74, 44, 34),
        ear_rgb=(224, 112, 42), ear_in_rgb=(246, 214, 190), tail_rgb=(224, 112, 42), tail_tip_rgb=(248, 244, 238),
        species="fox"
    )
    build_humanoid_animal_skin(
        skins_dir / "wolf.png",
        skin_rgb=(246, 220, 202), hair_rgb=(162, 168, 180), eye_rgb=(76, 168, 238),
        top_rgb=(54, 72, 108), trim_rgb=(218, 224, 234), pants_rgb=(42, 48, 62), boots_rgb=(36, 38, 46),
        ear_rgb=(146, 152, 164), ear_in_rgb=(210, 164, 174), tail_rgb=(146, 152, 164), tail_tip_rgb=(228, 232, 238),
        species="wolf"
    )
    build_humanoid_animal_skin(
        skins_dir / "rabbit.png",
        skin_rgb=(254, 230, 214), hair_rgb=(242, 222, 188), eye_rgb=(224, 96, 138),
        top_rgb=(176, 148, 218), trim_rgb=(250, 242, 246), pants_rgb=(82, 74, 102), boots_rgb=(198, 142, 164),
        ear_rgb=(242, 226, 206), ear_in_rgb=(244, 164, 186), tail_rgb=(248, 244, 240), tail_tip_rgb=(248, 244, 240),
        species="rabbit"
    )
    build_humanoid_animal_skin(
        skins_dir / "panda.png",
        skin_rgb=(252, 226, 208), hair_rgb=(240, 240, 244), eye_rgb=(88, 168, 78),
        top_rgb=(96, 168, 76), trim_rgb=(246, 244, 236), pants_rgb=(38, 40, 48), boots_rgb=(28, 30, 36),
        ear_rgb=(32, 32, 38), ear_in_rgb=(92, 92, 102), tail_rgb=(32, 32, 38), tail_tip_rgb=(240, 240, 244),
        species="panda"
    )
    build_humanoid_animal_skin(
        skins_dir / "sheep.png",
        skin_rgb=(254, 228, 210), hair_rgb=(246, 240, 228), eye_rgb=(88, 156, 226),
        top_rgb=(122, 178, 224), trim_rgb=(250, 246, 238), pants_rgb=(74, 92, 122), boots_rgb=(112, 86, 72),
        ear_rgb=(244, 238, 226), ear_in_rgb=(236, 166, 182), tail_rgb=(246, 240, 228), tail_tip_rgb=(246, 240, 228),
        species="sheep"
    )
    build_humanoid_animal_skin(
        skins_dir / "cow.png",
        skin_rgb=(250, 222, 200), hair_rgb=(134, 86, 56), eye_rgb=(126, 82, 46),
        top_rgb=(242, 236, 228), trim_rgb=(214, 72, 72), pants_rgb=(66, 98, 152), boots_rgb=(68, 48, 36),
        ear_rgb=(122, 84, 58), ear_in_rgb=(232, 158, 172), tail_rgb=(122, 84, 58), tail_tip_rgb=(42, 36, 34),
        species="cow"
    )

    build_spawn_egg(root / "src/main/resources/assets/borya/textures/item/borya_spawn_egg.png")
    print("Generated detailed humanoid animal skins + cat dyes.")
