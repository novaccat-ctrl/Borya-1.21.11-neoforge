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
import net.minecraft.client.resources.language.I18n;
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
        super(Component.translatable("gui.borya.wheel.title"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        super.init();
        this.entries.clear();
        int cx = this.width / 2;
        int cy = this.height / 2;
        BoryaSyncPayload sync = BoryaClientCache.getLastSync();

        int sideW = Math.min(132, Math.max(96, (this.width / 2) - 66));
        int centerW = Math.min(132, Math.max(108, this.width - 20));
        int rightX = Math.min(this.width - sideW - 6, cx + 62);
        int leftX = Math.max(6, cx - 62 - sideW);

        if (this.page == Page.MAIN) {
            addWheelBtn(cx - centerW / 2, Math.max(8, cy - 92), centerW, I18n.get("gui.borya.wheel.follow"), CommandType.FOLLOW, Items.LEAD.getDefaultInstance(), null);
            addPageBtn(rightX, cy - 50, sideW, I18n.get("gui.borya.wheel.ask"), Page.ASK, Items.CHEST.getDefaultInstance());
            addWheelBtn(rightX, cy - 8, sideW, I18n.get("gui.borya.wheel.adventure"), CommandType.ADVENTURE_TOGETHER, Items.IRON_SWORD.getDefaultInstance(), I18n.get("gui.borya.wheel.adventure_tip"));
            addWheelBtn(rightX, cy + 34, sideW, I18n.get("gui.borya.wheel.rest"), CommandType.REST, Items.CLOCK.getDefaultInstance(), null);
            addWheelBtn(cx - centerW / 2, Math.min(this.height - 46, cy + 72), centerW, I18n.get("gui.borya.wheel.mark_bed"), CommandType.MARK_BED, Items.RED_BED.getDefaultInstance(), I18n.get("gui.borya.wheel.mark_bed_tip"));
            addWheelBtn(cx - centerW / 2, Math.min(this.height - 24, cy + 96), centerW, I18n.get("gui.borya.wheel.backpack"), CommandType.OPEN_INVENTORY, Items.CHEST.getDefaultInstance(), null);
            addWheelBtn(leftX, cy + 34, sideW, I18n.get("gui.borya.wheel.wait"), CommandType.WAIT, Items.STICK.getDefaultInstance(), null);
            addWheelBtn(leftX, cy - 8, sideW, I18n.get("gui.borya.wheel.home"), CommandType.RETURN_HOME, Items.OAK_DOOR.getDefaultInstance(), null);
            addOpenHubBtn(leftX, cy - 50, sideW, I18n.get("gui.borya.wheel.profile"), Items.BOOK.getDefaultInstance());
        } else {
            addWheelBtn(cx - centerW / 2, Math.max(8, cy - 92), centerW, I18n.get("gui.borya.wheel.chop"), CommandType.CHOP_WOOD, Items.OAK_LOG.getDefaultInstance(), null);

            boolean hasPick = sync == null || sync.hasPickaxe();
            Button mineBtn = addWheelBtn(rightX, cy - 42, sideW, I18n.get("gui.borya.wheel.mine"), CommandType.MINE_ORE, Items.IRON_PICKAXE.getDefaultInstance(),
                    hasPick ? I18n.get("gui.borya.wheel.mine_tip_ok") : I18n.get("gui.borya.wheel.mine_tip_no"));
            if (!hasPick) {
                mineBtn.active = false;
            }

            addWheelBtn(rightX, cy + 12, sideW, I18n.get("gui.borya.wheel.farm"), CommandType.HELP, Items.WHEAT.getDefaultInstance(), I18n.get("gui.borya.wheel.farm_tip"));
            addWheelBtn(leftX, cy - 42, sideW, I18n.get("gui.borya.wheel.feed"), CommandType.FEED_ANIMALS, Items.CARROT.getDefaultInstance(), I18n.get("gui.borya.wheel.feed_tip"));
            addWheelBtn(leftX, cy + 12, sideW, I18n.get("gui.borya.wheel.explore"), CommandType.EXPLORE, Items.COMPASS.getDefaultInstance(), null);
            addOpenCustomizeBtn(cx - centerW / 2, Math.min(this.height - 50, cy + 44), centerW, I18n.get("gui.borya.wheel.customize"), Items.NAME_TAG.getDefaultInstance());
            addPageBtn(cx - centerW / 2, Math.min(this.height - 24, cy + 70), centerW, I18n.get("gui.borya.wheel.back"), Page.MAIN, Items.ARROW.getDefaultInstance());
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

    private void addOpenCustomizeBtn(int x, int y, int w, String label, ItemStack icon) {
        Button btn = Button.builder(Component.empty(), b -> {
            ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.REQUEST_SYNC, ""));
            Minecraft.getInstance().setScreen(new BoryaCustomizeScreen(this.entityId));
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
        BoryaSyncPayload titleSync = BoryaClientCache.getLastSync();
        String petTitle = titleSync != null ? titleSync.companionName() : "Боря";
        if (petTitle.length() > 11) petTitle = petTitle.substring(0, 10) + "…";
        graphics.drawCenteredString(this.font, this.page == Page.MAIN ? petTitle + " (R)" : I18n.get("gui.borya.wheel.ask_header"), cx, cy - 10, 0xFFF7D87A);
        if (titleSync != null) {
            String sub = titleSync.stateName().length() <= 14 ? titleSync.stateName() : titleSync.stateName().substring(0, 13) + "…";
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
