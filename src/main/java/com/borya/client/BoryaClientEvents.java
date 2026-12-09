package com.borya.client;

import com.borya.BoryaMod;
import com.borya.client.model.BoryaModel;
import com.borya.client.renderer.BoryaRenderer;
import com.borya.client.screen.BoryaCommandWheelScreen;
import com.borya.client.screen.BoryaCustomizeScreen;
import com.borya.client.screen.BoryaHubScreen;
import com.borya.client.screen.BoryaSkillsRadialScreen;
import com.borya.entity.BoryaEntity;
import com.borya.entity.ModEntities;
import com.borya.networking.BoryaCommandPayload;
import com.borya.networking.BoryaSyncPayload;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import com.borya.networking.BoryaSubtitlePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;

@EventBusSubscriber(modid = BoryaMod.MOD_ID, value = Dist.CLIENT)
public final class BoryaClientEvents {

    public static final KeyMapping.Category BORYA_KEY_CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "main"));

    public static final KeyMapping KEY_PROFILE = new KeyMapping(
            "key.borya.profile", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, BORYA_KEY_CATEGORY);
    public static final KeyMapping KEY_COMMAND_WHEEL = new KeyMapping(
            "key.borya.commands", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, BORYA_KEY_CATEGORY);
    public static final KeyMapping KEY_SKILLS = new KeyMapping(
            "key.borya.skills", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, BORYA_KEY_CATEGORY);
    public static final KeyMapping KEY_DIAGNOSTIC = new KeyMapping(
            "key.borya.diagnostic", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, BORYA_KEY_CATEGORY);

    private BoryaClientEvents() {
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BoryaModel.LAYER_LOCATION, BoryaModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BORYA.get(), BoryaRenderer::new);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(BORYA_KEY_CATEGORY);
        event.register(KEY_PROFILE);
        event.register(KEY_COMMAND_WHEEL);
        event.register(KEY_SKILLS);
        event.register(KEY_DIAGNOSTIC);
    }

    @SubscribeEvent
    public static void registerClientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(BoryaSyncPayload.TYPE, (payload, context) ->
                context.enqueueWork(() -> {
                    BoryaClientCache.update(payload);
                    if (payload.openCustomize()) {
                        Minecraft mc = Minecraft.getInstance();
                        if (mc.screen == null) {
                            mc.setScreen(new BoryaCustomizeScreen(payload.entityId()));
                        }
                    }
                }));
        event.register(BoryaSubtitlePayload.TYPE, (payload, context) ->
                context.enqueueWork(() ->
                        BoryaSubtitleOverlay.pushLine(payload.speakerName(), payload.translationKey(), payload.arg(), payload.fallbackLine(), payload.accentRgb())));
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        BoryaSubtitleOverlay.render(event.getGuiGraphics());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        BoryaSubtitleOverlay.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) {
            return;
        }

        if (KEY_PROFILE.consumeClick()) {
            openHub(mc, BoryaHubScreen.Tab.PROFILE);
        } else if (KEY_SKILLS.consumeClick()) {
            BoryaEntity nearest = findNearestBorya(mc);
            if (nearest != null) {
                ClientPacketDistributor.sendToServer(
                        new BoryaCommandPayload(nearest.getId(), BoryaCommandPayload.CommandType.REQUEST_SYNC, ""));
                mc.setScreen(new BoryaSkillsRadialScreen(nearest.getId()));
            } else if (mc.player != null) {
                mc.player.displayClientMessage(Component.literal("Питомец далеко или отсутствует поблизости."), true);
            }
        } else if (KEY_COMMAND_WHEEL.consumeClick()) {
            BoryaEntity nearest = findNearestBorya(mc);
            if (nearest != null) {
                ClientPacketDistributor.sendToServer(
                        new BoryaCommandPayload(nearest.getId(), BoryaCommandPayload.CommandType.REQUEST_SYNC, ""));
                mc.setScreen(new BoryaCommandWheelScreen(nearest.getId()));
            } else {
                mc.player.displayClientMessage(Component.literal("Боря далеко или отсутствует поблизости."), true);
            }
        } else if (KEY_DIAGNOSTIC.consumeClick()) {
            BoryaEntity nearest = findNearestBorya(mc);
            if (nearest != null) {
                ClientPacketDistributor.sendToServer(
                        new BoryaCommandPayload(nearest.getId(), BoryaCommandPayload.CommandType.DIAGNOSTIC_MARK, "Клавиша B"));
            }
        }
    }

    private static void openHub(Minecraft mc, BoryaHubScreen.Tab tab) {
        BoryaEntity nearest = findNearestBorya(mc);
        if (nearest != null) {
            ClientPacketDistributor.sendToServer(
                    new BoryaCommandPayload(nearest.getId(), BoryaCommandPayload.CommandType.REQUEST_SYNC, ""));
            mc.setScreen(new BoryaHubScreen(nearest.getId(), tab));
        } else if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("Боря далеко или отсутствует поблизости."), true);
        }
    }

    private static BoryaEntity findNearestBorya(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            return null;
        }
        var nearby = mc.level.getEntitiesOfClass(BoryaEntity.class, mc.player.getBoundingBox().inflate(64.0D));
        var own = nearby.stream()
                .filter(b -> mc.player.getUUID().equals(b.getSyncedOwnerUuid()))
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(mc.player)));
        if (own.isPresent()) {
            return own.get();
        }
        return nearby.stream()
                .filter(b -> b.getSyncedOwnerUuid() == null)
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(mc.player)))
                .orElse(null);
    }
}
