package com.borya.memory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

public record KnownLocation(
        String kind,
        String dimension,
        int x,
        int y,
        int z,
        String label,
        int score
) {
    public static final Codec<KnownLocation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("kind").forGetter(KnownLocation::kind),
            Codec.STRING.fieldOf("dimension").forGetter(KnownLocation::dimension),
            Codec.INT.fieldOf("x").forGetter(KnownLocation::x),
            Codec.INT.fieldOf("y").forGetter(KnownLocation::y),
            Codec.INT.fieldOf("z").forGetter(KnownLocation::z),
            Codec.STRING.fieldOf("label").forGetter(KnownLocation::label),
            Codec.INT.fieldOf("score").forGetter(KnownLocation::score)
    ).apply(instance, KnownLocation::new));

    public BlockPos toBlockPos() {
        return new BlockPos(this.x, this.y, this.z);
    }

    public KnownLocation withScore(int newScore) {
        return new KnownLocation(this.kind, this.dimension, this.x, this.y, this.z, this.label, newScore);
    }
}
