package dev.sgcommand.item;

import dev.sgcommand.registry.ModSounds;
import dev.sgcommand.block.StargateFrameBlock;
import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A gate iris. Use it on any part of a Stargate ring to fit it; control it with an Iris Control panel. */
public class IrisItem extends Item {
    public IrisItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        BlockPos controller = state.is(ModBlocks.STARGATE.get()) ? pos
                : state.is(ModBlocks.STARGATE_FRAME.get()) ? StargateFrameBlock.findController(level, pos) : null;
        if (controller == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = ctx.getPlayer();
        if (level.getBlockEntity(controller) instanceof StargateBlockEntity gate) {
            if (gate.installIris()) {
                if (player == null || !player.getAbilities().instabuild) {
                    ctx.getItemInHand().shrink(1);
                }
                level.playSound(null, controller, ModSounds.IRIS_INSTALL.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
                if (player != null) {
                    player.displayClientMessage(Component.translatable("sgcommand.message.iris_fitted"), true);
                }
            } else if (player != null) {
                player.displayClientMessage(Component.translatable("sgcommand.message.iris_already"), true);
            }
        }
        return InteractionResult.CONSUME;
    }
}
