package dev.sgcommand.skill;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;

/**
 * Perks, three per skill, three ranks each. Each rank costs one of that skill's perk points and
 * needs a minimum skill level. Effects live in {@link SkillEvents}; the per-rank numbers are here.
 */
public enum Perk {
    STEADY_AIM(Skill.MARKSMANSHIP, 10),        // +10% ranged damage per rank
    HEADHUNTER(Skill.MARKSMANSHIP, 20),        // +20% ranged damage on head hits per rank
    RECOVERY(Skill.MARKSMANSHIP, 20),          // 20% chance per rank to get an arrow back on a hit

    BRAWLER(Skill.CLOSE_COMBAT, 10),           // +10% melee damage per rank
    IRON_STANCE(Skill.CLOSE_COMBAT, 10),       // +10% knockback resistance per rank
    SECOND_WIND(Skill.CLOSE_COMBAT, 2),        // heal 2 health (1 heart) per rank on a melee kill

    THICK_SKIN(Skill.SURVIVAL, 8),             // -8% environmental damage per rank
    HARDY(Skill.SURVIVAL, 2),                  // +2 max health (1 heart) per rank
    FORAGER(Skill.SURVIVAL, 1),                // +1 hunger restored per rank when eating

    QUICK_DIAL(Skill.ENGINEERING, 10),         // chevrons lock 10% faster per rank
    EFFICIENT_SMELTING(Skill.ENGINEERING, 10), // 10% chance per rank of a bonus item from a furnace
    FIELD_REPAIR(Skill.ENGINEERING, 1),        // repairs the held item by 1 durability per rank every 5 s

    PROSPECTOR(Skill.XENOARCHAEOLOGY, 25),     // 25% chance per rank of extra raw naquadah
    SCHOLAR(Skill.XENOARCHAEOLOGY, 5),         // +5% XP in every skill per rank
    RELIC_HUNTER(Skill.XENOARCHAEOLOGY, 1);    // +1 luck per rank (better loot)

    public static final int MAX_RANK = 3;
    /** Skill level needed for rank 1, 2 and 3. */
    private static final int[] RANK_LEVELS = {6, 18, 30};

    public final Skill skill;
    /** The effect size of one rank, in the unit the description uses. */
    public final int perRank;

    Perk(Skill skill, int perRank) {
        this.skill = skill;
        this.perRank = perRank;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Level needed to buy the given rank (1-based). */
    public static int levelForRank(int rank) {
        return RANK_LEVELS[Math.max(0, Math.min(MAX_RANK, rank) - 1)];
    }

    public Component displayName() {
        return Component.translatable("sgcommand.perk." + id());
    }

    /** Description for a given number of ranks (shows the total effect). */
    public Component description(int ranks) {
        return Component.translatable("sgcommand.perk." + id() + ".desc", perRank * Math.max(1, ranks));
    }

    @Nullable
    public static Perk byId(String id) {
        for (Perk p : values()) {
            if (p.id().equals(id)) {
                return p;
            }
        }
        return null;
    }
}
