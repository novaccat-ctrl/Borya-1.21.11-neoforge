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
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

public final class BoryaHubScreen extends Screen {

    public enum Tab {
        PROFILE("Профиль"),
        SKILLS("Навыки"),
        MEMORY("Память"),
        COMMANDS("Команды");

        private final String ruTitle;

        Tab(String ruTitle) {
            this.ruTitle = ruTitle;
        }
    }

    private final int entityId;
    private Tab activeTab;

    public BoryaHubScreen(int entityId, Tab initialTab) {
        super(Component.literal("Боря — спутник"));
        this.entityId = entityId;
        this.activeTab = initialTab;
    }

    @Override
    protected void init() {
        super.init();
        int left = (this.width - 340) / 2;
        int top = (this.height - 230) / 2;

        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab tab = tabs[i];
            Button tabBtn = Button.builder(Component.literal(tab.ruTitle), b -> switchTab(tab))
                    .bounds(left + i * 85, top, 82, 20)
                    .build();
            tabBtn.active = (tab != this.activeTab);
            this.addRenderableWidget(tabBtn);
        }

        if (this.activeTab == Tab.COMMANDS) {
            addCommandButton(left + 10, top + 34, 155, "Следовать за мной", CommandType.FOLLOW);
            addCommandButton(left + 175, top + 34, 155, "Ждать на месте", CommandType.WAIT);
            addCommandButton(left + 10, top + 60, 155, "Вернуться домой", CommandType.RETURN_HOME);
            addCommandButton(left + 175, top + 60, 155, "Исследовать окрестности", CommandType.EXPLORE);
            addCommandButton(left + 10, top + 86, 155, "Отдыхать", CommandType.REST);
            addCommandButton(left + 175, top + 86, 155, "Помочь по хозяйству", CommandType.HELP);
            addCommandButton(left + 10, top + 112, 155, "Отправиться со мной", CommandType.ADVENTURE_TOGETHER);
            addCommandButton(left + 175, top + 112, 155, "Это твоя кровать", CommandType.MARK_BED);
            addCommandButton(left + 10, top + 144, 320, "Привести в чувство (если без сил)", CommandType.WAKE_UP);
        } else if (this.activeTab == Tab.SKILLS) {
            BoryaSyncPayload sync = BoryaClientCache.getLastSync();
            SkillNode[] nodes = SkillNode.values();
            for (int i = 0; i < nodes.length; i++) {
                SkillNode node = nodes[i];
                int col = i % 2;
                int row = i / 2;
                boolean unlocked = sync != null && sync.unlockedSkills().contains(node.getId());
                String prefix = unlocked ? "✓ " : "";
                Button btn = Button.builder(Component.literal(prefix + node.getRuName()), b ->
                                ClientPacketDistributor.sendToServer(
                                        new BoryaCommandPayload(this.entityId, CommandType.UNLOCK_SKILL, node.getId())
                                ))
                        .bounds(left + 8 + col * 166, top + 52 + row * 24, 158, 20)
                        .build();
                btn.active = !unlocked && sync != null && sync.skillPoints() > 0;
                this.addRenderableWidget(btn);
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
        int left = (this.width - 340) / 2;
        int top = (this.height - 230) / 2;
        graphics.fill(left - 6, top - 6, left + 346, top + 236, 0xCC12161E);
        drawOutline(graphics, left - 6, top - 6, 352, 242, 0xFF5A8BB0);

        super.render(graphics, mouseX, mouseY, partialTick);

        BoryaSyncPayload sync = BoryaClientCache.getLastSync();
        if (sync == null) {
            graphics.drawString(this.font, "Загрузка данных о Боре...", left + 12, top + 40, 0xFFE0E0E0);
            return;
        }

        switch (this.activeTab) {
            case PROFILE -> renderProfile(graphics, sync, left, top, mouseX, mouseY);
            case SKILLS -> renderSkillsHeader(graphics, sync, left + 10, top + 28);
            case MEMORY -> renderMemory(graphics, sync, left + 10, top + 30);
            case COMMANDS -> graphics.drawString(this.font,
                    "Текущая задача: " + sync.activeGoalName(), left + 10, top + 180, 0xFFB8D4E8);
        }
    }

    private void renderProfile(GuiGraphics graphics, BoryaSyncPayload sync, int left, int top, int mouseX, int mouseY) {
        // Окошко с живым 3D-портретом Бори слева
        graphics.fill(left + 6, top + 28, left + 98, top + 150, 0xFF1B212C);
        drawOutline(graphics, left + 6, top + 28, 92, 122, 0xFF3E566E);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(this.entityId) instanceof BoryaEntity boryaEntity) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics,
                    left + 8, top + 32,
                    left + 96, top + 146,
                    38,
                    0.0625F,
                    (float) mouseX,
                    (float) mouseY,
                    boryaEntity
            );
        }

        int x = left + 106;
        int y = top + 28;
        graphics.drawString(this.font, "Где он: " + sync.whereText(), x, y, 0xFFFFFFFF);
        graphics.drawString(this.font, "Делает: " + trim(sync.stateName(), 24), x, y + 12, 0xFFAEE2FF);
        graphics.drawString(this.font, "Ему нужно: " + trim(sync.neededHint(), 22), x, y + 24, 0xFFF2D27A);
        graphics.drawString(this.font, String.format("HP: %.1f/%.1f | Рюкзак: %d/%d",
                sync.health(), sync.maxHealth(), sync.inventoryUsedSlots(), sync.inventoryTotalSlots()), x, y + 38, 0xFF9BE7A4);
        graphics.drawString(this.font, String.format("Дружба: %s (%d)",
                sync.tierName(), sync.friendship()), x, y + 50, 0xFFF2D27A);

        NeedType[] needTypes = NeedType.values();
        double[] values = sync.needs();
        for (int i = 0; i < Math.min(needTypes.length, values.length); i++) {
            int rowY = y + 66 + i * 13;
            graphics.drawString(this.font, trim(needTypes[i].getRuTitle(), 11), x, rowY, 0xFFD0DCE6);
            int barX = x + 92;
            int barW = 105;
            int fillW = (int) Math.round((Math.max(0.0D, Math.min(100.0D, values[i])) / 100.0D) * barW);
            graphics.fill(barX, rowY + 1, barX + barW, rowY + 8, 0xFF28303B);
            graphics.fill(barX, rowY + 1, barX + fillW, rowY + 8, 0xFF4CA4D8);
            graphics.drawString(this.font, String.valueOf((int) Math.round(values[i])), barX + barW + 4, rowY, 0xFFFFFFFF);
        }

        if (!sync.lastDialogue().isEmpty()) {
            graphics.drawString(this.font, "Сказал: " + trim(sync.lastDialogue(), 48), left + 6, top + 162, 0xFFAEE2FF);
        }
        graphics.drawString(this.font, trim(sync.diagnosticsSummary(), 58), left + 6, top + 184, 0xFF8C97A4);
    }

    private void renderSkillsHeader(GuiGraphics graphics, BoryaSyncPayload sync, int x, int y) {
        graphics.drawString(this.font, "Свободные очки навыков: " + sync.skillPoints(), x, y, 0xFFF2D27A);
        SkillBranch[] branches = SkillBranch.values();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < branches.length && i < sync.branchLevels().length; i++) {
            if (i > 0) sb.append(" | ");
            sb.append(branches[i].getRuTitle()).append(" ур.").append(sync.branchLevels()[i]);
        }
        graphics.drawString(this.font, trim(sb.toString(), 60), x, y + 12, 0xFFB8D4E8);
    }

    private void renderMemory(GuiGraphics graphics, BoryaSyncPayload sync, int x, int y) {
        graphics.drawString(this.font, "Последние события:", x, y, 0xFFF2D27A);
        List<String> mems = sync.recentMemories();
        for (int i = 0; i < Math.min(6, mems.size()); i++) {
            graphics.drawString(this.font, "• " + trim(mems.get(i), 54), x, y + 14 + i * 12, 0xFFDDE6EE);
        }
        graphics.drawString(this.font, "Известные места:", x, y + 96, 0xFF9BE7A4);
        List<String> places = sync.knownPlaces();
        for (int i = 0; i < Math.min(6, places.size()); i++) {
            graphics.drawString(this.font, "• " + trim(places.get(i), 54), x, y + 110 + i * 12, 0xFFC5D6E4);
        }
    }

    private static String trim(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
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
