package com.borya.client.screen;

import com.borya.client.BoryaClientCache;
import com.borya.networking.BoryaCommandPayload;
import com.borya.networking.BoryaCommandPayload.CommandType;
import com.borya.networking.BoryaSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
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

    private record WheelIcon(int x, int y, ItemStack stack) {
    }

    private final int entityId;
    private Page page = Page.MAIN;
    private final List<WheelIcon> icons = new ArrayList<>();

    public BoryaCommandWheelScreen(int entityId) {
        super(Component.literal("Команды Бори"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        super.init();
        this.icons.clear();
        int cx = this.width / 2;
        int cy = this.height / 2;
        BoryaSyncPayload sync = BoryaClientCache.getLastSync();

        if (this.page == Page.MAIN) {
            addWheelBtn(cx - 64, cy - 92, 128, "Иди за мной", CommandType.FOLLOW, Items.LEAD.getDefaultInstance());
            addPageBtn(cx + 68, cy - 50, 130, "Попросить… ›", Page.ASK, Items.CHEST.getDefaultInstance());
            addWheelBtn(cx + 76, cy - 8, 130, "Приключение!", CommandType.ADVENTURE_TOGETHER, Items.IRON_SWORD.getDefaultInstance());
            addWheelBtn(cx + 68, cy + 34, 130, "Отдыхай / Спи", CommandType.REST, Items.CLOCK.getDefaultInstance());
            addWheelBtn(cx - 64, cy + 74, 128, "Это твоя кровать", CommandType.MARK_BED, Items.RED_BED.getDefaultInstance());
            addWheelBtn(cx - 64, cy + 98, 128, "Рюкзак Бори", CommandType.OPEN_INVENTORY, Items.CHEST.getDefaultInstance());
            addWheelBtn(cx - 198, cy + 34, 130, "Ждать здесь", CommandType.WAIT, Items.STICK.getDefaultInstance());
            addWheelBtn(cx - 206, cy - 8, 130, "Иди домой", CommandType.RETURN_HOME, Items.OAK_DOOR.getDefaultInstance());
            addOpenHubBtn(cx - 198, cy - 50, 130, "Профиль / Навыки", Items.BOOK.getDefaultInstance());
        } else {
            addWheelBtn(cx - 64, cy - 92, 128, "Добудь дерева", CommandType.CHOP_WOOD, Items.OAK_LOG.getDefaultInstance());

            Button mineBtn = addWheelBtn(cx + 68, cy - 42, 134, "Сходи в шахту", CommandType.MINE_ORE, Items.IRON_PICKAXE.getDefaultInstance());
            if (sync != null && !sync.hasPickaxe()) {
                mineBtn.active = false;
            }

            addWheelBtn(cx + 68, cy + 12, 134, "Собери урожай", CommandType.HELP, Items.WHEAT.getDefaultInstance());

            Button feedBtn = addWheelBtn(cx - 202, cy - 42, 134, "Покорми зверей", CommandType.FEED_ANIMALS, Items.CARROT.getDefaultInstance());
            if (sync != null && !sync.hasWeapon() && !sync.hasFood()) {
                // Оставляем активным — сервер подскажет если нет корма
                feedBtn.active = true;
            }

            addWheelBtn(cx - 202, cy + 12, 134, "Погуляй вокруг", CommandType.EXPLORE, Items.COMPASS.getDefaultInstance());
            addPageBtn(cx - 64, cy + 68, 128, "‹ Назад", Page.MAIN, Items.ARROW.getDefaultInstance());
        }
    }

    private Button addWheelBtn(int x, int y, int w, String label, CommandType cmd, ItemStack icon) {
        this.icons.add(new WheelIcon(x + 2, y + 2, icon));
        return this.addRenderableWidget(Button.builder(Component.literal("   " + label), b -> {
            ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, cmd, ""));
            this.onClose();
        }).bounds(x, y, w, 20).build());
    }

    private void addPageBtn(int x, int y, int w, String label, Page target, ItemStack icon) {
        this.icons.add(new WheelIcon(x + 2, y + 2, icon));
        this.addRenderableWidget(Button.builder(Component.literal("   " + label), b -> {
            this.page = target;
            this.rebuildWidgets();
        }).bounds(x, y, w, 20).build());
    }

    private void addOpenHubBtn(int x, int y, int w, String label, ItemStack icon) {
        this.icons.add(new WheelIcon(x + 2, y + 2, icon));
        this.addRenderableWidget(Button.builder(Component.literal("   " + label), b -> {
            ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.REQUEST_SYNC, ""));
            Minecraft.getInstance().setScreen(new BoryaHubScreen(this.entityId, BoryaHubScreen.Tab.PROFILE));
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int cx = this.width / 2;
        int cy = this.height / 2;

        // Центральная пиксельная табличка-сердцевина
        graphics.fill(cx - 54, cy - 22, cx + 54, cy + 22, 0xE6181A22);
        drawBevel(graphics, cx - 54, cy - 22, 108, 44, 0xFFD2A44E, 0xFF5C431C);
        graphics.drawCenteredString(this.font, this.page == Page.MAIN ? "Боря (R)" : "Попросить…", cx, cy - 10, 0xFFF7D87A);
        BoryaSyncPayload sync = BoryaClientCache.getLastSync();
        if (sync != null) {
            String sub = sync.stateName().length() <= 14 ? sync.stateName() : sync.stateName().substring(0, 13) + "…";
            graphics.drawCenteredString(this.font, sub, cx, cy + 4, 0xFFAEE2FF);
        }

        super.render(graphics, mouseX, mouseY, partialTick);

        for (WheelIcon wi : this.icons) {
            graphics.renderItem(wi.stack(), wi.x(), wi.y());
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
