package dev.sgcommand.event;

import com.mojang.brigadier.CommandDispatcher;
import dev.sgcommand.gate.SgcBase;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Operator commands for working on the SGC:
 * <ul>
 *   <li>{@code /sgc rebuild}: tear the base down and build it again from the current code</li>
 *   <li>{@code /sgc tp}: go to the SGC spawn point</li>
 * </ul>
 */
public final class SgcCommand {
    private SgcCommand() {}

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("sgc")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("rebuild").executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    ServerLevel sgc = SgcBase.ensure(source.getServer());
                    if (sgc == null) {
                        source.sendFailure(Component.translatable("sgcommand.message.no_sgc"));
                        return 0;
                    }
                    SgcBase.rebuild(sgc);
                    source.sendSuccess(() -> Component.translatable("sgcommand.command.rebuilt"), true);
                    return 1;
                }))
                .then(Commands.literal("tp").executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    ServerPlayer player = source.getPlayerOrException();
                    ServerLevel sgc = SgcBase.ensure(source.getServer());
                    if (sgc == null) {
                        source.sendFailure(Component.translatable("sgcommand.message.no_sgc"));
                        return 0;
                    }
                    player.teleportTo(sgc, SgcBase.SPAWN.x, SgcBase.SPAWN.y, SgcBase.SPAWN.z, SgcBase.SPAWN_YAW, 0.0f);
                    return 1;
                })));
    }
}
