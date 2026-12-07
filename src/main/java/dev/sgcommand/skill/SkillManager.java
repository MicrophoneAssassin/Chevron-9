package dev.sgcommand.skill;

import dev.sgcommand.registry.ModSounds;
import dev.sgcommand.SGCommand;
import dev.sgcommand.SGConfig;
import dev.sgcommand.network.SkillsSyncPayload;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-side skill logic: XP gain, level-ups, buying perks, perk attributes and client sync. */
public final class SkillManager {
    private static final ResourceLocation HARDY_ID = SGCommand.id("perk_hardy");
    private static final ResourceLocation IRON_STANCE_ID = SGCommand.id("perk_iron_stance");
    private static final ResourceLocation RELIC_HUNTER_ID = SGCommand.id("perk_relic_hunter");

    private SkillManager() {}

    public static PlayerSkills get(Player player) {
        return player.getData(ModAttachments.SKILLS);
    }

    public static int cap() {
        return SGConfig.SKILL_LEVEL_CAP.getAsInt();
    }

    public static int rank(Player player, Perk perk) {
        return get(player).rank(perk);
    }

    /** Adds XP (after the config multiplier and the Scholar perk), announces level-ups and syncs. */
    public static void addXp(ServerPlayer player, Skill skill, double amount) {
        if (amount <= 0 || player.isSpectator()) {
            return;
        }
        double multiplier = SGConfig.SKILL_XP_MULTIPLIER.getAsDouble()
                * (1.0 + 0.01 * Perk.SCHOLAR.perRank * rank(player, Perk.SCHOLAR));
        PlayerSkills skills = get(player);
        int cap = cap();
        int before = skills.level(skill, cap);
        skills.setXp(skill, skills.xp(skill) + amount * multiplier);
        int after = skills.level(skill, cap);
        if (after > before) {
            announceLevelUp(player, skill, before, after);
        }
        sync(player);
    }

    private static void announceLevelUp(ServerPlayer player, Skill skill, int before, int after) {
        player.sendSystemMessage(Component.translatable("sgcommand.skill.level_up", skill.displayName(), after)
                .withStyle(ChatFormatting.GOLD));
        int newPoints = SkillMath.points(after) - SkillMath.points(before);
        if (newPoints > 0) {
            player.sendSystemMessage(Component.translatable("sgcommand.skill.new_point", newPoints, skill.displayName())
                    .withStyle(ChatFormatting.YELLOW));
        }
        player.level().playSound(null, player.blockPosition(), ModSounds.SKILL_LEVEL_UP.get(), SoundSource.PLAYERS, 0.6f, 1.0f);
        if (after >= 10) {
            ModAdvancements.award(player, "skill_10");
        }
        if (after >= 25) {
            ModAdvancements.award(player, "skill_25");
        }
    }

    /** Buys the next rank of a perk. Returns an error message, or null on success. */
    @Nullable
    public static Component buyPerk(ServerPlayer player, Perk perk) {
        PlayerSkills skills = get(player);
        int rank = skills.rank(perk);
        int cap = cap();
        if (rank >= Perk.MAX_RANK) {
            return Component.translatable("sgcommand.skill.error.max_rank");
        }
        int needed = Perk.levelForRank(rank + 1);
        if (skills.level(perk.skill, cap) < needed) {
            return Component.translatable("sgcommand.skill.error.level", perk.skill.displayName(), needed);
        }
        if (skills.freePoints(perk.skill, cap) <= 0) {
            return Component.translatable("sgcommand.skill.error.points", perk.skill.displayName());
        }
        skills.setRank(perk, rank + 1);
        applyAttributes(player);
        sync(player);
        player.level().playSound(null, player.blockPosition(), ModSounds.SKILL_PERK.get(), SoundSource.PLAYERS, 0.7f, 1.0f);
        ModAdvancements.award(player, "first_perk");
        return null;
    }

    /** Applies the perks that work through attributes. Call after login, respawn and any perk change. */
    public static void applyAttributes(ServerPlayer player) {
        setModifier(player, Attributes.MAX_HEALTH, HARDY_ID, Perk.HARDY.perRank * rank(player, Perk.HARDY));
        setModifier(player, Attributes.KNOCKBACK_RESISTANCE, IRON_STANCE_ID, 0.01 * Perk.IRON_STANCE.perRank * rank(player, Perk.IRON_STANCE));
        setModifier(player, Attributes.LUCK, RELIC_HUNTER_ID, Perk.RELIC_HUNTER.perRank * rank(player, Perk.RELIC_HUNTER));
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void setModifier(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id, double amount) {
        AttributeInstance inst = player.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        if (amount == 0) {
            inst.removeModifier(id);
        } else {
            inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SkillsSyncPayload(get(player), cap()));
    }
}
