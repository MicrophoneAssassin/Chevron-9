package dev.sgcommand.entity;

import dev.sgcommand.registry.ModSounds;
import dev.sgcommand.combat.HandDeviceItem;
import dev.sgcommand.combat.PersonalShieldItem;
import dev.sgcommand.registry.ModEntities;
import dev.sgcommand.registry.ModItems;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A Goa'uld System Lord, the boss of Netu. Wears a personal shield that soaks up most bullet and
 * energy-weapon damage, so close in (melee or the hand device). Throws attackers back with his own
 * hand device, and calls two Serpent Guards when badly hurt.
 */
public class GoauldEntity extends Monster {
    /** Share of ranged damage that gets through his personal shield. */
    public static final float SHIELD_LEAK = 0.35f;
    private static final int WAVE_COOLDOWN = 50;
    private static final double WAVE_RANGE = 5.5;

    private final ServerBossEvent bossBar = (ServerBossEvent) new ServerBossEvent(Component.translatable("entity.sgcommand.goauld"),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10).setDarkenScreen(true);
    private int waveCooldown = 40;
    private boolean calledGuards;

    public GoauldEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 120;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ARMOR_TOUGHNESS, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, JaffaEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (waveCooldown > 0) {
            waveCooldown--;
        }
        LivingEntity target = getTarget();
        if (target != null && waveCooldown == 0 && distanceTo(target) < WAVE_RANGE && hasLineOfSight(target)) {
            getLookControl().setLookAt(target, 60.0f, 60.0f);
            lookAt(target, 360.0f, 360.0f);
            HandDeviceItem.wave(server, this, 6.0f, 1.8);
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            waveCooldown = WAVE_COOLDOWN;
        }
        if (!calledGuards && getHealth() < getMaxHealth() * 0.5f) {
            calledGuards = true;
            callGuards(server);
        }
    }

    private void callGuards(ServerLevel level) {
        for (int i = 0; i < 2; i++) {
            SerpentGuardEntity guard = ModEntities.SERPENT_GUARD.get().create(level);
            if (guard == null) {
                continue;
            }
            double angle = getYRot() * Math.PI / 180.0 + (i == 0 ? 1.6 : -1.6);
            guard.moveTo(getX() + Math.cos(angle) * 2.5, getY(), getZ() + Math.sin(angle) * 2.5, getYRot(), 0.0f);
            guard.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.REINFORCEMENT, null);
            guard.setTarget(getTarget());
            level.addFreshEntity(guard);
            level.sendParticles(ParticleTypes.FLASH, guard.getX(), guard.getY() + 1, guard.getZ(), 1, 0, 0, 0, 0);
        }
        level.playSound(null, blockPosition(), ModSounds.GOAULD_SUMMON.get(), SoundSource.HOSTILE, 1.5f, 1.0f);
        Component msg = Component.translatable("sgcommand.message.goauld_guards");
        for (ServerPlayer p : bossBar.getPlayers()) {
            p.displayClientMessage(msg, true);
        }
    }

    /** The personal shield: most bullet and energy-weapon damage is turned away. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (PersonalShieldItem.blocks(source) && level() instanceof ServerLevel server) {
            amount *= SHIELD_LEAK;
            Vec3 c = getBoundingBox().getCenter();
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 10, 0.5, 0.8, 0.5, 0.05);
            server.playSound(null, blockPosition(), ModSounds.SHIELD_BLOCK.get(), SoundSource.HOSTILE, 1.0f, 1.0f);
        }
        return super.hurt(source, amount);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data) {
        data = super.finalizeSpawn(level, difficulty, reason, data);
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return data;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.HAND_DEVICE.get()));
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.PERSONAL_SHIELD.get()));
        // Drops come from the loot table instead.
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0f);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("CalledGuards", calledGuards);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        calledGuards = tag.getBoolean("CalledGuards");
        if (hasCustomName()) {
            bossBar.setName(getDisplayName());
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.GOAULD_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.GOAULD_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GOAULD_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        // The Goa'uld's echoing voice.
        return 0.6f;
    }
}
