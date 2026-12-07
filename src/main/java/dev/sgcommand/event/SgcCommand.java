package dev.sgcommand.event;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.sgcommand.skill.Skill;
import dev.sgcommand.skill.SkillManager;
import java.util.Arrays;
import net.minecraft.commands.SharedSuggestionProvider;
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
 *   <li>{@code /sgc skills xp <skill> <amount>}: give yourself skill XP (for testing perks)</li>
 *   <li>{@code /sgc skills reset}: clear all your skill XP and perks</li>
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
                .then(Commands.literal("skills")
                        .then(Commands.literal("xp")
                                .then(Commands.argument("skill", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(Skill.values()).map(Skill::id), b))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                                .executes(ctx -> {
                                                    Skill skill = Skill.byId(StringArgumentType.getString(ctx, "skill"));
                                                    if (skill == null) {
                                                        ctx.getSource().sendFailure(Component.translatable("sgcommand.command.no_skill"));
                                                        return 0;
                                                    }
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    SkillManager.addXp(player, skill, IntegerArgumentType.getInteger(ctx, "amount"));
                                                    return 1;
                                                }))))
                        .then(Commands.literal("reset").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            SkillManager.get(player).resetAll();
                            SkillManager.applyAttributes(player);
                            SkillManager.sync(player);
                            ctx.getSource().sendSuccess(() -> Component.translatable("sgcommand.command.skills_reset"), false);
                            return 1;
                        })))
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
