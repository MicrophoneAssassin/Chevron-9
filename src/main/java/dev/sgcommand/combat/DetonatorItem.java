package dev.sgcommand.combat;

import dev.sgcommand.block.C4Block;
import dev.sgcommand.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Remote detonator. Use on a C4 charge to link it (up to 8); use in the air to set off every
 * linked charge within range; sneak + use in the air to clear the links.
 */
public class DetonatorItem extends Item {
    public static final int MAX_LINKS = 8;
    public static final double RANGE = 128.0;

    public DetonatorItem(Properties properties) {
        super(properties.stacksTo(1).component(ModDataComponents.LINKED_CHARGES.get(), List.of()));
    }

    private static List<Long> links(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.LINKED_CHARGES.get(), List.of());
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (!level.getBlockState(pos).is(ModBlocks.C4.get())) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = ctx.getItemInHand();
        List<Long> links = new ArrayList<>(links(stack));
        Player player = ctx.getPlayer();
        if (links.contains(pos.asLong())) {
            message(player, Component.translatable("sgcommand.detonator.already", links.size(), MAX_LINKS));
        } else if (links.size() >= MAX_LINKS) {
            message(player, Component.translatable("sgcommand.detonator.full", MAX_LINKS));
        } else {
            links.add(pos.asLong());
            stack.set(ModDataComponents.LINKED_CHARGES.get(), List.copyOf(links));
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1.0f, 1.8f);
            message(player, Component.translatable("sgcommand.detonator.linked", links.size(), MAX_LINKS));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (player.isShiftKeyDown()) {
            stack.set(ModDataComponents.LINKED_CHARGES.get(), List.of());
            message(player, Component.translatable("sgcommand.detonator.cleared"));
            return InteractionResultHolder.consume(stack);
        }
        List<Long> links = links(stack);
        if (links.isEmpty()) {
            message(player, Component.translatable("sgcommand.detonator.none"));
            return InteractionResultHolder.consume(stack);
        }
        int fired = 0;
        List<Long> kept = new ArrayList<>();
        for (long packed : links) {
            BlockPos pos = BlockPos.of(packed);
            boolean inRange = pos.getCenter().distanceTo(player.position()) <= RANGE;
            if (inRange && level.isLoaded(pos) && level.getBlockState(pos).is(ModBlocks.C4.get())) {
                C4Block.detonate((ServerLevel) level, pos, player);
                fired++;
            } else if (!inRange) {
                kept.add(packed);
            }
        }
        stack.set(ModDataComponents.LINKED_CHARGES.get(), List.copyOf(kept));
        level.playSound(null, player.blockPosition(), SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, 1.0f, 1.4f);
        message(player, Component.translatable("sgcommand.detonator.fired", fired));
        return InteractionResultHolder.consume(stack);
    }

    private static void message(Player player, Component text) {
        if (player != null) {
            player.displayClientMessage(text, true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("sgcommand.detonator.count", links(stack).size(), MAX_LINKS).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("sgcommand.detonator.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
