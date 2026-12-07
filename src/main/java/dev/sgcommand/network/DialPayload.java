package dev.sgcommand.network;

import dev.sgcommand.SGCommand;
import dev.sgcommand.gate.Glyphs;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: dial this 6-glyph address from the gate linked to the DHD at dhdPos. */
public record DialPayload(BlockPos dhdPos, List<Integer> address) implements CustomPacketPayload {
    public static final Type<DialPayload> TYPE = new Type<>(SGCommand.id("dial"));
    public static final StreamCodec<ByteBuf, DialPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DialPayload::dhdPos,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(Glyphs.ADDRESS_LENGTH)), DialPayload::address,
            DialPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
