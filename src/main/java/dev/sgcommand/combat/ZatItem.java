package dev.sgcommand.combat;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Zat'nik'tel: the first hit stuns, a second hit while stunned kills. */
public class ZatItem extends Item {
    public static final int MAX_CHARGE = 12;
    public static final double RANGE = 30.0;
    public static final int COOLDOWN = 12;
    public static final int STUN_TICKS = 100;

    public ZatItem(Properties properties) {
        super(properties.stacksTo(1).component(ModDataComponents.CHARGE.get(), MAX_CHARGE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && EnergyWeapons.canFire(player)) {
            if (!player.getAbilities().instabuild && !EnergyWeapons.use(stack)) {
                level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.2f);
            } else {
                fire((ServerLevel) level, player);
            }
            player.getCooldowns().addCooldown(this, COOLDOWN);
        }
        return InteractionResultHolder.consume(stack);
    }

    private static void fire(ServerLevel level, Player player) {
        Hitscan.Shot shot = Hitscan.trace(player, player.getEyePosition(), player.getViewVector(1.0f), RANGE);
        if (shot.entity() instanceof LivingEntity target) {
            var source = ModDamageTypes.source(level, ModDamageTypes.ZAT, player);
            if (target.hasEffect(ModEffects.ZAT_STUN)) {
                // Second shot: lethal.
                Hitscan.damage(target, source, Math.max(40.0f, target.getMaxHealth()), shot.end());
            } else {
                Hitscan.damage(target, source, 1.0f, shot.end());
                target.addEffect(new MobEffectInstance(ModEffects.ZAT_STUN, STUN_TICKS, 0), player);
            }
        }
        Hitscan.tracer(level, shot, ParticleTypes.ELECTRIC_SPARK, 0.5, ParticleTypes.ELECTRIC_SPARK);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 1.8f);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide) {
            EnergyWeapons.recharge(stack, entity, MAX_CHARGE);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return EnergyWeapons.barWidth(stack, MAX_CHARGE);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x66CCFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(EnergyWeapons.chargeLine(stack, MAX_CHARGE));
        tooltip.add(Component.translatable("sgcommand.weapon.zat_hint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(EnergyWeapons.requirementLine(null));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }
}
