package dev.sgcommand.block;

import com.mojang.serialization.MapCodec;
import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.menu.DhdMenu;
import dev.sgcommand.registry.ModBlocks;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Dial Home Device. Right-click to open the dialing screen for the nearest Stargate. */
public class DhdBlock extends Block {
    public static final MapCodec<DhdBlock> CODEC = simpleCodec(DhdBlock::new);
    public static final int RANGE_H = 16;
    public static final int RANGE_V = 8;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 0, 3, 13, 10, 13), Block.box(0, 10, 0, 16, 14, 16));

    public DhdBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        StargateBlockEntity gate = findGate(level, pos);
        if (gate == null) {
            player.displayClientMessage(Component.translatable("sgcommand.message.no_gate"), true);
            return InteractionResult.CONSUME;
        }
        gate.ensureRegistered(serverLevel);
        List<DhdMenu.BookEntry> book = DhdMenu.buildAddressBook(serverLevel, gate);
        List<Integer> localAddress = gate.getAddress();
        serverPlayer.openMenu(
                new SimpleMenuProvider((id, inv, p) -> new DhdMenu(id, inv, pos, gate), Component.translatable("sgcommand.dhd.title")),
                buf -> DhdMenu.writeOpenData(buf, pos, localAddress, book));
        return InteractionResult.CONSUME;
    }

    /** Nearest Stargate controller within range of a DHD, or null. */
    @Nullable
    public static StargateBlockEntity findGate(Level level, BlockPos dhdPos) {
        StargateBlockEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(dhdPos.offset(-RANGE_H, -RANGE_V, -RANGE_H), dhdPos.offset(RANGE_H, RANGE_V, RANGE_H))) {
            if (level.getBlockState(p).is(ModBlocks.STARGATE.get()) && level.getBlockEntity(p) instanceof StargateBlockEntity gate) {
                double d = p.distSqr(dhdPos);
                if (d < bestDist) {
                    bestDist = d;
                    best = gate;
                }
            }
        }
        return best;
    }
}
