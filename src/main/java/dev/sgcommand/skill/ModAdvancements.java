package dev.sgcommand.skill;

import dev.sgcommand.SGCommand;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.level.ServerPlayer;

/**
 * Grants the advancements that vanilla triggers can't detect (skill levels, perks). Those use an
 * "impossible" criterion in their JSON, and code awards it here.
 */
public final class ModAdvancements {
    private ModAdvancements() {}

    public static void award(ServerPlayer player, String path) {
        AdvancementHolder holder = player.server.getAdvancements().get(SGCommand.id(path));
        if (holder == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
        for (String criterion : progress.getRemainingCriteria()) {
            player.getAdvancements().award(holder, criterion);
        }
    }
}
