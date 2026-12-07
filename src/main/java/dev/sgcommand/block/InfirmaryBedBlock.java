package dev.sgcommand.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** SGC infirmary bed. Right-click to be treated: clears every harmful effect and gives fast regeneration. */
public class InfirmaryBedBlock extends Block {
    public static final MapCodec<InfirmaryBedBlock> CODEC = simpleCodec(InfirmaryBedBlock::new);
    public static final int REGEN_TICKS = 200;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 9, 16);

    public InfirmaryBedBlock(Properties properties) {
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
        treat(player);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.2f);
        player.displayClientMessage(Component.translatable("sgcommand.message.infirmary"), true);
        return InteractionResult.CONSUME;
    }

    /** Removes harmful effects (alien poisons and the like), puts out fire and starts fast regeneration. */
    public static void treat(Player player) {
        List<Holder<MobEffect>> harmful = player.getActiveEffects().stream()
                .map(MobEffectInstance::getEffect)
                .filter(e -> e.value().getCategory() == MobEffectCategory.HARMFUL)
                .toList();
        harmful.forEach(player::removeEffect);
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGEN_TICKS, 2));
    }
}
