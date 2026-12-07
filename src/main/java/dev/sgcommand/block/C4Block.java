package dev.sgcommand.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.item.context.BlockPlaceContext;
import javax.annotation.Nullable;

/** A brick of C4 stuck to a surface. Set off with a Detonator, or by another explosion. */
public class C4Block extends DirectionalBlock {
    public static final MapCodec<C4Block> CODEC = simpleCodec(C4Block::new);
    public static final float POWER = 4.0f;
    private static final VoxelShape[] SHAPES = {
            Block.box(4, 12, 3, 12, 16, 13), // down (stuck to ceiling)
            Block.box(4, 0, 3, 12, 4, 13),   // up (on the floor)
            Block.box(4, 3, 12, 12, 13, 16), // north
            Block.box(4, 3, 0, 12, 13, 4),   // south
            Block.box(12, 3, 4, 16, 13, 12), // west
            Block.box(0, 3, 4, 4, 13, 12)    // east
    };

    public C4Block(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    /** Removes the charge and explodes it. */
    public static void detonate(ServerLevel level, BlockPos pos, @Nullable Entity source) {
        level.removeBlock(pos, false);
        level.explode(source, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, POWER, Level.ExplosionInteraction.TNT);
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (level instanceof ServerLevel server) {
            // Chain reaction, on the next tick so explosions don't recurse.
            server.getServer().execute(() -> server.explode(explosion.getIndirectSourceEntity(),
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, POWER, Level.ExplosionInteraction.TNT));
        }
    }

    @Override
    public boolean dropFromExplosion(Explosion explosion) {
        return false;
    }
}
