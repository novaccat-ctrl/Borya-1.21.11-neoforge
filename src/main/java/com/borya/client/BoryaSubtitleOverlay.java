package com.borya.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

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
        int maxW = Math.min(440, screenW - 20);
        for (int i = SLOTS.size() - 1; i >= 0; i--) {
            Slot s = SLOTS.get(i);
            float alpha = s.ticksLeft < 15 ? Math.max(0.05F, s.ticksLeft / 15.0F) : 1.0F;
            int bgAlpha = (int) (175 * alpha);
            int txtAlpha = (int) (255 * alpha);

            String tag = "[" + s.speaker + "] ";
            String full = tag + s.line;
            List<FormattedCharSequence> lines = font.split(Component.literal(full), maxW);
            int lineCount = Math.min(2, lines.size());

            int boxW = 0;
            for (int l = 0; l < lineCount; l++) {
                boxW = Math.max(boxW, font.width(lines.get(l)));
            }
            int boxH = lineCount * 10 + 4;
            int topY = y - (lineCount - 1) * 10;
            int x0 = (screenW - boxW) / 2 - 6;
            int x1 = (screenW + boxW) / 2 + 6;
            g.fill(x0, topY - 3, x1, topY + boxH - 1, (bgAlpha << 24) | 0x101218);

            int tagColor = (txtAlpha << 24) | (s.accentRgb & 0xFFFFFF);
            int msgColor = (txtAlpha << 24) | 0xF4F6FA;

            if (lineCount == 1) {
                int tagW = font.width(tag);
                int textX = (screenW - boxW) / 2;
                g.drawString(font, tag, textX, topY, tagColor, true);
                g.drawString(font, s.line, textX + tagW, topY, msgColor, true);
            } else {
                for (int l = 0; l < lineCount; l++) {
                    FormattedCharSequence seq = lines.get(l);
                    int lw = font.width(seq);
                    g.drawString(font, seq, (screenW - lw) / 2, topY + l * 10, l == 0 ? tagColor : msgColor, true);
                }
            }

            y = topY - 16;
        }
    }
}
