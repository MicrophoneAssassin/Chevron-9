package dev.sgcommand.network;

import dev.sgcommand.block.DhdBlock;
import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.registry.ModBlocks;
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
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(DialPayload.TYPE, DialPayload.STREAM_CODEC, ModNetwork::handleDial);
        registrar.playToServer(CloseGatePayload.TYPE, CloseGatePayload.STREAM_CODEC, ModNetwork::handleClose);
    }

    private static void handleDial(DialPayload payload, IPayloadContext ctx) {
        StargateBlockEntity gate = gateFor(ctx, payload.dhdPos());
        if (gate == null) {
            return;
        }
        ServerPlayer player = (ServerPlayer) ctx.player();
        Component error = gate.startDialing(payload.address());
        if (error != null) {
            player.displayClientMessage(error, true);
        } else {
            player.level().playSound(null, payload.dhdPos(), SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 1.0f, 0.6f);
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
