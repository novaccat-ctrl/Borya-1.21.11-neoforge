package com.borya.client.screen;

import com.borya.networking.BoryaCommandPayload;
import com.borya.networking.BoryaCommandPayload.CommandType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class BoryaCommandWheelScreen extends Screen {

    private final int entityId;

    public BoryaCommandWheelScreen(int entityId) {
        super(Component.literal("Команды Бори"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width / 2;
        int cy = this.height / 2;

        addCmdBtn(cx - 60, cy - 88, 120, "Следовать", CommandType.FOLLOW);
        addCmdBtn(cx + 55, cy - 52, 120, "Отправиться со мной", CommandType.ADVENTURE_TOGETHER);
        addCmdBtn(cx + 75, cy - 10, 120, "Помочь по хозяйству", CommandType.HELP);
        addCmdBtn(cx + 55, cy + 32, 120, "Исследовать", CommandType.EXPLORE);
        addCmdBtn(cx - 60, cy + 68, 120, "Ждать здесь", CommandType.WAIT);
        addCmdBtn(cx - 175, cy + 32, 120, "Отдыхать", CommandType.REST);
        addCmdBtn(cx - 195, cy - 10, 120, "Домой", CommandType.RETURN_HOME);
        addCmdBtn(cx - 175, cy - 52, 120, "Это твоя кровать", CommandType.MARK_BED);
    }

    private void addCmdBtn(int x, int y, int w, String label, CommandType cmd) {
        this.addRenderableWidget(Button.builder(Component.literal(label), b -> {
            ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, cmd, ""));
            this.onClose();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        graphics.fill(cx - 48, cy - 14, cx + 48, cy + 14, 0xCC12161E);
        drawOutline(graphics, cx - 48, cy - 14, 96, 28, 0xFF5A8BB0);
        graphics.drawCenteredString(this.font, "Боря (R)", cx, cy - 4, 0xFFFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static void drawOutline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
