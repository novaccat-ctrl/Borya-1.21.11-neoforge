package com.borya.entity;

import com.borya.BoryaMod;
import com.mojang.serialization.Codec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, BoryaMod.MOD_ID);

    public static final Supplier<AttachmentType<Boolean>> BORYA_WORLD_SPAWNED =
            ATTACHMENT_TYPES.register(
                    "borya_world_spawned",
                    () -> AttachmentType.builder(() -> false)
                            .serialize(Codec.BOOL.fieldOf("borya_world_spawned"))
                            .build()
            );

    private ModAttachments() {
    }
}
