package dev.sgcommand.item;

import dev.sgcommand.skill.PlayerSkills;
import dev.sgcommand.skill.Skill;
import dev.sgcommand.skill.SkillManager;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Ancient knowledge, decoded in the research lab. Reading it gives XP in your weakest skill. */
public class AncientTomeItem extends Item {
    public static final int XP = 250;

    public AncientTomeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            PlayerSkills skills = SkillManager.get(sp);
            Skill weakest = Skill.values()[0];
            for (Skill s : Skill.values()) {
                if (skills.xp(s) < skills.xp(weakest)) {
                    weakest = s;
                }
            }
            SkillManager.addXp(sp, weakest, XP);
            sp.displayClientMessage(Component.translatable("sgcommand.message.tome_read", weakest.displayName())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
            stack.consume(1, player);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("sgcommand.item.ancient_tome.hint", XP).withStyle(ChatFormatting.GRAY));
    }
}
