package com.borya.client.screen;

import com.borya.client.BoryaClientCache;
import com.borya.entity.BoryaEntity;
import com.borya.needs.NeedType;
import com.borya.networking.BoryaCommandPayload;
import com.borya.networking.BoryaCommandPayload.CommandType;
import com.borya.networking.BoryaSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

public final class BoryaHubScreen extends Screen {

    public enum Tab {
        PROFILE("Профиль", Items.BOOK),
        SKILLS("Навыки", Items.EXPERIENCE_BOTTLE),
        MEMORY("Память", Items.WRITABLE_BOOK),
        COMMANDS("Команды", Items.LEAD);

        private final String ruTitle;
        private final net.minecraft.world.item.Item iconItem;

        Tab(String ruTitle, net.minecraft.world.item.Item iconItem) {
            this.ruTitle = ruTitle;
            this.iconItem = iconItem;
        }
    }

    private final int entityId;
    private Tab activeTab;

    public BoryaHubScreen(int entityId, Tab initialTab) {
        super(Component.literal("Профиль питомца"));
        this.entityId = entityId;
        this.activeTab = initialTab;
    }

    @Override
    protected void init() {
        super.init();
        if (this.activeTab == Tab.SKILLS) {
            Minecraft.getInstance().setScreen(new BoryaSkillsRadialScreen(this.entityId));
            return;
        }

        int left = (this.width - 360) / 2;
        int top = (this.height - 238) / 2;

        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab tab = tabs[i];
            Button tabBtn = Button.builder(Component.literal("   " + tab.ruTitle), b -> switchTab(tab))
                    .bounds(left + 4 + i * 89, top + 4, 86, 20)
                    .build();
            tabBtn.active = (tab != this.activeTab);
            this.addRenderableWidget(tabBtn);
        }

        if (this.activeTab == Tab.COMMANDS) {
            addCommandButton(left + 14, top + 38, 162, "Следовать за мной", CommandType.FOLLOW);
            addCommandButton(left + 184, top + 38, 162, "Ждать на месте", CommandType.WAIT);
            addCommandButton(left + 14, top + 64, 162, "Вернуться домой", CommandType.RETURN_HOME);
            addCommandButton(left + 184, top + 64, 162, "Исследовать окрестности", CommandType.EXPLORE);
            addCommandButton(left + 14, top + 90, 162, "Отдыхать / Спи", CommandType.REST);
            addCommandButton(left + 184, top + 90, 162, "Помочь с урожаем", CommandType.HELP);
            addCommandButton(left + 14, top + 116, 162, "Наруби дерева", CommandType.CHOP_WOOD);
            addCommandButton(left + 184, top + 116, 162, "Сходи в шахту", CommandType.MINE_ORE);
            addCommandButton(left + 14, top + 142, 162, "Отправиться со мной", CommandType.ADVENTURE_TOGETHER);
            addCommandButton(left + 184, top + 142, 162, "Это твоя кровать", CommandType.MARK_BED);
            addCommandButton(left + 14, top + 168, 162, "Открыть рюкзак", CommandType.OPEN_INVENTORY);
            addCommandButton(left + 184, top + 168, 162, "Привести в чувство", CommandType.WAKE_UP);
        } else if (this.activeTab == Tab.PROFILE) {
            this.addRenderableWidget(Button.builder(Component.literal("Ветка знаний (K)"), b ->
                    Minecraft.getInstance().setScreen(new BoryaSkillsRadialScreen(this.entityId))
            ).bounds(left + 218, top + 206, 130, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("Имя / Скин"), b ->
                    Minecraft.getInstance().setScreen(new BoryaCustomizeScreen(this.entityId))
            ).bounds(left + 122, top + 206, 90, 20).build());
        }
    }

    private void addCommandButton(int x, int y, int w, String label, CommandType cmd) {
        this.addRenderableWidget(Button.builder(Component.literal(label), b -> {
            ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, cmd, ""));
            if (cmd != CommandType.MARK_BED) {
                this.onClose();
            }
        }).bounds(x, y, w, 20).build());
    }

    private void switchTab(Tab tab) {
        if (tab == Tab.SKILLS) {
            Minecraft.getInstance().setScreen(new BoryaSkillsRadialScreen(this.entityId));
            return;
        }
        this.activeTab = tab;
        this.rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - 360) / 2;
        int top = (this.height - 238) / 2;

        // Главная рамка с золотыми уголками
        drawPanel(graphics, left, top, 360, 238, 0xEA14161D, 0xFFD4A652, 0xFF5A4018);
        drawCornerBrackets(graphics, left, top, 360, 238);
        graphics.fill(left + 2, top + 27, left + 358, top + 28, 0xFF7B5B28);

        BoryaSyncPayload sync = BoryaClientCache.getLastSync();
        String petName = sync != null ? sync.companionName() : "Боря";
        drawPanel(graphics, left + 128, top - 14, 104, 18, 0xF0181A22, 0xFFF7D87A, 0xFF6B4D1E);
        graphics.drawCenteredString(this.font, petName, left + 180, top - 9, 0xFFF7D87A);

        super.render(graphics, mouseX, mouseY, partialTick);

        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            graphics.renderItem(tabs[i].iconItem.getDefaultInstance(), left + 7 + i * 89, top + 6);
        }

        if (sync == null) {
            graphics.drawCenteredString(this.font, "Загрузка данных...", left + 180, top + 115, 0xFFE0E0E0);
            return;
        }

        switch (this.activeTab) {
            case PROFILE -> renderProfile(graphics, sync, left, top, mouseX, mouseY);
            case MEMORY -> renderMemory(graphics, sync, left + 12, top + 34);
            case COMMANDS -> graphics.drawString(this.font,
                    "Текущая задача: " + sync.activeGoalName(), left + 14, top + 204, 0xFFB8D4E8);
            default -> {
            }
        }
    }

    private void renderProfile(GuiGraphics graphics, BoryaSyncPayload sync, int left, int top, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        BoryaEntity boryaEntity = (mc.level != null && mc.level.getEntity(this.entityId) instanceof BoryaEntity be) ? be : null;

        // 4 слота брони слева (Шлем, Нагрудник, Поножи, Ботинки)
        drawSlot(graphics, left + 10, top + 36, boryaEntity != null ? boryaEntity.getItemBySlot(EquipmentSlot.HEAD) : ItemStack.EMPTY);
        drawSlot(graphics, left + 10, top + 62, boryaEntity != null ? boryaEntity.getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY);
        drawSlot(graphics, left + 10, top + 88, boryaEntity != null ? boryaEntity.getItemBySlot(EquipmentSlot.LEGS) : ItemStack.EMPTY);
        drawSlot(graphics, left + 10, top + 114, boryaEntity != null ? boryaEntity.getItemBySlot(EquipmentSlot.FEET) : ItemStack.EMPTY);

        // Живой 3D-питомец
        drawPanel(graphics, left + 34, top + 36, 98, 126, 0xFF1E2630, 0xFF4F6B88, 0xFF10131A);
        if (boryaEntity != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics,
                    left + 36, top + 40,
                    left + 130, top + 158,
                    42,
                    0.0625F,
                    (float) mouseX,
                    (float) mouseY,
                    boryaEntity
            );
        }

        int x = left + 140;
        int y = top + 36;
        String distText = boryaEntity != null && mc.player != null
                ? "в " + Math.round(boryaEntity.distanceTo(mc.player)) + " блоках от тебя"
                : "";
        graphics.drawString(this.font, "Где он: " + distText, x, y, 0xFFFFFFFF);
        graphics.drawString(this.font, sync.whereText(), x, y + 11, 0xFFBFD4E6);
        graphics.drawString(this.font, "Что делает:", x, y + 26, 0xFFFFFFFF);
        graphics.drawString(this.font, "• " + trim(sync.stateName(), 24), x + 4, y + 37, 0xFFAEE2FF);

        // Полосы сердечек (HP), окорочков (Голод) и молний (Энергия)
        double[] values = sync.needs();
        double hunger = values.length > NeedType.HUNGER.ordinal() ? values[NeedType.HUNGER.ordinal()] : 100.0D;
        double fatigue = values.length > NeedType.FATIGUE.ordinal() ? values[NeedType.FATIGUE.ordinal()] : 0.0D;
        double energy = Math.max(0.0D, 100.0D - fatigue);

        int hpIcons = (int) Math.ceil((sync.health() / Math.max(1.0F, sync.maxHealth())) * 10.0F);
        int foodIcons = (int) Math.round((hunger / 100.0D) * 10.0D);
        int energyIcons = (int) Math.round((energy / 100.0D) * 10.0D);

        drawIconMeter(graphics, x, y + 54, 10, hpIcons, 0xFFE84242, 0xFF3A1A1E);      // Красные сердечки (HP)
        drawIconMeter(graphics, x, y + 68, 10, foodIcons, 0xFFE69638, 0xFF382818);    // Оранжевая еда
        drawIconMeter(graphics, x, y + 82, 10, energyIcons, 0xFF42B8F5, 0xFF1A2D3C);  // Синие молнии энергии

        graphics.drawString(this.font, "Ему нужно: " + trim(sync.neededHint(), 21), x, y + 99, 0xFFF2D27A);
        graphics.drawString(this.font, String.format("Дружба: %s  | Очки: %d",
                sync.tierName(), sync.skillPoints()), x, y + 113, 0xFF9BE7A4);

        // Нижняя полоса 7 быстрых слотов инструментов + щит
        ItemStack handStack = ItemStack.EMPTY;
        if (!sync.mainHandItemId().isEmpty()) {
            Identifier id = Identifier.tryParse(sync.mainHandItemId());
            if (id != null) {
                handStack = BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
            }
        }
        drawSlot(graphics, left + 10, top + 172, sync.hasPickaxe() ? Items.IRON_PICKAXE.getDefaultInstance() : ItemStack.EMPTY);
        drawSlot(graphics, left + 33, top + 172, sync.hasAxe() ? Items.IRON_AXE.getDefaultInstance() : ItemStack.EMPTY);
        drawSlot(graphics, left + 56, top + 172, sync.hasWeapon() ? Items.IRON_SWORD.getDefaultInstance() : ItemStack.EMPTY);
        drawSlot(graphics, left + 79, top + 172, handStack);
        drawSlot(graphics, left + 102, top + 172, sync.hasFood() ? Items.COOKED_COD.getDefaultInstance() : ItemStack.EMPTY);
        drawSlot(graphics, left + 125, top + 172, Items.TORCH.getDefaultInstance());
        drawSlot(graphics, left + 154, top + 172, boryaEntity != null ? boryaEntity.getOffhandItem() : ItemStack.EMPTY);

        if (!sync.lastDialogue().isEmpty()) {
            graphics.drawString(this.font, "Сказал: " + trim(sync.lastDialogue(), 52), left + 10, top + 196, 0xFFAEE2FF);
        }
        graphics.drawString(this.font, "Рюкзак: " + sync.inventoryUsedSlots() + "/" + sync.inventoryTotalSlots(),
                left + 10, top + 211, 0xFFD0DCE6);
    }

    private void renderMemory(GuiGraphics graphics, BoryaSyncPayload sync, int x, int y) {
        drawPanel(graphics, x - 2, y - 2, 340, 94, 0xFF12161E, 0xFF5C4B28, 0xFF0B0D12);
        graphics.drawString(this.font, "Последние воспоминания:", x + 6, y + 4, 0xFFF2D27A);
        List<String> mems = sync.recentMemories();
        for (int i = 0; i < Math.min(6, mems.size()); i++) {
            graphics.drawString(this.font, "• " + trim(mems.get(i), 52), x + 6, y + 18 + i * 12, 0xFFDDE6EE);
        }

        drawPanel(graphics, x - 2, y + 98, 340, 96, 0xFF12161E, 0xFF3E6856, 0xFF0B0D12);
        graphics.drawString(this.font, "Известные места:", x + 6, y + 104, 0xFF9BE7A4);
        List<String> places = sync.knownPlaces();
        for (int i = 0; i < Math.min(6, places.size()); i++) {
            graphics.drawString(this.font, "• " + trim(places.get(i), 52), x + 6, y + 118 + i * 12, 0xFFC5D6E4);
        }
    }

    private static void drawIconMeter(GuiGraphics g, int x, int y, int total, int filled, int activeCol, int emptyCol) {
        for (int i = 0; i < total; i++) {
            int ix = x + i * 11;
            int col = i < filled ? activeCol : emptyCol;
            g.fill(ix, y, ix + 9, y + 9, 0xFF0C0E14);
            g.fill(ix + 1, y + 1, ix + 8, y + 8, col);
            if (i < filled) {
                g.fill(ix + 2, y + 2, ix + 4, y + 4, 0x99FFFFFF);
            }
        }
    }

    private static void drawSlot(GuiGraphics g, int x, int y, ItemStack stack) {
        drawPanel(g, x, y, 20, 20, 0xFF181C24, 0xFF28303C, 0xFF556378);
        if (!stack.isEmpty()) {
            g.renderItem(stack, x + 2, y + 2);
        }
    }

    private static void drawPanel(GuiGraphics g, int x, int y, int w, int h, int bg, int light, int dark) {
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w, y + 1, light);
        g.fill(x, y, x + 1, y + h, light);
        g.fill(x, y + h - 1, x + w, y + h, dark);
        g.fill(x + w - 1, y, x + w, y + h, dark);
    }

    private static void drawCornerBrackets(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + 7, y + 3, 0xFFF7D87A);
        g.fill(x + w - 7, y - 1, x + w + 1, y + 3, 0xFFF7D87A);
        g.fill(x - 1, y + h - 3, x + 7, y + h + 1, 0xFFF7D87A);
        g.fill(x + w - 7, y + h - 3, x + w + 1, y + h + 1, 0xFFF7D87A);
    }

    private static String trim(String text, int maxLen) {
        if (text == null) return "";
        return text.length() <= maxLen ? text : text.substring(0, Math.max(0, maxLen - 1)) + "…";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
