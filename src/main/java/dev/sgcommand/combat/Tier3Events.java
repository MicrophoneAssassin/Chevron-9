package dev.sgcommand.combat;

import dev.sgcommand.entity.GoauldEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The personal shield at work: a held shield turns away bullets, energy blasts and projectiles. */
public final class Tier3Events {
    private Tier3Events() {}

    public static void register(IEventBus bus) {
        bus.addListener(Tier3Events::onIncomingDamage);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        // The Goa'uld boss has his own, leakier shield (see GoauldEntity#hurt).
        if (target instanceof GoauldEntity || !(target.level() instanceof ServerLevel level) || !PersonalShieldItem.blocks(event.getSource())) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = target.getItemInHand(hand);
            if (stack.getItem() instanceof PersonalShieldItem) {
                event.setCanceled(true);
                stack.hurtAndBreak(Math.max(1, (int) Math.ceil(event.getAmount())), target, LivingEntity.getSlotForHand(hand));
                Vec3 c = target.getBoundingBox().getCenter();
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 12, 0.5, 0.8, 0.5, 0.05);
                level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.0f, 1.4f);
                return;
            }
        }
    }
}
