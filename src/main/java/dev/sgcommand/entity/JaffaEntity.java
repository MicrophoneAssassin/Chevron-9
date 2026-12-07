package dev.sgcommand.entity;

import dev.sgcommand.registry.ModSounds;
import dev.sgcommand.combat.StaffWeaponItem;
import dev.sgcommand.registry.ModItems;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A hostile Jaffa warrior. Fires staff blasts from range and bashes with the staff up close.
 * Wears Jaffa armor; sometimes a serpent guard helmet.
 */
public class JaffaEntity extends Monster implements RangedAttackMob {
    /** Staff blasts from mobs hit a little softer than a player's. */
    private static final float MOB_BLAST_SCALE = 0.45f;
    private static final double MELEE_RANGE = 2.5;

    private final RangedAttackGoal rangedGoal = new RangedAttackGoal(this, 1.0, attackIntervalMin(), attackIntervalMin() + 30, 18.0f);
    private final MeleeAttackGoal meleeGoal = new MeleeAttackGoal(this, 1.15, false);
    /** Which attack goal is installed; null until the first check. */
    @Nullable
    private Boolean meleeMode;

    public JaffaEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /** Fewest ticks between staff blasts. */
    protected int attackIntervalMin() {
        return 45;
    }

    /** Damage of this mob's staff blasts relative to a player's. */
    protected float blastScale() {
        return MOB_BLAST_SCALE;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, JaffaEntity.class, GoauldEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 10 == 0) {
            updateAttackGoal();
        }
    }

    /** Close in and bash when the target is next to us; shoot otherwise. */
    private void updateAttackGoal() {
        LivingEntity target = getTarget();
        boolean close = target != null && distanceToSqr(target) < MELEE_RANGE * MELEE_RANGE;
        if (meleeMode != null && meleeMode == close) {
            return;
        }
        meleeMode = close;
        if (close) {
            goalSelector.removeGoal(rangedGoal);
            goalSelector.addGoal(2, meleeGoal);
        } else {
            goalSelector.removeGoal(meleeGoal);
            goalSelector.addGoal(2, rangedGoal);
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (level() instanceof ServerLevel server) {
            Vec3 aim = target.getEyePosition().subtract(0, 0.4, 0).subtract(getEyePosition());
            float inaccuracy = 20 - server.getDifficulty().getId() * 4;
            aim = aim.normalize().add(getRandom().triangle(0, inaccuracy * 0.01), getRandom().triangle(0, inaccuracy * 0.01),
                    getRandom().triangle(0, inaccuracy * 0.01));
            StaffWeaponItem.blast(server, this, aim, blastScale());
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data) {
        data = super.finalizeSpawn(level, difficulty, reason, data);
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        updateAttackGoal();
        return data;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.STAFF_WEAPON.get()));
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(random.nextFloat() < 0.1f
                ? ModItems.SERPENT_GUARD_HELMET.get() : ModItems.JAFFA_HELMET.get()));
        setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.JAFFA_CHESTPLATE.get()));
        // Helmet and chestplate only: a full set made them take ~20 pistol shots each.
        // Gear rarely drops; the loot table gives naquadah instead.
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.04f);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.JAFFA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return ModSounds.JAFFA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.JAFFA_DEATH.get();
    }
}
