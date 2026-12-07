package dev.sgcommand.combat;

import dev.sgcommand.SGCommand;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, SGCommand.MODID);

    /** Zat stun: can barely move or jump. A second zat hit while stunned is lethal. */
    public static final DeferredHolder<MobEffect, MobEffect> ZAT_STUN = EFFECTS.register("zat_stun", () -> new StunEffect()
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, SGCommand.id("zat_stun_speed"), -0.9, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, SGCommand.id("zat_stun_jump"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, SGCommand.id("zat_stun_attack"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    private static final class StunEffect extends MobEffect {
        StunEffect() {
            super(MobEffectCategory.HARMFUL, 0x66CCFF);
        }
    }

    private ModEffects() {}
}
