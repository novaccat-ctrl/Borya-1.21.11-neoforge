package com.borya.client.screen;

import com.borya.client.BoryaClientCache;
import com.borya.networking.BoryaCommandPayload;
import com.borya.networking.BoryaCommandPayload.CommandType;
import com.borya.networking.BoryaSyncPayload;
import com.borya.skills.SkillBranch;
import com.borya.skills.SkillNode;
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

public final class BoryaBranchTreeScreen extends Screen {

    private record NodeWidget(SkillNode node, int x, int y, boolean unlocked, boolean available, int branchLvl) {
        boolean contains(int mx, int my) {
            return mx >= this.x && mx <= this.x + 28 && my >= this.y && my <= this.y + 28;
        }
    }

    private static final int[] TIER_COLORS = {
            0xCC5A3C26, // Tier 1: Дерево
            0xCC3B623B, // Tier 2: Камень
            0xCC335E7D, // Tier 3: Железо
            0xCC6D379E, // Tier 4: Алмаз
            0xCCAD5320  // Tier 5: Незерит
    };

    private static final ItemStack[] TIER_ICONS = {
            Items.WOODEN_AXE.getDefaultInstance(),
            Items.STONE_AXE.getDefaultInstance(),
            Items.IRON_AXE.getDefaultInstance(),
            Items.DIAMOND_AXE.getDefaultInstance(),
            Items.NETHERITE_AXE.getDefaultInstance()
    };

    private final int entityId;
    private final SkillBranch branch;
    private final List<NodeWidget> widgets = new ArrayList<>();

    public BoryaBranchTreeScreen(int entityId, SkillBranch branch) {
        super(Component.literal("Ветка знаний"));
        this.entityId = entityId;
        this.branch = branch;
    }

    @Override
    protected void init() {
        super.init();
        this.widgets.clear();
        int left = (this.width - 360) / 2;
        int top = (this.height - 230) / 2;

        BoryaSyncPayload sync = BoryaClientCache.getLastSync();
        int branchLvl = getBranchLevel(sync, this.branch);

        for (SkillNode node : SkillNode.values()) {
            if (node.getBranch() != this.branch) continue;
            int col = Math.max(0, Math.min(4, node.getTier() - 1));
            int row = Math.max(0, Math.min(2, node.getRow()));
            int nx = left + 26 + col * 68;
            int ny = top + 64 + row * 52;

            boolean unlocked = sync != null && sync.unlockedSkills().contains(node.getId());
            boolean prereqOk = node.getPrerequisite() == null
                    || (sync != null && sync.unlockedSkills().contains(node.getPrerequisite().getId()));
            boolean available = !unlocked && sync != null && sync.skillPoints() > 0
                    && branchLvl >= node.getRequiredLevel() && prereqOk;

            this.widgets.add(new NodeWidget(node, nx, ny, unlocked, available, branchLvl));

            Button btn = Button.builder(Component.empty(), b -> {
                if (available) {
                    ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.UNLOCK_SKILL, node.getId()));
                    ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.REQUEST_SYNC, ""));
                    this.rebuildWidgets();
                }
            }).bounds(nx, ny, 28, 28).build();
            btn.active = available;
            this.addRenderableWidget(btn);
        }

        this.addRenderableWidget(Button.builder(Component.literal("‹ К веткам"), b ->
                Minecraft.getInstance().setScreen(new BoryaSkillsRadialScreen(this.entityId))
        ).bounds(left + 12, top + 202, 100, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Профиль"), b ->
                Minecraft.getInstance().setScreen(new BoryaHubScreen(this.entityId, BoryaHubScreen.Tab.PROFILE))
        ).bounds(left + 248, top + 202, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - 360) / 2;
        int top = (this.height - 230) / 2;
        BoryaSyncPayload sync = BoryaClientCache.getLastSync();
        String petName = sync != null ? sync.companionName() : "Боря";
        int bLvl = getBranchLevel(sync, this.branch);
        int bXp = getBranchXp(sync, this.branch);
        int nextXp = 40 + (bLvl - 1) * 30;
        int pts = sync != null ? sync.skillPoints() : 0;

        // Главная панель с золотыми уголками
        drawGoldFrame(graphics, left, top, 360, 230);

        // Табличка имени сверху
        drawGoldFrame(graphics, left + 130, top - 14, 100, 20);
        graphics.drawCenteredString(this.font, petName + " • " + this.branch.getRuTitle(), left + 180, top - 8, 0xFFF7D87A);

        // Уровень + XP-полоса + Очки
        graphics.drawCenteredString(this.font, String.valueOf(bLvl), left + 180, top + 12, 0xFF7CE87C);
        int barX = left + 96;
        int barW = 168;
        int fillW = (int) Math.round(Math.min(1.0D, (double) bXp / Math.max(1, nextXp)) * barW);
        graphics.fill(barX, top + 23, barX + barW, top + 27, 0xFF202530);
        graphics.fill(barX, top + 23, barX + fillW, top + 27, 0xFF55DA5E);
        graphics.drawString(this.font, "Очки: " + pts, left + 286, top + 14, pts > 0 ? 0xFFF7D87A : 0xFFAAB4C2);

        // 5 цветных колонок тиров (Дерево -> Камень -> Железо -> Алмаз -> Незерит)
        int colW = 66;
        for (int c = 0; c < 5; c++) {
            int cx = left + 12 + c * 68;
            graphics.fill(cx, top + 34, cx + colW, top + 196, TIER_COLORS[c]);
            graphics.renderItem(TIER_ICONS[c], cx + 25, top + 38);
        }

        // Соединительные линии между узлами
        for (NodeWidget nw : this.widgets) {
            SkillNode pre = nw.node().getPrerequisite();
            if (pre != null) {
                for (NodeWidget pw : this.widgets) {
                    if (pw.node() == pre) {
                        int x1 = pw.x() + 14;
                        int y1 = pw.y() + 14;
                        int x2 = nw.x() + 14;
                        int y2 = nw.y() + 14;
                        int lineCol = (pw.unlocked() && nw.unlocked()) ? 0xFFF7D87A : 0xFF20242E;
                        graphics.fill(Math.min(x1, x2), y1 - 1, Math.max(x1, x2), y1 + 2, lineCol);
                        graphics.fill(x2 - 1, Math.min(y1, y2), x2 + 2, Math.max(y1, y2), lineCol);
                    }
                }
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);

        // Отрисовка узлов (Открыт / Доступен / '?' закрыт)
        for (NodeWidget nw : this.widgets) {
            int x = nw.x();
            int y = nw.y();
            int bg = nw.unlocked() ? 0xFF2C3442 : (nw.available() ? 0xFF1F3B24 : 0xFF181A22);
            int br = nw.unlocked() ? 0xFFF5CA5C : (nw.available() ? 0xFF5EE068 : 0xFF525866);
            graphics.fill(x, y, x + 28, y + 28, bg);
            graphics.fill(x, y, x + 28, y + 2, br);
            graphics.fill(x, y + 26, x + 28, y + 28, br);
            graphics.fill(x, y, x + 2, y + 28, br);
            graphics.fill(x + 26, y, x + 28, y + 28, br);

            if (nw.unlocked() || nw.available()) {
                graphics.renderItem(nw.node().getIconItem().getDefaultInstance(), x + 6, y + 6);
            } else {
                graphics.drawCenteredString(this.font, "?", x + 14, y + 10, 0xFF8C96A4);
            }
        }

        // Тултип при наведении на любой узел
        for (NodeWidget nw : this.widgets) {
            if (nw.contains(mouseX, mouseY)) {
                renderNodeTooltip(graphics, nw, mouseX, mouseY);
                break;
            }
        }
    }

    private void renderNodeTooltip(GuiGraphics g, NodeWidget nw, int mx, int my) {
        SkillNode node = nw.node();
        String status = nw.unlocked()
                ? "§a✓ Изучено"
                : (nw.available() ? "§eНажми, чтобы изучить (1 очко)" : "§cНужен ур." + node.getRequiredLevel() + " ветки");
        List<String> lines = List.of(
                node.getRuName(),
                node.getRuDescription(),
                status
        );
        int maxW = 0;
        for (String l : lines) {
            maxW = Math.max(maxW, this.font.width(l));
        }
        int boxW = Math.min(250, maxW + 14);
        int boxH = lines.size() * 12 + 10;
        int tx = Math.min(mx + 10, this.width - boxW - 6);
        int ty = Math.max(6, my - boxH - 6);
        g.fill(tx, ty, tx + boxW, ty + boxH, 0xF2120820);
        g.fill(tx, ty, tx + boxW, ty + 1, 0xFF8250DF);
        g.fill(tx, ty + boxH - 1, tx + boxW, ty + boxH, 0xFF422280);
        for (int i = 0; i < lines.size(); i++) {
            String txt = this.font.width(lines.get(i)) > boxW - 10
                    ? this.font.plainSubstrByWidth(lines.get(i), boxW - 16) + "…"
                    : lines.get(i);
            g.drawString(this.font, txt, tx + 6, ty + 6 + i * 12, i == 0 ? 0xFFF7D87A : 0xFFE6ECF4);
        }
    }

    private static void drawGoldFrame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xEA12141B);
        g.fill(x, y, x + w, y + 2, 0xFFD4A64A);
        g.fill(x, y + h - 2, x + w, y + h, 0xFF6B4D1E);
        g.fill(x, y, x + 2, y + h, 0xFFD4A64A);
        g.fill(x + w - 2, y, x + w, y + h, 0xFF6B4D1E);
        // Золотые уголки
        g.fill(x - 1, y - 1, x + 7, y + 3, 0xFFF7D87A);
        g.fill(x + w - 7, y - 1, x + w + 1, y + 3, 0xFFF7D87A);
        g.fill(x - 1, y + h - 3, x + 7, y + h + 1, 0xFFF7D87A);
        g.fill(x + w - 7, y + h - 3, x + w + 1, y + h + 1, 0xFFF7D87A);
    }

    private static int getBranchLevel(BoryaSyncPayload sync, SkillBranch branch) {
        if (sync == null || branch.ordinal() >= sync.branchLevels().length) return 1;
        return sync.branchLevels()[branch.ordinal()];
    }

    private static int getBranchXp(BoryaSyncPayload sync, SkillBranch branch) {
        if (sync == null || branch.ordinal() >= sync.branchXp().length) return 0;
        return sync.branchXp()[branch.ordinal()];
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
