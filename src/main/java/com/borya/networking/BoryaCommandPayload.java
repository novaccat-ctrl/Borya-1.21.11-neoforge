package com.borya.networking;

import com.borya.BoryaMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record BoryaCommandPayload(
        int entityId,
        CommandType command,
        String argument
) implements CustomPacketPayload {

    public enum CommandType {
        FOLLOW,
        WAIT,
        RETURN_HOME,
        EXPLORE,
        REST,
        HELP,
        CHOP_WOOD,
        MINE_ORE,
        FEED_ANIMALS,
        ADVENTURE_TOGETHER,
        MARK_BED,
        UNLOCK_SKILL,
        REQUEST_SYNC,
        DIAGNOSTIC_MARK,
        WAKE_UP,
        OPEN_INVENTORY,
        SET_NAME,
        SET_SKIN,
        SET_DYE
    }

    public static final Type<BoryaCommandPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "command"));

    public static final StreamCodec<FriendlyByteBuf, BoryaCommandPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                buf.writeEnum(p.command);
                buf.writeUtf(p.argument);
            },
            buf -> new BoryaCommandPayload(
                    buf.readVarInt(),
                    buf.readEnum(CommandType.class),
                    buf.readUtf()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
