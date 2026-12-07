package dev.sgcommand.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** An alien artifact with no use of its own: take it to a research lab. */
public class ArtifactItem extends Item {
    public ArtifactItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("sgcommand.item.artifact.hint").withStyle(ChatFormatting.GRAY));
    }
}
