package dev.sgcommand.skill;

import dev.sgcommand.combat.Hitscan;
import dev.sgcommand.combat.ModDamageTypes;
import dev.sgcommand.gate.Planet;
import dev.sgcommand.registry.ModBlocks;
import dev.sgcommand.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Where skills come from and what perks do. XP amounts (before the config multiplier):
 * <ul>
 *   <li>Marksmanship: 2 per point of ranged damage dealt, +5 per ranged kill</li>
 *   <li>Close Combat: 1.5 per point of melee damage dealt, +5 per melee kill, +3 per shield block</li>
 *   <li>Survival: 2 per point of environmental damage taken, 0.5 per point healed, the food value of what you eat</li>
 *   <li>Engineering: 10 per dial, 1 per crafted item (8 for this mod's items), 1 per smelted item</li>
 *   <li>Xenoarchaeology: 15 per naquadah ore, 20 per loot chest opened, 100 for a first visit to a planet, 5 per gate trip</li>
 * </ul>
 */
public final class SkillEvents {
    /** Damage beyond this per hit gives no extra XP (stops one-shots of big mobs from skipping levels). */
    private static final float MAX_XP_DAMAGE = 20.0f;

    private SkillEvents() {}

    public static void register(IEventBus bus) {
        bus.addListener(SkillEvents::onLogin);
        bus.addListener(SkillEvents::onRespawn);
        bus.addListener(SkillEvents::onChangedDimension);
        bus.addListener(SkillEvents::onIncomingDamage);
        bus.addListener(SkillEvents::onDamageDealt);
        bus.addListener(SkillEvents::onDeath);
        bus.addListener(SkillEvents::onShieldBlock);
        bus.addListener(SkillEvents::onHeal);
        bus.addListener(SkillEvents::onFinishUsing);
        bus.addListener(SkillEvents::onCrafted);
        bus.addListener(SkillEvents::onSmelted);
        bus.addListener(SkillEvents::onBreak);
        bus.addListener(SkillEvents::onDrops);
        bus.addListener(SkillEvents::onRightClickBlock);
        bus.addListener(SkillEvents::onPlayerTick);
    }

    // ---------------------------------------------------------------- sync

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillManager.applyAttributes(player);
            SkillManager.sync(player);
        }
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillManager.applyAttributes(player);
            SkillManager.sync(player);
        }
    }

    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillManager.sync(player);
        }
    }

    // ---------------------------------------------------------------- combat

    private static boolean isRanged(DamageSource source) {
        return source.is(ModDamageTypes.RANGED)
                || (source.getDirectEntity() instanceof Projectile && source.getDirectEntity() != source.getEntity());
    }

    private static boolean isMelee(DamageSource source, Entity attacker) {
        return source.getDirectEntity() == attacker && !source.is(ModDamageTypes.RANGED);
    }

    /** Damage with no attacker behind it: falling, fire, lava, drowning, freezing, cactus, starving and so on. */
    private static boolean isEnvironmental(DamageSource source) {
        return source.getEntity() == null && source.getDirectEntity() == null
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** A projectile that hits in the top part of the target counts as a head hit. */
    private static boolean isHeadHit(Entity projectile, LivingEntity target) {
        return projectile != null && projectile.getY() >= target.getEyeY() - 0.35;
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        float multiplier = 1.0f;
        if (source.getEntity() instanceof ServerPlayer attacker && attacker != target) {
            if (isRanged(source)) {
                multiplier += 0.01f * Perk.STEADY_AIM.perRank * SkillManager.rank(attacker, Perk.STEADY_AIM);
                boolean head = Hitscan.currentHit != null
                        ? Hitscan.currentHit.y >= target.getEyeY() - 0.35
                        : isHeadHit(source.getDirectEntity(), target);
                if (head) {
                    multiplier += 0.01f * Perk.HEADHUNTER.perRank * SkillManager.rank(attacker, Perk.HEADHUNTER);
                }
            } else if (isMelee(source, attacker)) {
                multiplier += 0.01f * Perk.BRAWLER.perRank * SkillManager.rank(attacker, Perk.BRAWLER);
            }
        }
        if (target instanceof ServerPlayer victim && isEnvironmental(source)) {
            multiplier *= Math.max(0.0f, 1.0f - 0.01f * Perk.THICK_SKIN.perRank * SkillManager.rank(victim, Perk.THICK_SKIN));
        }
        if (multiplier != 1.0f) {
            event.setAmount(event.getAmount() * multiplier);
        }
    }

    private static void onDamageDealt(LivingDamageEvent.Post event) {
        float amount = Math.min(MAX_XP_DAMAGE, event.getNewDamage());
        if (amount <= 0) {
            return;
        }
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        if (source.getEntity() instanceof ServerPlayer attacker && attacker != target) {
            if (isRanged(source)) {
                SkillManager.addXp(attacker, Skill.MARKSMANSHIP, 2.0 * amount);
                int recovery = SkillManager.rank(attacker, Perk.RECOVERY);
                if (recovery > 0 && source.getDirectEntity() instanceof AbstractArrow arrow
                        && arrow.pickup == AbstractArrow.Pickup.ALLOWED
                        && attacker.getRandom().nextFloat() < 0.01f * Perk.RECOVERY.perRank * recovery) {
                    ItemStack back = new ItemStack(Items.ARROW);
                    if (!attacker.getInventory().add(back)) {
                        attacker.drop(back, false);
                    }
                }
            } else if (isMelee(source, attacker)) {
                SkillManager.addXp(attacker, Skill.CLOSE_COMBAT, 1.5 * amount);
            }
        }
        if (target instanceof ServerPlayer victim && isEnvironmental(source)) {
            SkillManager.addXp(victim, Skill.SURVIVAL, 2.0 * amount);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer killer) || killer == event.getEntity()) {
            return;
        }
        if (isRanged(source)) {
            SkillManager.addXp(killer, Skill.MARKSMANSHIP, 5);
        } else if (isMelee(source, killer)) {
            SkillManager.addXp(killer, Skill.CLOSE_COMBAT, 5);
            int secondWind = SkillManager.rank(killer, Perk.SECOND_WIND);
            if (secondWind > 0) {
                killer.heal(Perk.SECOND_WIND.perRank * secondWind);
            }
        }
    }

    private static void onShieldBlock(LivingShieldBlockEvent event) {
        if (event.getBlocked() && event.getEntity() instanceof ServerPlayer player) {
            SkillManager.addXp(player, Skill.CLOSE_COMBAT, 3);
        }
    }

    // ---------------------------------------------------------------- survival

    private static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0
                && player.getHealth() < player.getMaxHealth()) {
            SkillManager.addXp(player, Skill.SURVIVAL, 0.5 * Math.min(event.getAmount(), player.getMaxHealth() - player.getHealth()));
        }
    }

    private static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        FoodProperties food = event.getItem().get(DataComponents.FOOD);
        if (food == null) {
            return;
        }
        SkillManager.addXp(player, Skill.SURVIVAL, food.nutrition());
        int forager = SkillManager.rank(player, Perk.FORAGER);
        if (forager > 0) {
            player.getFoodData().eat(Perk.FORAGER.perRank * forager, 0.0f);
        }
    }

    // ---------------------------------------------------------------- engineering

    /** Called by the DHD network handler when a player successfully starts dialing. */
    public static void onDial(ServerPlayer player) {
        SkillManager.addXp(player, Skill.ENGINEERING, 10);
    }

    /** Ticks per chevron for a gate this player dials (Quick Dial makes it shorter). */
    public static int chevronTicksFor(ServerPlayer player, int base) {
        int rank = SkillManager.rank(player, Perk.QUICK_DIAL);
        return Math.max(4, Math.round(base * (1.0f - 0.01f * Perk.QUICK_DIAL.perRank * rank)));
    }

    private static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        ItemStack crafted = event.getCrafting();
        if (crafted.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean ours = BuiltInRegistries.ITEM.getKey(crafted.getItem()).getNamespace().equals(dev.sgcommand.SGCommand.MODID);
        SkillManager.addXp(player, Skill.ENGINEERING, Math.min(64, crafted.getCount()) * (ours ? 8 : 1));
    }

    private static void onSmelted(PlayerEvent.ItemSmeltedEvent event) {
        ItemStack smelted = event.getSmelting();
        if (smelted.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        SkillManager.addXp(player, Skill.ENGINEERING, smelted.getCount());
        int rank = SkillManager.rank(player, Perk.EFFICIENT_SMELTING);
        if (rank > 0) {
            int bonus = 0;
            for (int i = 0; i < smelted.getCount(); i++) {
                if (player.getRandom().nextFloat() < 0.01f * Perk.EFFICIENT_SMELTING.perRank * rank) {
                    bonus++;
                }
            }
            if (bonus > 0) {
                ItemStack extra = smelted.copyWithCount(bonus);
                if (!player.getInventory().add(extra)) {
                    player.drop(extra, false);
                }
            }
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0) {
            return;
        }
        int rank = SkillManager.rank(player, Perk.FIELD_REPAIR);
        ItemStack held = player.getMainHandItem();
        if (rank > 0 && held.isDamaged()) {
            held.setDamageValue(Math.max(0, held.getDamageValue() - Perk.FIELD_REPAIR.perRank * rank));
        }
    }

    // ---------------------------------------------------------------- xenoarchaeology

    private static boolean isNaquadahOre(BlockState state) {
        return state.is(ModBlocks.NAQUADAH_ORE.get()) || state.is(ModBlocks.SANDSTONE_NAQUADAH_ORE.get());
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !player.isCreative() && isNaquadahOre(event.getState())) {
            SkillManager.addXp(player, Skill.XENOARCHAEOLOGY, 15);
        }
    }

    private static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player) || !isNaquadahOre(event.getState())) {
            return;
        }
        int rank = SkillManager.rank(player, Perk.PROSPECTOR);
        boolean dropsRaw = event.getDrops().stream().anyMatch(e -> e.getItem().is(ModItems.RAW_NAQUADAH.get()));
        if (rank > 0 && dropsRaw && player.getRandom().nextFloat() < 0.01f * Perk.PROSPECTOR.perRank * rank) {
            ServerLevel level = event.getLevel();
            BlockPos pos = event.getPos();
            event.getDrops().add(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(ModItems.RAW_NAQUADAH.get())));
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getLevel().getBlockEntity(event.getPos()) instanceof RandomizableContainerBlockEntity chest
                && chest.getLootTable() != null) {
            SkillManager.addXp(player, Skill.XENOARCHAEOLOGY, 20);
        }
    }

    /** Called by the Stargate after it sends a player through. */
    public static void onGateTravel(ServerPlayer player, ResourceKey<Level> destination) {
        Planet planet = Planet.byDimension(destination);
        String placeId = planet != null ? planet.id() : destination.location().toString();
        boolean first = SkillManager.get(player).visit(placeId);
        if (first && planet != null && planet != Planet.SGC) {
            player.sendSystemMessage(Component.translatable("sgcommand.skill.first_visit", planet.displayName())
                    .withStyle(ChatFormatting.AQUA));
            SkillManager.addXp(player, Skill.XENOARCHAEOLOGY, 100);
        } else {
            SkillManager.addXp(player, Skill.XENOARCHAEOLOGY, 5);
        }
    }
}
