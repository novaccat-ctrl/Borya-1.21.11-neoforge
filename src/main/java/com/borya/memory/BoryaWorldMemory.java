package com.borya.memory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class BoryaWorldMemory extends SavedData {

    public record CompanionArchive(BoryaMemory memory, BoryaLearning learning, long lastSeenGameTime) {
        public static final Codec<CompanionArchive> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BoryaMemory.CODEC.fieldOf("memory").forGetter(CompanionArchive::memory),
                BoryaLearning.CODEC.fieldOf("learning").forGetter(CompanionArchive::learning),
                Codec.LONG.fieldOf("lastSeenGameTime").forGetter(CompanionArchive::lastSeenGameTime)
        ).apply(instance, CompanionArchive::new));
    }

    private static final Codec<BoryaWorldMemory> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, CompanionArchive.CODEC)
                    .fieldOf("archives")
                    .forGetter(data -> data.archives)
    ).apply(instance, BoryaWorldMemory::new));

    public static final SavedDataType<BoryaWorldMemory> TYPE = new SavedDataType<>(
            "borya_world_memory",
            (Supplier<BoryaWorldMemory>) BoryaWorldMemory::new,
            CODEC,
            (DataFixTypes) null
    );

    private final Map<String, CompanionArchive> archives;

    public BoryaWorldMemory() {
        this(new HashMap<>());
    }

    private BoryaWorldMemory(Map<String, CompanionArchive> archives) {
        this.archives = new HashMap<>(archives);
    }

    public static BoryaWorldMemory get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public void saveArchive(UUID boryaUuid, BoryaMemory memory, BoryaLearning learning, long gameTime) {
        this.archives.put(boryaUuid.toString(), new CompanionArchive(memory, learning, gameTime));
        this.setDirty();
    }

    public CompanionArchive getArchive(UUID boryaUuid) {
        return this.archives.get(boryaUuid.toString());
    }
}
