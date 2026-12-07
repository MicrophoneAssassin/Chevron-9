package dev.sgcommand.combat;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Goa'uld personal shield. Held in either hand, it stops bullets, staff blasts, zat fire, arrows
 * and other projectiles completely; each blocked hit wears it down. Melee goes straight through,
 * as in the show. Tier 3. The blocking itself happens in {@link Tier3Events}.
 */
public class PersonalShieldItem extends Item {
    public PersonalShieldItem(Properties properties) {
        super(properties.durability(400));
    }

    /** True for damage the shield stops: hitscan weapons and projectiles. */
    public static boolean blocks(DamageSource source) {
        return source.is(ModDamageTypes.RANGED) || source.is(DamageTypeTags.IS_PROJECTILE);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(dev.sgcommand.registry.ModItems.NAQUADAH_INGOT.get());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("sgcommand.item.personal_shield.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
