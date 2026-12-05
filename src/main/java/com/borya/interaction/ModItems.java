package com.borya.interaction;

import com.borya.BoryaMod;
import com.borya.entity.ModEntities;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(BoryaMod.MOD_ID);

    public static final DeferredItem<SpawnEggItem> BORYA_SPAWN_EGG = ITEMS.registerItem(
            "borya_spawn_egg",
            properties -> new SpawnEggItem(properties.spawnEgg(ModEntities.BORYA.get()))
    );

    private ModItems() {
    }

    public static void addCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(BORYA_SPAWN_EGG);
        }
    }
}
