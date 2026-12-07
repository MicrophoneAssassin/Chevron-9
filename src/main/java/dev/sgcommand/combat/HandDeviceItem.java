package dev.sgcommand.combat;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Goa'uld hand device (kara kesh), the ribbon device: a short-range wave of force that hurts and
 * throws back everything in a cone in front of the wearer. Tier 3. Used by the Goa'uld boss too.
 */
public class HandDeviceItem extends Item {
    public static final float DAMAGE = 7.0f;
    public static final double RANGE = 7.0;
    /** Cosine of the cone's half-angle (about 40 degrees). */
    private static final double CONE = 0.76;
    public static final int COOLDOWN = 30;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0f, 0.78f, 0.25f), 1.4f);

    public HandDeviceItem(Properties properties) {
        super(properties.durability(300));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            int hits = wave((ServerLevel) level, player, DAMAGE, 1.6);
            stack.hurtAndBreak(1 + hits / 2, player, LivingEntity.getSlotForHand(hand));
            player.getCooldowns().addCooldown(this, COOLDOWN);
        }
        player.swing(hand);
        return InteractionResultHolder.consume(stack);
    }

    /** Fires the wave from {@code user}. Returns how many entities it hit. */
    public static int wave(ServerLevel level, LivingEntity user, float damage, double push) {
        Vec3 eye = user.getEyePosition();
        Vec3 look = user.getViewVector(1.0f);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(RANGE),
                // A Goa'uld's wave spares his own Jaffa.
                e -> e != user && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(user)
                        && !(user instanceof Enemy && e instanceof Enemy));
        int hits = 0;
        for (LivingEntity e : targets) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > RANGE || dist < 1.0e-3 || to.normalize().dot(look) < CONE || !user.hasLineOfSight(e)) {
                continue;
            }
            float falloff = (float) (1.0 - 0.5 * dist / RANGE);
            if (e.hurt(ModDamageTypes.source(level, ModDamageTypes.HAND_DEVICE, user), damage * falloff)) {
                Vec3 dir = to.normalize();
                e.push(dir.x * push * falloff, 0.35 + 0.2 * push * falloff, dir.z * push * falloff);
                e.hurtMarked = true;
                hits++;
            }
        }
        for (int i = 1; i <= 7; i++) {
            Vec3 c = eye.add(look.scale(i));
            double spread = i * 0.25;
            level.sendParticles(GOLD, c.x, c.y, c.z, 4 + i, spread, spread, spread, 0.0);
        }
        level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.0f, 0.7f);
        return hits;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(dev.sgcommand.registry.ModItems.NAQUADAH_INGOT.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("sgcommand.weapon.hand_device_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
