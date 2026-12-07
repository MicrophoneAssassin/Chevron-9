package dev.sgcommand.combat;

import dev.sgcommand.skill.Skill;
import dev.sgcommand.skill.SkillManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** Shared rules for Goa'uld energy weapons: a charge that refills on its own, and a skill requirement. */
public final class EnergyWeapons {
    /** Marksmanship level a player needs to fire Jaffa weapons. */
    public static final int REQUIRED_MARKSMANSHIP = 5;
    /** Ticks per point of charge regained while the weapon is in an inventory. */
    public static final int RECHARGE_TICKS = 40;

    private EnergyWeapons() {}

    public static int charge(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CHARGE.get(), 0);
    }

    public static void recharge(ItemStack stack, Entity holder, int max) {
        if (holder.tickCount % RECHARGE_TICKS == 0 && charge(stack) < max) {
            stack.set(ModDataComponents.CHARGE.get(), charge(stack) + 1);
        }
    }

    public static boolean use(ItemStack stack) {
        int c = charge(stack);
        if (c <= 0) {
            return false;
        }
        stack.set(ModDataComponents.CHARGE.get(), c - 1);
        return true;
    }

    public static int barWidth(ItemStack stack, int max) {
        return Math.round(13.0f * charge(stack) / max);
    }

    public static int barColor() {
        return Mth.hsvToRgb(0.08f, 0.9f, 1.0f);
    }

    /** True if the player may fire. Tells them why not otherwise. Mobs can always fire. */
    public static boolean canFire(LivingEntity shooter) {
        if (!(shooter instanceof ServerPlayer player) || player.getAbilities().instabuild) {
            return true;
        }
        int level = SkillManager.get(player).level(Skill.MARKSMANSHIP, SkillManager.cap());
        if (level < REQUIRED_MARKSMANSHIP) {
            player.displayClientMessage(Component.translatable("sgcommand.weapon.needs_skill",
                    Skill.MARKSMANSHIP.displayName(), REQUIRED_MARKSMANSHIP).withStyle(ChatFormatting.RED), true);
            return false;
        }
        return true;
    }

    /** True if the entity wears a full set of Jaffa armor (helmet included). */
    public static boolean fullJaffaSet(LivingEntity entity) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(entity.getItemBySlot(slot).getItem() instanceof ArmorItem armor)
                    || !armor.getMaterial().is(ModArmorMaterials.JAFFA.getId())) {
                return false;
            }
        }
        return true;
    }

    public static Component chargeLine(ItemStack stack, int max) {
        return Component.translatable("sgcommand.weapon.charge", charge(stack), max).withStyle(ChatFormatting.GRAY);
    }

    public static Component requirementLine(Player viewer) {
        return Component.translatable("sgcommand.weapon.requires", Skill.MARKSMANSHIP.displayName(), REQUIRED_MARKSMANSHIP)
                .withStyle(ChatFormatting.DARK_GRAY);
    }
}
