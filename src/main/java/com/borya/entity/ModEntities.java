package com.borya.entity;

import com.borya.BoryaMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModEntities {

    public static final DeferredRegister.Entities ENTITY_TYPES =
            DeferredRegister.createEntities(BoryaMod.MOD_ID);

    public static final Supplier<EntityType<BoryaEntity>> BORYA =
            ENTITY_TYPES.registerEntityType(
                    "borya",
                    BoryaEntity::new,
                    MobCategory.CREATURE,
                    builder -> builder
                            .sized(0.6F, 1.8F)
                            .eyeHeight(1.62F)
                            .clientTrackingRange(10)
                            .updateInterval(3)
            );

    private ModEntities() {
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(BORYA.get(), BoryaEntity.createAttributes().build());
    }
}
