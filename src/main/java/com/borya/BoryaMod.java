package com.borya;

import com.borya.config.BoryaConfig;
import com.borya.entity.ModAttachments;
import com.borya.entity.ModEntities;
import com.borya.interaction.BoryaChatListener;
import com.borya.interaction.BoryaCommands;
import com.borya.interaction.BoryaWorldEvents;
import com.borya.interaction.ModItems;
import com.borya.networking.BoryaNetworking;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(BoryaMod.MOD_ID)
public final class BoryaMod {

    public static final String MOD_ID = "borya";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BoryaMod(IEventBus modEventBus, ModContainer modContainer) {
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);

        modEventBus.addListener(ModEntities::registerAttributes);
        modEventBus.addListener(ModItems::addCreativeTabs);
        modEventBus.addListener(BoryaNetworking::registerPayloads);

        modContainer.registerConfig(ModConfig.Type.COMMON, BoryaConfig.SPEC);

        NeoForge.EVENT_BUS.addListener(BoryaWorldEvents::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(BoryaWorldEvents::onPlayerChangedDimension);
        NeoForge.EVENT_BUS.addListener(BoryaWorldEvents::onServerStopping);
        NeoForge.EVENT_BUS.addListener(BoryaWorldEvents::onPlayerSleepCheck);
        NeoForge.EVENT_BUS.addListener(BoryaWorldEvents::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(BoryaWorldEvents::onBlockPlace);
        NeoForge.EVENT_BUS.addListener(BoryaChatListener::onServerChat);
        NeoForge.EVENT_BUS.addListener(BoryaWorldEvents::onServerTick);
        NeoForge.EVENT_BUS.addListener(BoryaCommands::register);

        LOGGER.info("Borya Autonomous Companion initialized (v1.1.0 + Chat AI).");
    }
}
