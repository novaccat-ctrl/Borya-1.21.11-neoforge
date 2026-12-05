package com.borya.memory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record MemoryEntry(
        long gameTime,
        String category,
        String summary,
        int x,
        int y,
        int z,
        int importance
) {
    public static final Codec<MemoryEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("gameTime").forGetter(MemoryEntry::gameTime),
            Codec.STRING.fieldOf("category").forGetter(MemoryEntry::category),
            Codec.STRING.fieldOf("summary").forGetter(MemoryEntry::summary),
            Codec.INT.fieldOf("x").forGetter(MemoryEntry::x),
            Codec.INT.fieldOf("y").forGetter(MemoryEntry::y),
            Codec.INT.fieldOf("z").forGetter(MemoryEntry::z),
            Codec.INT.fieldOf("importance").forGetter(MemoryEntry::importance)
    ).apply(instance, MemoryEntry::new));
}
