package com.borya.networking;

import com.borya.BoryaMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record BoryaSubtitlePayload(
        String speakerName,
        String translationKey,
        String arg,
        String fallbackLine,
        int accentRgb
) implements CustomPacketPayload {

    public static final Type<BoryaSubtitlePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "subtitle"));

    public static final StreamCodec<FriendlyByteBuf, BoryaSubtitlePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUtf(p.speakerName);
                buf.writeUtf(p.translationKey);
                buf.writeUtf(p.arg);
                buf.writeUtf(p.fallbackLine);
                buf.writeInt(p.accentRgb);
            },
            buf -> new BoryaSubtitlePayload(
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readInt()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
