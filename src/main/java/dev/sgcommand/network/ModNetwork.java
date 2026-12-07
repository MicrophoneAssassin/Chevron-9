package dev.sgcommand.network;

import dev.sgcommand.block.DhdBlock;
import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.registry.ModBlocks;
import dev.sgcommand.skill.ModAttachments;
import dev.sgcommand.skill.Perk;
import dev.sgcommand.skill.SkillEvents;
import dev.sgcommand.skill.SkillManager;
import dev.sgcommand.skill.SkillMath;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");
        registrar.playToServer(DialPayload.TYPE, DialPayload.STREAM_CODEC, ModNetwork::handleDial);
        registrar.playToServer(CloseGatePayload.TYPE, CloseGatePayload.STREAM_CODEC, ModNetwork::handleClose);
        registrar.playToServer(BuyPerkPayload.TYPE, BuyPerkPayload.STREAM_CODEC, ModNetwork::handleBuyPerk);
        registrar.playToClient(SkillsSyncPayload.TYPE, SkillsSyncPayload.STREAM_CODEC, ModNetwork::handleSkillsSync);
    }

    private static void handleDial(DialPayload payload, IPayloadContext ctx) {
        StargateBlockEntity gate = gateFor(ctx, payload.dhdPos());
        if (gate == null) {
            return;
        }
        ServerPlayer player = (ServerPlayer) ctx.player();
        Component error = gate.startDialing(payload.address(),
                SkillEvents.chevronTicksFor(player, StargateBlockEntity.CHEVRON_TICKS));
        if (error != null) {
            player.displayClientMessage(error, true);
        } else {
            player.level().playSound(null, payload.dhdPos(), SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 1.0f, 0.6f);
            SkillEvents.onDial(player);
        }
    }

    private static void handleClose(CloseGatePayload payload, IPayloadContext ctx) {
        StargateBlockEntity gate = gateFor(ctx, payload.dhdPos());
        if (gate == null) {
            return;
        }
        ServerPlayer player = (ServerPlayer) ctx.player();
        Component error = gate.closeFromDhd((ServerLevel) player.level());
        if (error != null) {
            player.displayClientMessage(error, true);
        }
    }

    private static void handleBuyPerk(BuyPerkPayload payload, IPayloadContext ctx) {
        Perk perk = Perk.byId(payload.perkId());
        if (perk == null || !(ctx.player() instanceof ServerPlayer player)) {
            return;
        }
        Component error = SkillManager.buyPerk(player, perk);
        if (error != null) {
            player.displayClientMessage(error, true);
        }
    }

    /** Runs on the client: store the synced skills on the local player. */
    private static void handleSkillsSync(SkillsSyncPayload payload, IPayloadContext ctx) {
        SkillMath.clientLevelCap = payload.levelCap();
        ctx.player().setData(ModAttachments.SKILLS, payload.skills());
    }

    /** Validates that the player is really standing at a real DHD, then finds its gate. */
    private static StargateBlockEntity gateFor(IPayloadContext ctx, net.minecraft.core.BlockPos dhdPos) {
        if (!(ctx.player() instanceof ServerPlayer player)) {
            return null;
        }
        if (player.distanceToSqr(Vec3.atCenterOf(dhdPos)) > 64.0 || !player.level().isLoaded(dhdPos)
                || !player.level().getBlockState(dhdPos).is(ModBlocks.DHD.get())) {
            return null;
        }
        StargateBlockEntity gate = DhdBlock.findGate(player.level(), dhdPos);
        if (gate == null) {
            player.displayClientMessage(Component.translatable("sgcommand.message.no_gate"), true);
        }
        return gate;
    }
}
