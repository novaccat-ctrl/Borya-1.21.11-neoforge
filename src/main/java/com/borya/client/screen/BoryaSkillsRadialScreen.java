package com.borya.client.screen;

import com.borya.client.BoryaClientCache;
import com.borya.entity.BoryaEntity;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

public final class BoryaSkillsRadialScreen extends Screen {

    private record NodeSpot(SkillBranch branch, int cx, int cy, int level, boolean available, boolean locked) {
    }

    private final int entityId;
    private final List<NodeSpot> spots = new ArrayList<>();

    public BoryaSkillsRadialScreen(int entityId) {
        super(Component.literal("Навыки питомца"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        super.init();
        this.spots.clear();
        int cx = this.width / 2;
        int cy = this.height / 2;
        BoryaSyncPayload sync = BoryaClientCache.getLastSync();

        SkillBranch[] ring = {
                SkillBranch.CRAFTING,    // 12 часов (верх)
                SkillBranch.HUSBANDRY,   // 2 часа
                SkillBranch.EXPLORATION, // 4 часа
                SkillBranch.FRIENDSHIP,  // 6 часов (низ)
                SkillBranch.FARMING,     // 8 часов
                SkillBranch.MINING       // 10 часов
        };

        int rx = Math.min(130, Math.max(88, this.width / 4));
        int ry = Math.min(82, Math.max(58, this.height / 3 - 8));

        for (int i = 0; i < ring.length; i++) {
            double angle = -Math.PI / 2.0D + i * (Math.PI / 3.0D);
            int bx = (int) Math.round(cx + Math.cos(angle) * rx);
            int by = (int) Math.round(cy + Math.sin(angle) * ry);

            SkillBranch br = ring[i];
            int lvl = getBranchLevel(sync, br);
            boolean avail = hasAvailableNode(sync, br);
            boolean anyUnlocked = hasAnyUnlocked(sync, br);
            boolean locked = !anyUnlocked && !avail && lvl <= 1;

            this.spots.add(new NodeSpot(br, bx, by, lvl, avail, locked));
            this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.REQUEST_SYNC, ""));
                Minecraft.getInstance().setScreen(new BoryaBranchTreeScreen(this.entityId, br));
            }).bounds(bx - 18, by - 18, 36, 36).build());
        }

        this.addRenderableWidget(Button.builder(Component.literal("Готово"), b -> this.onClose())
                .bounds(cx - 56, this.height - 28, 112, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x7A090B10);
        int cx = this.width / 2;
        int cy = this.height / 2;

        BoryaSyncPayload sync = BoryaClientCache.getLastSync();
        String name = sync != null ? sync.companionName() : "Боря";
        int pts = sync != null ? sync.skillPoints() : 0;

        graphics.drawCenteredString(this.font, "Навыки: " + name, cx, 12, 0xFFF7D87A);
        graphics.drawCenteredString(this.font, "Свободные очки знаний: " + pts, cx, 24, pts > 0 ? 0xFF72EA7C : 0xFFB8C4D0);

        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(this.entityId) instanceof BoryaEntity boryaEntity) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics, cx - 44, cy - 58, cx + 44, cy + 52,
                    40, 0.0625F, (float) mouseX, (float) mouseY, boryaEntity
            );
        }

        super.render(graphics, mouseX, mouseY, partialTick);

        for (NodeSpot spot : this.spots) {
            int bx = spot.cx();
            int by = spot.cy();
            int border = spot.available() ? 0xFF5EE068 : (spot.locked() ? 0xFF4C5260 : 0xFFE5C15C);
            graphics.fill(bx - 16, by - 16, bx + 16, by + 16, 0xEE181B24);
            graphics.fill(bx - 16, by - 16, bx + 16, by - 14, border);
            graphics.fill(bx - 16, by + 14, bx + 16, by + 16, border);
            graphics.fill(bx - 16, by - 16, bx - 14, by + 16, border);
            graphics.fill(bx + 14, by - 16, bx + 16, by + 16, border);

            graphics.renderItem(branchIcon(spot.branch()), bx - 8, by - 8);
            if (spot.available()) {
                graphics.fill(bx + 7, by - 15, bx + 15, by - 7, 0xFF39C646);
                graphics.drawString(this.font, "+", bx + 9, by - 15, 0xFFFFFFFF, false);
            }
            graphics.drawString(this.font, "ур." + spot.level(), bx + 6, by + 6, 0xFFF7D87A, true);
            graphics.drawCenteredString(this.font, spot.branch().getRuTitle(), bx, by + 20, 0xFFEAF0F8);
        }
    }

    private static boolean hasAnyUnlocked(BoryaSyncPayload sync, SkillBranch branch) {
        if (sync == null) return false;
        for (SkillNode n : SkillNode.values()) {
            if (n.getBranch() == branch && sync.unlockedSkills().contains(n.getId())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAvailableNode(BoryaSyncPayload sync, SkillBranch branch) {
        if (sync == null || sync.skillPoints() <= 0) return false;
        int lvl = getBranchLevel(sync, branch);
        for (SkillNode n : SkillNode.values()) {
            if (n.getBranch() == branch
                    && !sync.unlockedSkills().contains(n.getId())
                    && lvl >= n.getRequiredLevel()
                    && (n.getPrerequisite() == null || sync.unlockedSkills().contains(n.getPrerequisite().getId()))) {
                return true;
            }
        }
        return false;
    }

    private static int getBranchLevel(BoryaSyncPayload sync, SkillBranch branch) {
        if (sync == null || branch.ordinal() >= sync.branchLevels().length) return 1;
        return sync.branchLevels()[branch.ordinal()];
    }

    private static ItemStack branchIcon(SkillBranch branch) {
        return switch (branch) {
            case MINING -> Items.IRON_PICKAXE.getDefaultInstance();
            case CRAFTING -> Items.CRAFTING_TABLE.getDefaultInstance();
            case HUSBANDRY -> Items.WHEAT.getDefaultInstance();
            case FARMING -> Items.GOLDEN_HOE.getDefaultInstance();
            case EXPLORATION -> Items.IRON_SWORD.getDefaultInstance();
            case FRIENDSHIP -> Items.TOTEM_OF_UNDYING.getDefaultInstance();
        };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
