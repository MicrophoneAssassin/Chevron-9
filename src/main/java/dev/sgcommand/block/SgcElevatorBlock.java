package dev.sgcommand.block;

import com.mojang.serialization.MapCodec;
import dev.sgcommand.gate.Planet;
import dev.sgcommand.gate.SgcBase;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Cheyenne Mountain elevator. In the SGC it takes you up to Earth's surface (back to where you came
 * down, or the world spawn); on Earth it takes you down into the SGC.
 */
public class SgcElevatorBlock extends Block {
    public static final MapCodec<SgcElevatorBlock> CODEC = simpleCodec(SgcElevatorBlock::new);
    private static final String RETURN_POS = "sgcommand_elevator_return";

    public SgcElevatorBlock(Properties properties) {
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
        if (!(player instanceof ServerPlayer sp) || player.isPassenger() || player.isVehicle()) {
            return InteractionResult.PASS;
        }
        CompoundTag data = persisted(sp);
        if (level.dimension().equals(Planet.SGC.dimension())) {
            ServerLevel earth = sp.server.overworld();
            BlockPos target;
            if (data.contains(RETURN_POS)) {
                target = BlockPos.of(data.getLong(RETURN_POS));
            } else {
                target = earth.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, earth.getSharedSpawnPos());
            }
            earth.getChunkAt(target);
            sp.teleportTo(earth, target.getX() + 0.5, target.getY(), target.getZ() + 0.5, Set.of(), sp.getYRot(), sp.getXRot());
            earth.playSound(null, target, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.0f, 0.5f);
        } else if (level.dimension().equals(Level.OVERWORLD)) {
            ServerLevel sgc = SgcBase.ensure(sp.server);
            if (sgc == null) {
                player.displayClientMessage(Component.translatable("sgcommand.message.no_sgc"), true);
                return InteractionResult.CONSUME;
            }
            data.putLong(RETURN_POS, sp.blockPosition().asLong());
            sp.teleportTo(sgc, SgcBase.ELEVATOR_ARRIVAL.x, SgcBase.ELEVATOR_ARRIVAL.y, SgcBase.ELEVATOR_ARRIVAL.z,
                    Set.of(), SgcBase.SPAWN_YAW, 0.0f);
            sgc.playSound(null, BlockPos.containing(SgcBase.ELEVATOR_ARRIVAL), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.0f, 0.5f);
        } else {
            player.displayClientMessage(Component.translatable("sgcommand.message.elevator_wrong_world"), true);
        }
        return InteractionResult.CONSUME;
    }

    /** Per-player data that survives death. */
    private static CompoundTag persisted(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) {
            root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }
}
