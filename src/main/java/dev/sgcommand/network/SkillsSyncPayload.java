package dev.sgcommand.network;

import dev.sgcommand.SGCommand;
import dev.sgcommand.skill.PlayerSkills;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: the player's full skill data, plus the server's level cap. */
public record SkillsSyncPayload(PlayerSkills skills, int levelCap) implements CustomPacketPayload {
    public static final Type<SkillsSyncPayload> TYPE = new Type<>(SGCommand.id("skills_sync"));
    public static final StreamCodec<ByteBuf, SkillsSyncPayload> STREAM_CODEC = StreamCodec.composite(
            PlayerSkills.STREAM_CODEC, SkillsSyncPayload::skills,
            ByteBufCodecs.VAR_INT, SkillsSyncPayload::levelCap,
            SkillsSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
