package com.borya.client.screen;

import com.borya.client.BoryaClientCache;
import com.borya.client.BoryaSkinManager;
import com.borya.client.BoryaSkinManager.SkinEntry;
import com.borya.networking.BoryaCommandPayload;
import com.borya.networking.BoryaCommandPayload.CommandType;
import com.borya.networking.BoryaSyncPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

public final class BoryaCustomizeScreen extends Screen {

    private enum Mode {
        SKINS,
        DYES
    }

    private static final int[] DYE_RGB = {
            0xFFF0F2F5, 0xFFE8802A, 0xFFC252B8, 0xFF58AEE0,
            0xFFEEC838, 0xFF7CC634, 0xFFEE92B0, 0xFF4A4E56,
            0xFFA2A6AC, 0xFF2498A6, 0xFF883EB6, 0xFF3852B6,
            0xFF805434, 0xFF4E7C2E, 0xFFB83030, 0xFF1A1A22
    };

    private final int entityId;
    private Mode mode = Mode.SKINS;
    private int skinPage = 0;
    private String selectedSkin;
    private EditBox nameBox;

    public BoryaCustomizeScreen(int entityId) {
        super(Component.translatable("gui.borya.custom.title"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width / 2;
        int top = Math.max(10, (this.height - 230) / 2);

        BoryaSyncPayload sync = BoryaClientCache.getLastSync();
        String currentName = this.nameBox != null
                ? this.nameBox.getValue()
                : (sync != null ? sync.companionName() : "Боря");
        if (this.selectedSkin == null) {
            this.selectedSkin = sync != null ? sync.skinId() : "borya";
        }
        String currentSkin = this.selectedSkin;

        this.nameBox = new EditBox(this.font, cx - 122, top + 24, 168, 20, Component.translatable("gui.borya.custom.name_box"));
        this.nameBox.setMaxLength(24);
        this.nameBox.setValue(currentName);
        this.addRenderableWidget(this.nameBox);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.borya.custom.save_name"), b -> {
            String val = this.nameBox.getValue().trim();
            if (!val.isEmpty()) {
                ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.SET_NAME, val));
            }
        }).bounds(cx + 52, top + 24, 70, 20).build());

        Button skinsTab = Button.builder(Component.translatable("gui.borya.custom.tab_skins"), b -> {
            this.mode = Mode.SKINS;
            this.rebuildWidgets();
        }).bounds(cx - 122, top + 50, 120, 20).build();
        skinsTab.active = (this.mode != Mode.SKINS);
        this.addRenderableWidget(skinsTab);

        Button dyesTab = Button.builder(Component.translatable("gui.borya.custom.tab_dyes"), b -> {
            this.mode = Mode.DYES;
            this.rebuildWidgets();
        }).bounds(cx + 2, top + 50, 120, 20).build();
        dyesTab.active = (this.mode != Mode.DYES);
        this.addRenderableWidget(dyesTab);

        if (this.mode == Mode.SKINS) {
            List<SkinEntry> all = BoryaSkinManager.getAllSkins();
            int pageSize = 8;
            int totalPages = Math.max(1, (all.size() + pageSize - 1) / pageSize);
            if (this.skinPage >= totalPages) this.skinPage = totalPages - 1;
            int start = this.skinPage * pageSize;
            int end = Math.min(all.size(), start + pageSize);

            for (int i = start; i < end; i++) {
                SkinEntry entry = all.get(i);
                int idx = i - start;
                int col = idx % 2;
                int row = idx / 2;
                int bx = cx - 122 + col * 124;
                int by = top + 76 + row * 23;
                String localizedName = entry.custom()
                        ? entry.displayName()
                        : I18n.get("gui.borya.skin." + entry.id());
                String prefix = entry.id().equals(currentSkin) ? "★ " : (entry.custom() ? "[PNG] " : "");
                Button btn = Button.builder(Component.literal(prefix + localizedName), b -> {
                    this.selectedSkin = entry.id();
                    ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.SET_SKIN, entry.id()));
                    this.rebuildWidgets();
                }).bounds(bx, by, 120, 20).build();
                this.addRenderableWidget(btn);
            }

            if (totalPages > 1) {
                Button prev = Button.builder(Component.literal("‹"), b -> {
                    if (this.skinPage > 0) {
                        this.skinPage--;
                        this.rebuildWidgets();
                    }
                }).bounds(cx - 122, top + 170, 22, 20).build();
                prev.active = this.skinPage > 0;
                this.addRenderableWidget(prev);

                Button next = Button.builder(Component.literal("›"), b -> {
                    if (this.skinPage + 1 < totalPages) {
                        this.skinPage++;
                        this.rebuildWidgets();
                    }
                }).bounds(cx - 98, top + 170, 22, 20).build();
                next.active = this.skinPage + 1 < totalPages;
                this.addRenderableWidget(next);

                this.addRenderableWidget(Button.builder(Component.translatable("gui.borya.custom.reload_short"), b -> {
                    BoryaSkinManager.reloadCustomSkins();
                    this.rebuildWidgets();
                }).bounds(cx - 72, top + 170, 194, 20).build());
            } else {
                this.addRenderableWidget(Button.builder(Component.translatable("gui.borya.custom.reload"), b -> {
                    BoryaSkinManager.reloadCustomSkins();
                    this.rebuildWidgets();
                }).bounds(cx - 122, top + 170, 244, 20).build());
            }
        } else {
            for (int i = 0; i < 16; i++) {
                int col = i % 4;
                int row = i / 4;
                int bx = cx - 124 + col * 63;
                int by = top + 76 + row * 23;
                final int dyeId = i;
                this.addRenderableWidget(Button.builder(Component.literal("  " + I18n.get("gui.borya.dye." + i)), b -> {
                    ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.SET_SKIN, "borya"));
                    ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.SET_DYE, String.valueOf(dyeId)));
                }).bounds(bx, by, 60, 20).build());
            }
            this.addRenderableWidget(Button.builder(Component.translatable("gui.borya.custom.reset_dye"), b -> {
                ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.SET_SKIN, "borya"));
                ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.SET_DYE, "-1"));
            }).bounds(cx - 122, top + 170, 244, 20).build());
        }

        this.addRenderableWidget(Button.builder(Component.translatable("gui.borya.custom.done"), b -> {
            String val = this.nameBox.getValue().trim();
            if (!val.isEmpty()) {
                ClientPacketDistributor.sendToServer(new BoryaCommandPayload(this.entityId, CommandType.SET_NAME, val));
            }
            this.onClose();
        }).bounds(cx - 60, top + 204, 120, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int cx = this.width / 2;
        int top = Math.max(10, (this.height - 230) / 2);

        graphics.fill(cx - 134, top, cx + 134, top + 228, 0xE614161D);
        graphics.drawCenteredString(this.font, I18n.get("gui.borya.custom.title"), cx, top + 8, 0xFFF7D87A);

        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.mode == Mode.SKINS) {
            graphics.drawCenteredString(this.font, I18n.get("gui.borya.custom.hint_folder"), cx, top + 193, 0xFF9AC8E8);
        } else {
            for (int i = 0; i < 16; i++) {
                int col = i % 4;
                int row = i / 4;
                int bx = cx - 124 + col * 63;
                int by = top + 76 + row * 23;
                graphics.fill(bx + 3, by + 5, bx + 11, by + 15, DYE_RGB[i]);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
