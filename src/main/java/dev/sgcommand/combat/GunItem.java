package dev.sgcommand.combat;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An Earth firearm. Hitscan, uses ammo items, reloads automatically when empty (or sneak + use to
 * top up). Automatic guns fire while the use button is held.
 */
public class GunItem extends Item {
    public record Stats(float damage, double range, float spread, int ticksPerShot, int magazine, int reloadTicks,
                        boolean automatic, float pitch, Supplier<? extends Item> ammo) {}

    private final Stats stats;

    public GunItem(Properties properties, Stats stats) {
        super(properties.stacksTo(1).component(ModDataComponents.AMMO.get(), 0));
        this.stats = stats;
    }

    public Stats stats() {
        return stats;
    }

    public static int ammo(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.AMMO.get(), 0);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && ammo(stack) < stats.magazine) {
                reload(player, stack);
            }
            return InteractionResultHolder.consume(stack);
        }
        if (stats.automatic) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        if (!level.isClientSide) {
            fire((ServerLevel) level, player, stack);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        int used = getUseDuration(stack, entity) - remaining;
        if (used % stats.ticksPerShot == 0 && !fire((ServerLevel) level, player, stack)) {
            player.stopUsingItem();
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return stats.automatic ? 72000 : 0;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    /** Fires one round. Returns false if the gun couldn't fire (empty, reloading). */
    private boolean fire(ServerLevel level, Player player, ItemStack stack) {
        if (player.getCooldowns().isOnCooldown(this)) {
            return false;
        }
        int ammo = ammo(stack);
        if (ammo <= 0) {
            reload(player, stack);
            return false;
        }
        stack.set(ModDataComponents.AMMO.get(), ammo - 1);
        Vec3 dir = Hitscan.spread(player.getViewVector(1.0f), stats.spread, player.getRandom());
        Hitscan.Shot shot = Hitscan.trace(player, player.getEyePosition(), dir, stats.range);
        if (shot.entity() != null) {
            Hitscan.damage(shot.entity(), ModDamageTypes.source(level, ModDamageTypes.BULLET, player), stats.damage, shot.end());
        }
        Hitscan.tracer(level, shot, ParticleTypes.CRIT, 2.5, ParticleTypes.SMOKE);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS, 1.0f, stats.pitch + player.getRandom().nextFloat() * 0.1f);
        if (!stats.automatic) {
            player.getCooldowns().addCooldown(this, stats.ticksPerShot);
        }
        return true;
    }

    private void reload(Player player, ItemStack stack) {
        int need = stats.magazine - ammo(stack);
        if (need <= 0) {
            return;
        }
        int got = player.getAbilities().instabuild ? need : take(player.getInventory(), stats.ammo.get(), need);
        if (got <= 0) {
            player.displayClientMessage(Component.translatable("sgcommand.gun.no_ammo", stats.ammo.get().getDescription()), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.6f);
            player.getCooldowns().addCooldown(this, 10);
            return;
        }
        stack.set(ModDataComponents.AMMO.get(), ammo(stack) + got);
        player.getCooldowns().addCooldown(this, stats.reloadTicks);
        player.level().playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 1.0f, 1.3f);
    }

    private static int take(Inventory inv, Item item, int max) {
        int got = 0;
        for (int i = 0; i < inv.getContainerSize() && got < max; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int n = Math.min(max - got, s.getCount());
                s.shrink(n);
                got += n;
            }
        }
        return got;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * ammo(stack) / stats.magazine);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(0.13f, 0.8f, 1.0f);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("sgcommand.gun.ammo", ammo(stack), stats.magazine).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("sgcommand.gun.damage", stats.damage).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(stats.automatic ? "sgcommand.gun.hint_auto" : "sgcommand.gun.hint_semi").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }
}
