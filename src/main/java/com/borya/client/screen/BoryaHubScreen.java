package com.borya.client.screen;

import com.borya.client.BoryaClientCache;
import com.borya.entity.BoryaEntity;
import com.borya.needs.NeedType;
import com.borya.networking.BoryaCommandPayload;
import com.borya.networking.BoryaCommandPayload.CommandType;
import com.borya.networking.BoryaSyncPayload;
import com.borya.skills.SkillBranch;
import com.borya.skills.SkillNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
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

    private record HoverZone(int x, int y, int w, int h, List<String> lines) {
        boolean contains(int mx, int my) {
            return mx >= this.x && mx <= this.x + this.w && my >= this.y && my <= this.y + this.h;
        }
    }

    private final int entityId;
    private Tab activeTab;
    private SkillBranch selectedBranch = SkillBranch.MINING;
    private final List<HoverZone> hoverZones = new ArrayList<>();

    public BoryaHubScreen(int entityId, Tab initialTab) {
        super(Component.literal("Боря — спутник"));
        this.entityId = entityId;
        this.activeTab = initialTab;
    }

    @Override
    protected void init() {
        super.init();
        this.hoverZones.clear();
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
            addCommandButton(left + 14, top + 168, 162, "Открыть рюкзак Бори", CommandType.OPEN_INVENTORY);
            addCommandButton(left + 184, top + 168, 162, "Привести в чувство", CommandType.WAKE_UP);
        } else if (this.activeTab == Tab.SKILLS) {
            SkillBranch[] branches = SkillBranch.values();
            for (int i = 0; i < branches.length; i++) {
                SkillBranch branch = branches[i];
                Button brBtn = Button.builder(Component.literal("   " + branch.getRuTitle()), b -> {
                            this.selectedBranch = branch;
                            this.rebuildWidgets();
                        })
                        .bounds(left + 10, top + 44 + i * 28, 122, 22)
                        .build();
                brBtn.active = (branch != this.selectedBranch);
                this.addRenderableWidget(brBtn);
            }

            BoryaSyncPayload sync = BoryaClientCache.getLastSync();
            List<SkillNode> branchNodes = nodesForBranch(this.selectedBranch);
            int branchLvl = getBranchLevel(sync, this.selectedBranch);
            for (int i = 0; i < branchNodes.size(); i++) {
                SkillNode node = branchNodes.get(i);
                int ny = top + 78 + i * 68;
                boolean unlocked = sync != null && sync.unlockedSkills().contains(node.getId());
                boolean canUnlock = !unlocked && sync != null && sync.skillPoints() > 0 && branchLvl >= node.getRequiredLevel();

                Button unlockBtn = Button.builder(
                                Component.literal(unlocked ? "✓ Изучено" : (canUnlock ? "Изучить (1 очко)" : "Нужен ур. " + node.getRequiredLevel())),
                                b -> {
                                    ClientPacketDistributor.sendToServer(
                                            new BoryaCommandPayload(this.entityId, CommandType.UNLOCK_SKILL, node.getId()));
                                    ClientPacketDistributor.sendToServer(
                                            new BoryaCommandPayload(this.entityId, CommandType.REQUEST_SYNC, ""));
                                })
                        .bounds(left + 216, ny + 32, 126, 20)
                        .build();
                unlockBtn.active = canUnlock;
                this.addRenderableWidget(unlockBtn);
            }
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
        this.activeTab = tab;
        this.rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - 360) / 2;
        int top = (this.height - 238) / 2;

        // Главная пиксельная панель с тёплой золотисто-деревянной рамкой
        drawPanel(graphics, left, top, 360, 238, 0xE8161922, 0xFFD4A652, 0xFF5A4018);
        graphics.fill(left + 2, top + 27, left + 358, top + 28, 0xFF7B5B28);

        super.render(graphics, mouseX, mouseY, partialTick);

        // Иконки на вкладках
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            graphics.renderItem(tabs[i].iconItem.getDefaultInstance(), left + 7 + i * 89, top + 6);
        }

        BoryaSyncPayload sync = BoryaClientCache.getLastSync();
        if (sync == null) {
            graphics.drawCenteredString(this.font, "Загрузка данных о Боре...", left + 180, top + 115, 0xFFE0E0E0);
            return;
        }

        switch (this.activeTab) {
            case PROFILE -> renderProfile(graphics, sync, left, top, mouseX, mouseY);
            case SKILLS -> renderSkills(graphics, sync, left, top, mouseX, mouseY);
            case MEMORY -> renderMemory(graphics, sync, left + 12, top + 34);
            case COMMANDS -> graphics.drawString(this.font,
                    "Текущая задача: " + sync.activeGoalName(), left + 14, top + 204, 0xFFB8D4E8);
        }
    }

    private void renderProfile(GuiGraphics graphics, BoryaSyncPayload sync, int left, int top, int mouseX, int mouseY) {
        // 4 пиксельных слота экипировки слева от портрета
        ItemStack handStack = ItemStack.EMPTY;
        if (!sync.mainHandItemId().isEmpty()) {
            Identifier id = Identifier.tryParse(sync.mainHandItemId());
            if (id != null) {
                handStack = BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
            }
        }
        drawSlot(graphics, left + 10, top + 34, handStack);
        drawSlot(graphics, left + 10, top + 58, sync.hasPickaxe() ? Items.IRON_PICKAXE.getDefaultInstance() : ItemStack.EMPTY);
        drawSlot(graphics, left + 10, top + 82, sync.hasAxe() ? Items.IRON_AXE.getDefaultInstance() : ItemStack.EMPTY);
        drawSlot(graphics, left + 10, top + 106, sync.hasFood() ? Items.COOKED_COD.getDefaultInstance() : ItemStack.EMPTY);

        // Живой 3D-Боря
        drawPanel(graphics, left + 34, top + 34, 92, 118, 0xFF1E2430, 0xFF4F6B88, 0xFF10131A);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(this.entityId) instanceof BoryaEntity boryaEntity) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics,
                    left + 36, top + 38,
                    left + 124, top + 148,
                    38,
                    0.0625F,
                    (float) mouseX,
                    (float) mouseY,
                    boryaEntity
            );
        }

        int x = left + 134;
        int y = top + 34;
        graphics.drawString(this.font, "Где он: " + sync.whereText(), x, y, 0xFFFFFFFF);
        graphics.drawString(this.font, "Делает: " + trim(sync.stateName(), 24), x, y + 12, 0xFFAEE2FF);
        graphics.drawString(this.font, "Ему нужно: " + trim(sync.neededHint(), 21), x, y + 24, 0xFFF2D27A);
        graphics.drawString(this.font, String.format("HP: %.1f/%.1f  Рюкзак: %d/%d",
                sync.health(), sync.maxHealth(), sync.inventoryUsedSlots(), sync.inventoryTotalSlots()), x, y + 38, 0xFF9BE7A4);
        graphics.drawString(this.font, String.format("Дружба: %s (%d)",
                sync.tierName(), sync.friendship()), x, y + 50, 0xFFF2D27A);

        NeedType[] needTypes = NeedType.values();
        double[] values = sync.needs();
        for (int i = 0; i < Math.min(needTypes.length, values.length); i++) {
            int rowY = y + 66 + i * 13;
            graphics.drawString(this.font, trim(needTypes[i].getRuTitle(), 11), x, rowY, 0xFFD0DCE6);
            int barX = x + 88;
            int barW = 104;
            double v = Math.max(0.0D, Math.min(100.0D, values[i]));
            int fillW = (int) Math.round((v / 100.0D) * barW);
            int barColor = i == 1 ? 0xFFE09A3E : (v < 30.0D ? 0xFFD85858 : 0xFF4CA4D8);
            graphics.fill(barX, rowY + 1, barX + barW, rowY + 8, 0xFF28303B);
            graphics.fill(barX, rowY + 1, barX + fillW, rowY + 8, barColor);
            graphics.drawString(this.font, String.valueOf((int) Math.round(v)), barX + barW + 4, rowY, 0xFFFFFFFF);
        }

        drawPanel(graphics, left + 10, top + 160, 340, 68, 0xFF12151D, 0xFF3E4A5C, 0xFF0A0C10);
        if (!sync.lastDialogue().isEmpty()) {
            graphics.drawString(this.font, "Сказал: " + trim(sync.lastDialogue(), 50), left + 16, top + 168, 0xFFAEE2FF);
        }
        graphics.drawString(this.font, "Доверие: " + sync.trust() + " | Уют дома: " + sync.homeAttachment(), left + 16, top + 184, 0xFFF2D27A);
        graphics.drawString(this.font, trim(sync.diagnosticsSummary(), 56), left + 16, top + 202, 0xFF8C97A4);
    }

    private void renderSkills(GuiGraphics graphics, BoryaSyncPayload sync, int left, int top, int mouseX, int mouseY) {
        this.hoverZones.clear();
        graphics.renderItem(Items.EXPERIENCE_BOTTLE.getDefaultInstance(), left + 10, top + 29);
        graphics.drawString(this.font, "Очки навыков: " + sync.skillPoints(), left + 30, top + 33, 0xFFF7D87A);

        SkillBranch[] branches = SkillBranch.values();
        for (int i = 0; i < branches.length; i++) {
            SkillBranch br = branches[i];
            int by = top + 44 + i * 28;
            graphics.renderItem(branchIcon(br), left + 13, by + 3);
            int lvl = getBranchLevel(sync, br);
            graphics.drawString(this.font, "ур." + lvl, left + 136, by + 7, branchColor(br));
        }

        // Правая панель выбранной ветки
        int rx = left + 164;
        int ry = top + 34;
        int accent = branchColor(this.selectedBranch);
        drawPanel(graphics, rx, ry, 186, 194, 0xFF141820, accent, 0xFF0C0E12);

        int bLvl = getBranchLevel(sync, this.selectedBranch);
        int bXp = getBranchXp(sync, this.selectedBranch);
        int nextXp = 40 + (bLvl - 1) * 30;
        graphics.drawString(this.font, this.selectedBranch.getRuTitle() + " (Ур. " + bLvl + ")", rx + 8, ry + 8, accent);

        int xpW = 170;
        int xpFill = (int) Math.round(Math.min(1.0D, (double) bXp / Math.max(1, nextXp)) * xpW);
        graphics.fill(rx + 8, ry + 22, rx + 8 + xpW, ry + 28, 0xFF232934);
        graphics.fill(rx + 8, ry + 22, rx + 8 + xpFill, ry + 28, accent);
        graphics.drawString(this.font, "Опыт: " + bXp + "/" + nextXp, rx + 8, ry + 31, 0xFFB8C4D0);

        List<SkillNode> nodes = nodesForBranch(this.selectedBranch);
        for (int i = 0; i < nodes.size(); i++) {
            SkillNode node = nodes.get(i);
            int ny = top + 78 + i * 68;
            boolean unlocked = sync.unlockedSkills().contains(node.getId());
            boolean avail = !unlocked && sync.skillPoints() > 0 && bLvl >= node.getRequiredLevel();
            int cardLight = unlocked ? 0xFFF2D27A : (avail ? 0xFF6CD87A : 0xFF5A6270);
            drawPanel(graphics, rx + 6, ny, 174, 58, 0xFF1C222D, cardLight, 0xFF0F1319);

            graphics.renderItem(nodeIcon(node), rx + 12, ny + 8);
            graphics.drawString(this.font, trim(node.getRuName(), 19), rx + 34, ny + 8, unlocked ? 0xFFF7D87A : 0xFFFFFFFF);
            String badge = unlocked ? "ОТКРЫТО ✓" : (avail ? "МОЖНО ВЗЯТЬ" : "[🔒 Нужен ур." + node.getRequiredLevel() + "]");
            int badgeCol = unlocked ? 0xFF9BE7A4 : (avail ? 0xFF6CD87A : 0xFFE07A7A);
            graphics.drawString(this.font, badge, rx + 34, ny + 20, badgeCol);

            this.hoverZones.add(new HoverZone(rx + 6, ny, 174, 30, List.of(
                    node.getRuName(),
                    node.getRuDescription(),
                    "Требуется уровень ветки: " + node.getRequiredLevel()
            )));
        }

        // Тултип поверх всего при наведении на карточку навыка
        for (HoverZone hz : this.hoverZones) {
            if (hz.contains(mouseX, mouseY)) {
                renderCustomTooltip(graphics, hz.lines(), mouseX, mouseY);
                break;
            }
        }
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

    private void renderCustomTooltip(GuiGraphics g, List<String> lines, int mx, int my) {
        int maxW = 0;
        for (String line : lines) {
            maxW = Math.max(maxW, this.font.width(line));
        }
        int boxW = Math.min(240, maxW + 14);
        int boxH = lines.size() * 12 + 10;
        int tx = Math.min(mx + 10, this.width - boxW - 6);
        int ty = Math.max(6, my - boxH - 6);
        drawPanel(g, tx, ty, boxW, boxH, 0xF2100418, 0xFF7B44D8, 0xFF381C68);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(this.font, trim(lines.get(i), 38), tx + 6, ty + 6 + i * 12, i == 0 ? 0xFFF7D87A : 0xFFE2E6EC);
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

    private static List<SkillNode> nodesForBranch(SkillBranch branch) {
        List<SkillNode> list = new ArrayList<>();
        for (SkillNode n : SkillNode.values()) {
            if (n.getBranch() == branch) list.add(n);
        }
        return list;
    }

    private static int getBranchLevel(BoryaSyncPayload sync, SkillBranch branch) {
        if (sync == null || branch.ordinal() >= sync.branchLevels().length) return 1;
        return sync.branchLevels()[branch.ordinal()];
    }

    private static int getBranchXp(BoryaSyncPayload sync, SkillBranch branch) {
        if (sync == null || branch.ordinal() >= sync.branchXp().length) return 0;
        return sync.branchXp()[branch.ordinal()];
    }

    private static int branchColor(SkillBranch branch) {
        return switch (branch) {
            case MINING -> 0xFF6AB2E8;
            case CRAFTING -> 0xFFC58AF2;
            case HUSBANDRY -> 0xFFE8A458;
            case FARMING -> 0xFF7BE07B;
            case EXPLORATION -> 0xFF60D8D0;
            case FRIENDSHIP -> 0xFFF0788A;
        };
    }

    private static ItemStack branchIcon(SkillBranch branch) {
        return switch (branch) {
            case MINING -> Items.IRON_PICKAXE.getDefaultInstance();
            case CRAFTING -> Items.CRAFTING_TABLE.getDefaultInstance();
            case HUSBANDRY -> Items.WHEAT.getDefaultInstance();
            case FARMING -> Items.OAK_SAPLING.getDefaultInstance();
            case EXPLORATION -> Items.COMPASS.getDefaultInstance();
            case FRIENDSHIP -> Items.RED_BED.getDefaultInstance();
        };
    }

    private static ItemStack nodeIcon(SkillNode node) {
        return switch (node) {
            case MINE_DARKNESS_SIGHT -> Items.TORCH.getDefaultInstance();
            case MINE_EXTRA_DROP -> Items.DIAMOND_PICKAXE.getDefaultInstance();
            case CRAFT_BASIC_TOOLS -> Items.CRAFTING_TABLE.getDefaultInstance();
            case CRAFT_ARMOR_REPAIR -> Items.IRON_CHESTPLATE.getDefaultInstance();
            case HUSBANDRY_FEEDING -> Items.WHEAT.getDefaultInstance();
            case HUSBANDRY_BREEDING -> Items.GOLDEN_CARROT.getDefaultInstance();
            case FARMING_HARVEST -> Items.IRON_HOE.getDefaultInstance();
            case FARMING_REPLANT -> Items.WHEAT_SEEDS.getDefaultInstance();
            case EXPLORE_PATHFINDER -> Items.MAP.getDefaultInstance();
            case EXPLORE_DANGER_SENSE -> Items.ENDER_EYE.getDefaultInstance();
            case FRIEND_COMBAT_SUPPORT -> Items.IRON_SWORD.getDefaultInstance();
            case FRIEND_QUICK_RECOVERY -> Items.GOLDEN_APPLE.getDefaultInstance();
        };
    }

    private static String trim(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
