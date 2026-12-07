package dev.sgcommand.event;

import dev.sgcommand.SGCommand;
import dev.sgcommand.SGConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Applies the config's enemy damage multiplier to anything this mod's creatures deal. */
public final class EnemyDamage {
    private EnemyDamage() {}

    public static void register(IEventBus bus) {
        bus.addListener(EnemyDamage::onIncomingDamage);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        double multiplier = SGConfig.ENEMY_DAMAGE_MULTIPLIER.getAsDouble();
        Entity attacker = event.getSource().getEntity();
        if (multiplier == 1.0 || attacker == null || attacker == event.getEntity()) {
            return;
        }
        if (SGCommand.MODID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(attacker.getType()).getNamespace())) {
            event.setAmount((float) (event.getAmount() * multiplier));
        }
    }
}
