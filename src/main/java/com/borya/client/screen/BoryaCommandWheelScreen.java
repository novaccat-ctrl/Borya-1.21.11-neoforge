package com.borya.client.screen;

import com.borya.client.BoryaClientCache;
import com.borya.networking.BoryaCommandPayload;
import com.borya.networking.BoryaCommandPayload.CommandType;
import com.borya.networking.BoryaSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

public final class BoryaCommandWheelScreen extends Screen {

    private enum Page {
        MAIN,
        ASK
    }

    private record WheelEntry(int x, int y, int w, String label, ItemStack stack, Button button) {
    }

    private final int entityId;
    private Page page = Page.MAIN;
    private final List<WheelEntry> entries = new ArrayList<>();

    public BoryaCommandWheelScreen(int entityId) {
        super(Component.literal("Команды Бори"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        super.init();
        this.entries.clear();
        int cx = this.width / 2;
        int cy = this.height / 2;
        BoryaSyncPayload sync = BoryaClientCache.getLastSync();

        // Адаптивная ширина и отступы, чтобы колесо не обрезалось при GUI Scale 4 / 1280x720
        int sideW = Math.min(132, Math.max(96, (this.width / 2) - 66));
        int centerW = Math.min(132, Math.max(108, this.width - 20));
        int rightX = Math.min(this.width - sideW - 6, cx + 62);
        int leftX = Math.max(6, cx - 62 - sideW);

        if (this.page == Page.MAIN) {
            addWheelBtn(cx - centerW / 2, Math.max(8, cy - 92), centerW, "Иди за мной", CommandType.FOLLOW, Items.LEAD.getDefaultInstance(), null);
            addPageBtn(rightX, cy - 50, sideW, "Попросить… ›", Page.ASK, Items.CHEST.getDefaultInstance());
            addWheelBtn(rightX, cy - 8, sideW, "Приключение!", CommandType.ADVENTURE_TOGETHER, Items.IRON_SWORD.getDefaultInstance(), "Отправиться вместе и поднять дружбу");
            addWheelBtn(rightX, cy + 34, sideW, "Отдыхай / Спи", CommandType.REST, Items.CLOCK.getDefaultInstance(), null);
            addWheelBtn(cx - centerW / 2, Math.min(this.height - 46, cy + 72), centerW, "Это твоя кровать", CommandType.MARK_BED, Items.RED_BED.getDefaultInstance(), "Наведи прицел на кровать, чтобы Боря запомнил дом");
            addWheelBtn(cx - centerW / 2, Math.min(this.height - 24, cy + 96), centerW, "Рюкзак Бори", CommandType.OPEN_INVENTORY, Items.CHEST.getDefaultInstance(), null);
            addWheelBtn(leftX, cy + 34, sideW, "Ждать здесь", CommandType.WAIT, Items.STICK.getDefaultInstance(), null);
            addWheelBtn(leftX, cy - 8, sideW, "Иди домой", CommandType.RETURN_HOME, Items.OAK_DOOR.getDefaultInstance(), null);
            addOpenHubBtn(leftX, cy - 50, sideW, "Профиль / Навыки", Items.BOOK.getDefaultInstance());
        } else {
            addWheelBtn(cx - centerW / 2, Math.max(8, cy - 92), centerW, "Добудь дерева", CommandType.CHOP_WOOD, Items.OAK_LOG.getDefaultInstance(), null);

            boolean hasPick = sync == null || sync.hasPickaxe();
            Button mineBtn = addWheelBtn(rightX, cy - 42, sideW, "Сходи в шахту", CommandType.MINE_ORE, Items.IRON_PICKAXE.getDefaultInstance(),
                    hasPick ? "Добудет открытую руду неподалёку" : "Нужна кирка в рюкзаке Бори!");
            if (!hasPick) {
                mineBtn.active = false;
            }

            addWheelBtn(rightX, cy + 12, sideW, "Собери урожай", CommandType.HELP, Items.WHEAT.getDefaultInstance(), "Соберёт спелые грядки и досадит семена");
            addWheelBtn(leftX, cy - 42, sideW, "Покорми зверей", CommandType.FEED_ANIMALS, Items.CARROT.getDefaultInstance(), "Покормит скот, если в рюкзаке есть пшеница или морковь");
            addWheelBtn(leftX, cy + 12, sideW, "Погуляй вокруг", CommandType.EXPLORE, Items.COMPASS.getDefaultInstance(), null);
            addPageBtn(cx - centerW / 2, Math.min(this.height - 26, cy + 68), centerW, "‹ Назад", Page.MAIN, Items.ARROW.getDefaultInstance());
        }
    }

    private Button addWheelBtn(int x, int y, int w, String label, CommandType cmd, ItemStack icon, String tooltipText) {
        Button btn = Button.builder(Component.empty(), b -> {
            ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, cmd, ""));
            this.onClose();
        }).bounds(x, y, w, 20).build();
        if (tooltipText != null && !tooltipText.isEmpty()) {
            btn.setTooltip(Tooltip.create(Component.literal(tooltipText)));
        }
        this.addRenderableWidget(btn);
        this.entries.add(new WheelEntry(x, y, w, label, icon, btn));
        return btn;
    }

    private void addPageBtn(int x, int y, int w, String label, Page target, ItemStack icon) {
        Button btn = Button.builder(Component.empty(), b -> {
            this.page = target;
            this.rebuildWidgets();
        }).bounds(x, y, w, 20).build();
        this.addRenderableWidget(btn);
        this.entries.add(new WheelEntry(x, y, w, label, icon, btn));
    }

    private void addOpenHubBtn(int x, int y, int w, String label, ItemStack icon) {
        Button btn = Button.builder(Component.empty(), b -> {
            ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.REQUEST_SYNC, ""));
            Minecraft.getInstance().setScreen(new BoryaHubScreen(this.entityId, BoryaHubScreen.Tab.PROFILE));
        }).bounds(x, y, w, 20).build();
        this.addRenderableWidget(btn);
        this.entries.add(new WheelEntry(x, y, w, label, icon, btn));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int cx = this.width / 2;
        int cy = this.height / 2;

        graphics.fill(cx - 52, cy - 22, cx + 52, cy + 22, 0xE6181A22);
        drawBevel(graphics, cx - 52, cy - 22, 104, 44, 0xFFD2A44E, 0xFF5C431C);
        graphics.drawCenteredString(this.font, this.page == Page.MAIN ? "Боря (R)" : "Попросить…", cx, cy - 10, 0xFFF7D87A);
        BoryaSyncPayload sync = BoryaClientCache.getLastSync();
        if (sync != null) {
            String sub = sync.stateName().length() <= 14 ? sync.stateName() : sync.stateName().substring(0, 13) + "…";
            graphics.drawCenteredString(this.font, sub, cx, cy + 4, 0xFFAEE2FF);
        }

        super.render(graphics, mouseX, mouseY, partialTick);

        for (WheelEntry entry : this.entries) {
            graphics.renderItem(entry.stack(), entry.x() + 3, entry.y() + 2);
            int maxTextW = Math.max(20, entry.w() - 26);
            String label = entry.label();
            if (this.font.width(label) > maxTextW) {
                label = this.font.plainSubstrByWidth(label, maxTextW - 6) + "…";
            }
            int color = entry.button().active ? 0xFFFFFFFF : 0xFF8C929C;
            graphics.drawString(this.font, label, entry.x() + 22, entry.y() + 6, color);
        }
    }

    private static void drawBevel(GuiGraphics g, int x, int y, int w, int h, int light, int dark) {
        g.fill(x, y, x + w, y + 1, light);
        g.fill(x, y, x + 1, y + h, light);
        g.fill(x, y + h - 1, x + w, y + h, dark);
        g.fill(x + w - 1, y, x + w, y + h, dark);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
