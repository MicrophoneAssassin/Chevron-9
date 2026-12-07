package dev.sgcommand.skill;

/** XP curve and perk points. Level 1 is the starting level. */
public final class SkillMath {
    /** One perk point every this many levels. */
    public static final int LEVELS_PER_POINT = 6;
    /** The server's level cap as last synced to this client (client side only). */
    public static volatile int clientLevelCap = 50;

    private SkillMath() {}

    /** XP needed to go from {@code level} to {@code level + 1}. */
    public static int xpToNext(int level) {
        return 50 + 25 * level;
    }

    public static int level(double xp, int cap) {
        int level = 1;
        double rest = xp;
        while (level < cap && rest >= xpToNext(level)) {
            rest -= xpToNext(level);
            level++;
        }
        return level;
    }

    /** XP gathered toward the next level (0 at the cap). */
    public static double xpIntoLevel(double xp, int cap) {
        int level = 1;
        double rest = xp;
        while (level < cap && rest >= xpToNext(level)) {
            rest -= xpToNext(level);
            level++;
        }
        return level >= cap ? 0 : rest;
    }

    public static int points(int level) {
        return level / LEVELS_PER_POINT;
    }

    /** The next level that awards a perk point. */
    public static int nextPointLevel(int level) {
        return (level / LEVELS_PER_POINT + 1) * LEVELS_PER_POINT;
    }
}
