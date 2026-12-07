package dev.sgcommand.entity;

import dev.sgcommand.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Apophis's elite guard: tougher than a Jaffa, full armor and the serpent helmet, and fires a
 * little faster and harder. Tier 2 enemy, found on Chulak and guarding the Goa'uld on Netu.
 */
public class SerpentGuardEntity extends JaffaEntity {
    public SerpentGuardEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 36.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected int attackIntervalMin() {
        return 35;
    }

    @Override
    protected float blastScale() {
        return 0.6f;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.STAFF_WEAPON.get()));
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SERPENT_GUARD_HELMET.get()));
        setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.JAFFA_CHESTPLATE.get()));
        setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.JAFFA_LEGGINGS.get()));
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.06f);
        }
    }
}
