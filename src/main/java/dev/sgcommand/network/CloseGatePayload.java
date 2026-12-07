package dev.sgcommand.network;

import dev.sgcommand.SGCommand;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: shut down the wormhole (or abort dialing) on the gate linked to this DHD. */
public record CloseGatePayload(BlockPos dhdPos) implements CustomPacketPayload {
    public static final Type<CloseGatePayload> TYPE = new Type<>(SGCommand.id("close_gate"));
    public static final StreamCodec<ByteBuf, CloseGatePayload> STREAM_CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, CloseGatePayload::dhdPos, CloseGatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
