package dev.sgcommand.block;

import com.mojang.serialization.MapCodec;
import dev.sgcommand.blockentity.StargateBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Control panel that opens and closes the iris of the nearest Stargate (same range as a DHD). */
public class IrisControlBlock extends Block {
    public static final MapCodec<IrisControlBlock> CODEC = simpleCodec(IrisControlBlock::new);

    public IrisControlBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        StargateBlockEntity gate = DhdBlock.findGate(level, pos);
        if (gate == null) {
            player.displayClientMessage(Component.translatable("sgcommand.message.no_gate_iris"), true);
        } else if (!gate.hasIris()) {
            player.displayClientMessage(Component.translatable("sgcommand.message.no_iris"), true);
        } else {
            boolean closed = gate.toggleIris();
            player.displayClientMessage(Component.translatable(closed ? "sgcommand.message.iris_closing" : "sgcommand.message.iris_opening"), true);
        }
        return InteractionResult.CONSUME;
    }
}
