package dev.sgcommand;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common (server + client) config. Values from SCOPE.md: wormhole duration, skill cap, XP rate. */
public final class SGConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.push("stargate");
    }

    public static final ModConfigSpec.IntValue WORMHOLE_DURATION_SECONDS = BUILDER
            .comment("How long an outgoing wormhole stays open, in seconds. (The show's limit is 38 minutes = 2280.)")
            .defineInRange("wormholeDurationSeconds", 120, 10, 2280);

    public static final ModConfigSpec.BooleanValue IRIS_BLOCKS_MOBS = BUILDER
            .comment("Whether a closed iris destroys mobs and items that come through the gate. Players and pets are always bounced back.")
            .define("irisBlocksMobs", true);

    static {
        BUILDER.pop();
        BUILDER.push("sgc");
    }

    public static final ModConfigSpec.BooleanValue SPAWN_NEW_PLAYERS_AT_SGC = BUILDER
            .comment("Whether brand-new players start the game inside Stargate Command.")
            .define("spawnNewPlayersAtSgc", true);

    public static final ModConfigSpec.BooleanValue RESPAWN_AT_SGC = BUILDER
            .comment("Whether players with no bed or respawn anchor respawn in Stargate Command instead of the world spawn.")
            .define("respawnAtSgc", true);

    static {
        BUILDER.pop();
        BUILDER.push("skills");
    }

    public static final ModConfigSpec.IntValue SKILL_LEVEL_CAP = BUILDER
            .comment("Maximum level for each skill.")
            .defineInRange("skillLevelCap", 50, 1, 200);

    public static final ModConfigSpec.DoubleValue SKILL_XP_MULTIPLIER = BUILDER
            .comment("Multiplier applied to all skill XP gains.")
            .defineInRange("skillXpMultiplier", 1.0, 0.0, 100.0);

    static {
        BUILDER.pop();
        BUILDER.push("planets");
    }

    public static final ModConfigSpec.BooleanValue COLD_EXPOSURE = BUILDER
            .comment("Whether players freeze on the ice world P3X-421 without warm clothes or a fire nearby.")
            .define("coldExposure", true);

    public static final ModConfigSpec.DoubleValue COLD_DAMAGE = BUILDER
            .comment("Damage dealt every 2 seconds to a fully frozen player on P3X-421.")
            .defineInRange("coldDamage", 1.0, 0.0, 20.0);

    public static final ModConfigSpec.IntValue GARRISON_RETURN_MINUTES = BUILDER
            .comment("Minutes after a planet's enemies were last sent in before a new group can arrive (Chulak, P3X-421).")
            .defineInRange("garrisonReturnMinutes", 3, 0, 1440);

    public static final ModConfigSpec.IntValue BOSS_RETURN_MINUTES = BUILDER
            .comment("Minutes before a new Goa'uld can take the throne on Netu after the last one appeared.")
            .defineInRange("bossReturnMinutes", 20, 0, 1440);

    static {
        BUILDER.pop();
        BUILDER.push("combat");
    }

    public static final ModConfigSpec.DoubleValue ENEMY_DAMAGE_MULTIPLIER = BUILDER
            .comment("Multiplier on all damage dealt by this mod's enemies (Jaffa, Serpent Guards, Unas, Goa'uld).")
            .defineInRange("enemyDamageMultiplier", 1.0, 0.0, 10.0);

    static {
        BUILDER.pop();
        BUILDER.push("research");
    }

    public static final ModConfigSpec.IntValue RESEARCH_SECONDS = BUILDER
            .comment("How long the research lab takes to study one artifact, in seconds.")
            .defineInRange("researchSeconds", 10, 1, 600);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private SGConfig() {}
}
