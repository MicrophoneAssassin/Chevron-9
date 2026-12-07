package dev.sgcommand.network;

import dev.sgcommand.SGCommand;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: spend a perk point on the next rank of this perk. */
public record BuyPerkPayload(String perkId) implements CustomPacketPayload {
    public static final Type<BuyPerkPayload> TYPE = new Type<>(SGCommand.id("buy_perk"));
    public static final StreamCodec<ByteBuf, BuyPerkPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), BuyPerkPayload::perkId,
            BuyPerkPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
