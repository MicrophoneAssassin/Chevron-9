package dev.sgcommand.combat;

import dev.sgcommand.block.DhdBlock;
import dev.sgcommand.blockentity.StargateBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Garage Door Opener: near a gate with an outgoing wormhole, sends the code that opens the iris at
 * the other end (so you can come home to the SGC with its iris shut).
 */
public class GdoItem extends Item {
    public GdoItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        player.getCooldowns().addCooldown(this, 20);
        StargateBlockEntity gate = DhdBlock.findGate(level, player.blockPosition());
        StargateBlockEntity remote = gate != null && gate.isOutgoing() ? gate.getRemoteGate((ServerLevel) level) : null;
        if (remote == null) {
            player.displayClientMessage(Component.translatable("sgcommand.gdo.no_wormhole"), true);
            return InteractionResultHolder.consume(stack);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 1.0f, 1.6f);
        if (remote.isIrisClosed()) {
            remote.toggleIris();
            player.displayClientMessage(Component.translatable("sgcommand.gdo.accepted"), true);
        } else {
            player.displayClientMessage(Component.translatable("sgcommand.gdo.already_open"), true);
        }
        return InteractionResultHolder.consume(stack);
    }
}
