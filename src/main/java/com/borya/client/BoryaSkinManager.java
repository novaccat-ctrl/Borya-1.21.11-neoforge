package com.borya.client;

import com.borya.BoryaMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class BoryaSkinManager {

    public record SkinEntry(String id, String displayName, boolean custom) {
    }

    private static final Identifier CAT_BASE =
            Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "textures/entity/borya.png");
    private static final Identifier[] CAT_DYES = new Identifier[16];

    private static final Map<String, Identifier> BUILTIN_MAP = Map.of(
            "fox", Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "textures/entity/skins/fox.png"),
            "wolf", Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "textures/entity/skins/wolf.png"),
            "rabbit", Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "textures/entity/skins/rabbit.png"),
            "panda", Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "textures/entity/skins/panda.png"),
            "sheep", Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "textures/entity/skins/sheep.png"),
            "cow", Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "textures/entity/skins/cow.png")
    );

    private static final List<SkinEntry> BUILTIN_LIST = List.of(
            new SkinEntry("borya", "Кот Боря", false),
            new SkinEntry("fox", "Лисичка", false),
            new SkinEntry("wolf", "Волчок", false),
            new SkinEntry("rabbit", "Кролик", false),
            new SkinEntry("panda", "Панда", false),
            new SkinEntry("sheep", "Овечка", false),
            new SkinEntry("cow", "Коровка", false)
    );

    private static final Map<String, Identifier> CUSTOM_CACHE = new HashMap<>();
    private static final List<SkinEntry> CUSTOM_LIST = new ArrayList<>();
    private static boolean scannedOnce = false;

    static {
        for (int i = 0; i < 16; i++) {
            CAT_DYES[i] = Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "textures/entity/borya_dye_" + i + ".png");
        }
    }

    private BoryaSkinManager() {
    }

    public static Path getCustomSkinsDir() {
        return FMLPaths.CONFIGDIR.get().resolve("borya").resolve("skins");
    }

    public static void reloadCustomSkins() {
        scannedOnce = true;
        CUSTOM_LIST.clear();
        Path dir = getCustomSkinsDir();
        try {
            Files.createDirectories(dir);
            try (var stream = Files.list(dir)) {
                List<Path> files = stream
                        .filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                        .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                        .toList();
                for (Path file : files) {
                    String fileName = file.getFileName().toString();
                    String id = "custom:" + fileName;
                    String label = fileName.substring(0, fileName.length() - 4);
                    if (label.length() > 16) {
                        label = label.substring(0, 15) + "…";
                    }
                    CUSTOM_LIST.add(new SkinEntry(id, label, true));
                    ensureLoaded(id, file);
                }
            }
        } catch (IOException e) {
            BoryaMod.LOGGER.warn("Failed to scan custom Borya skins in {}", dir, e);
        }
    }

    public static List<SkinEntry> getAllSkins() {
        if (!scannedOnce) {
            reloadCustomSkins();
        }
        List<SkinEntry> all = new ArrayList<>(BUILTIN_LIST.size() + CUSTOM_LIST.size());
        all.addAll(BUILTIN_LIST);
        all.addAll(CUSTOM_LIST);
        return all;
    }

    public static Identifier resolveTexture(String skinId, int dyeColor) {
        if (skinId != null && skinId.startsWith("custom:")) {
            if (!scannedOnce) {
                reloadCustomSkins();
            }
            Identifier cached = CUSTOM_CACHE.get(skinId);
            if (cached != null) {
                return cached;
            }
            Path candidate = getCustomSkinsDir().resolve(skinId.substring("custom:".length()));
            if (Files.isRegularFile(candidate)) {
                Identifier loaded = ensureLoaded(skinId, candidate);
                if (loaded != null) {
                    return loaded;
                }
            }
        }
        if (skinId != null && BUILTIN_MAP.containsKey(skinId)) {
            return BUILTIN_MAP.get(skinId);
        }
        if (dyeColor >= 0 && dyeColor < CAT_DYES.length) {
            return CAT_DYES[dyeColor];
        }
        return CAT_BASE;
    }

    private static Identifier ensureLoaded(String skinId, Path file) {
        Identifier existing = CUSTOM_CACHE.get(skinId);
        if (existing != null) {
            return existing;
        }
        try (InputStream in = Files.newInputStream(file)) {
            NativeImage raw = NativeImage.read(in);
            NativeImage image = normalizeSkinImage(raw);
            String rawName = file.getFileName().toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
            String key = Integer.toHexString(skinId.hashCode()) + "_" + rawName;
            Identifier id = Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "dynamic_skin/" + key);
            DynamicTexture tex = new DynamicTexture(() -> "borya_skin_" + key, image);
            Minecraft.getInstance().getTextureManager().register(id, tex);
            CUSTOM_CACHE.put(skinId, id);
            return id;
        } catch (Exception e) {
            BoryaMod.LOGGER.warn("Could not load custom skin PNG {}: {}", file, e.getMessage());
            return null;
        }
    }

    private static NativeImage normalizeSkinImage(NativeImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        // Если PNG из HumanPlayerMobs имеет размер 256x256 (или 128x128), но скин 64x64 лежит в левом верхнем углу
        if (w >= 128 && h >= 128) {
            boolean rightTopEmpty = true;
            for (int y = 0; y < 32 && rightTopEmpty; y++) {
                for (int x = 64; x < Math.min(w, 128); x++) {
                    if ((src.getPixel(x, y) >>> 24) != 0) {
                        rightTopEmpty = false;
                        break;
                    }
                }
            }
            if (rightTopEmpty) {
                NativeImage cropped = new NativeImage(64, 64, true);
                for (int y = 0; y < 64; y++) {
                    for (int x = 0; x < 64; x++) {
                        cropped.setPixel(x, y, src.getPixel(x, y));
                    }
                }
                src.close();
                return cropped;
            }
        }
        // Старые 64x32 скины переносим в формат 64x64 (копируем правую руку и ногу на левую сторону)
        if (w == 64 && h == 32) {
            NativeImage upgraded = new NativeImage(64, 64, true);
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 64; x++) {
                    upgraded.setPixel(x, y, src.getPixel(x, y));
                }
            }
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    upgraded.setPixel(16 + x, 48 + y, src.getPixel(x, 16 + y));
                    upgraded.setPixel(32 + x, 48 + y, src.getPixel(40 + x, 16 + y));
                }
            }
            src.close();
            return upgraded;
        }
        return src;
    }
}
