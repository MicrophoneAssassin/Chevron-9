package dev.sgcommand.block;

import com.mojang.serialization.MapCodec;
import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.gate.GateShape;
import dev.sgcommand.registry.ModBlockEntities;
import dev.sgcommand.registry.ModBlocks;
import dev.sgcommand.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * The Stargate controller: the bottom-centre block of the ring. Placing it builds the rest of the
 * ring out of invisible {@link StargateFrameBlock}s; the visible ring is drawn by StargateRenderer.
 */
public class StargateBlock extends BaseEntityBlock {
    public static final MapCodec<StargateBlock> CODEC = simpleCodec(StargateBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public StargateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        for (int[] c : GateShape.RING) {
            if (c[0] == 0 && c[1] == 0) {
                continue;
            }
            BlockPos p = GateShape.cellPos(pos, facing, c[0], c[1]);
            if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced()) {
                if (level.isClientSide && ctx.getPlayer() != null) {
                    ctx.getPlayer().displayClientMessage(Component.translatable("sgcommand.message.no_space"), true);
                }
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide || oldState.is(this)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        BlockState frame = ModBlocks.STARGATE_FRAME.get().defaultBlockState();
        for (int[] c : GateShape.RING) {
            if (c[0] == 0 && c[1] == 0) {
                continue;
            }
            BlockPos p = GateShape.cellPos(pos, facing, c[0], c[1]);
            if (level.getBlockState(p).canBeReplaced()) {
                level.setBlock(p, frame, Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            if (level.getBlockEntity(pos) instanceof StargateBlockEntity gate) {
                if (gate.hasIris()) {
                    Block.popResource(level, pos, new ItemStack(ModItems.IRIS.get()));
                }
                gate.onBroken(serverLevel);
            }
            Direction facing = state.getValue(FACING);
            for (int[] c : GateShape.RING) {
                BlockPos p = GateShape.cellPos(pos, facing, c[0], c[1]);
                if (level.getBlockState(p).is(ModBlocks.STARGATE_FRAME.get())) {
                    level.removeBlock(p, false);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StargateBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.STARGATE.get(), StargateBlockEntity::serverTick);
    }
}
