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
            .comment("Whether a closed iris stops hostile mobs coming through the gate.")
            .define("irisBlocksMobs", true);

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
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private SGConfig() {}
}
