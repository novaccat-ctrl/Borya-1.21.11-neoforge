package com.borya.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class BoryaSubtitleOverlay {

    private static final class Slot {
        String speaker;
        String line;
        int accentRgb;
        int ticksLeft;

        Slot(String speaker, String line, int accentRgb, int ticksLeft) {
            this.speaker = speaker;
            this.line = line;
            this.accentRgb = accentRgb;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final int MAX_SLOTS = 2;
    private static final int TTL_TICKS = 95;
    private static final List<Slot> SLOTS = new ArrayList<>();

    private BoryaSubtitleOverlay() {
    }

    public static synchronized void pushLine(String speaker, String key, String arg, String fallback, int accentRgb) {
        String line = fallback;
        if (key != null && !key.isEmpty() && I18n.exists(key)) {
            line = (arg == null || arg.isEmpty()) ? I18n.get(key) : I18n.get(key, arg);
        }
        if (line == null || line.isBlank()) {
            return;
        }
        String cleanSpeaker = (speaker == null || speaker.isBlank()) ? "Боря" : speaker;
        for (Slot s : SLOTS) {
            if (s.speaker.equals(cleanSpeaker)) {
                s.line = line;
                s.accentRgb = accentRgb;
                s.ticksLeft = TTL_TICKS;
                return;
            }
        }
        if (SLOTS.size() >= MAX_SLOTS) {
            SLOTS.remove(0);
        }
        SLOTS.add(new Slot(cleanSpeaker, line, accentRgb, TTL_TICKS));
    }

    public static synchronized void tick() {
        Iterator<Slot> it = SLOTS.iterator();
        while (it.hasNext()) {
            Slot s = it.next();
            s.ticksLeft--;
            if (s.ticksLeft <= 0) {
                it.remove();
            }
        }
    }

    public static synchronized void render(GuiGraphics g) {
        if (SLOTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        Font font = mc.font;
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        int y = screenH - 66;
        for (int i = SLOTS.size() - 1; i >= 0; i--) {
            Slot s = SLOTS.get(i);
            float alpha = s.ticksLeft < 15 ? Math.max(0.05F, s.ticksLeft / 15.0F) : 1.0F;
            int bgAlpha = (int) (175 * alpha);
            int txtAlpha = (int) (255 * alpha);

            String tag = "[" + s.speaker + "] ";
            String msg = s.line;
            int maxW = Math.min(340, screenW - 24);
            if (font.width(tag + msg) > maxW) {
                int avail = Math.max(40, maxW - font.width(tag) - 8);
                msg = font.plainSubstrByWidth(msg, avail) + "…";
            }

            int tagW = font.width(tag);
            int msgW = font.width(msg);
            int totalW = tagW + msgW;
            int x0 = (screenW - totalW) / 2 - 6;
            int x1 = (screenW + totalW) / 2 + 6;

            g.fill(x0, y - 3, x1, y + 11, (bgAlpha << 24) | 0x101218);
            int tagColor = (txtAlpha << 24) | (s.accentRgb & 0xFFFFFF);
            int msgColor = (txtAlpha << 24) | 0xF4F6FA;
            int textX = (screenW - totalW) / 2;
            g.drawString(font, tag, textX, y, tagColor, true);
            g.drawString(font, msg, textX + tagW, y, msgColor, true);

            y -= 17;
        }
    }
}
