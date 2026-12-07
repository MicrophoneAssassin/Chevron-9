package dev.sgcommand.block;

import com.mojang.serialization.MapCodec;
import dev.sgcommand.gate.GateShape;
import dev.sgcommand.registry.ModBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Invisible, solid filler for the Stargate ring. Breaking any piece breaks the whole gate
 * (the controller drops the Stargate item).
 */
public class StargateFrameBlock extends Block {
    public static final MapCodec<StargateFrameBlock> CODEC = simpleCodec(StargateFrameBlock::new);

    public StargateFrameBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            BlockPos controller = findController(level, pos);
            if (controller != null) {
                level.destroyBlock(controller, true);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    public static BlockPos findController(BlockGetter level, BlockPos framePos) {
        for (BlockPos p : BlockPos.betweenClosed(framePos.offset(-3, -6, -3), framePos.offset(3, 0, 3))) {
            BlockState s = level.getBlockState(p);
            if (s.is(ModBlocks.STARGATE.get()) && GateShape.isRingCell(p, s.getValue(StargateBlock.FACING), framePos)) {
                return p.immutable();
            }
        }
        return null;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }
}
