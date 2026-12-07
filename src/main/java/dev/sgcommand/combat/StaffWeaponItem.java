package dev.sgcommand.combat;

import dev.sgcommand.registry.ModSounds;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Jaffa staff weapon: a heavy melee weapon that also fires burning energy blasts. */
public class StaffWeaponItem extends SwordItem {
    public static final int MAX_CHARGE = 20;
    public static final float BLAST_DAMAGE = 9.0f;
    public static final double RANGE = 40.0;
    public static final int COOLDOWN = 20;

    public StaffWeaponItem(Properties properties) {
        super(Tiers.IRON, properties.attributes(SwordItem.createAttributes(Tiers.IRON, 5, -3.0f))
                .component(ModDataComponents.CHARGE.get(), MAX_CHARGE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && EnergyWeapons.canFire(player)) {
            if (!player.getAbilities().instabuild && !EnergyWeapons.use(stack)) {
                level.playSound(null, player.blockPosition(), ModSounds.WEAPON_EMPTY.get(), SoundSource.PLAYERS, 0.6f, 0.8f);
            } else {
                blast((ServerLevel) level, player, player.getViewVector(1.0f), 1.0f);
            }
            player.getCooldowns().addCooldown(this, COOLDOWN);
        }
        return InteractionResultHolder.consume(stack);
    }

    /**
     * Fires one staff blast from the shooter's eyes. Used by players and Jaffa mobs.
     * A full set of Jaffa armor adds 20% damage.
     */
    public static void blast(ServerLevel level, LivingEntity shooter, Vec3 direction, float damageScale) {
        float damage = BLAST_DAMAGE * damageScale * (EnergyWeapons.fullJaffaSet(shooter) ? 1.2f : 1.0f);
        Hitscan.Shot shot = Hitscan.trace(shooter, shooter.getEyePosition(), direction, RANGE);
        if (shot.entity() != null) {
            if (Hitscan.damage(shot.entity(), ModDamageTypes.source(level, ModDamageTypes.STAFF_BLAST, shooter), damage, shot.end())) {
                if (shooter instanceof Player) {
                    // Only player-fired blasts set things alight; Jaffa mobs would make fights unfair.
                    shot.entity().igniteForSeconds(3);
                }
            }
        }
        Hitscan.tracer(level, shot, ParticleTypes.FLAME, 0.7, ParticleTypes.LAVA);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), ModSounds.STAFF_FIRE.get(), SoundSource.HOSTILE, 1.0f, 1.0f);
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
        return EnergyWeapons.barColor();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(EnergyWeapons.chargeLine(stack, MAX_CHARGE));
        tooltip.add(Component.translatable("sgcommand.weapon.staff_hint").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        tooltip.add(EnergyWeapons.requirementLine(null));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }
}
