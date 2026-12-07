package dev.sgcommand.event;

import dev.sgcommand.SGConfig;
import dev.sgcommand.gate.Glyphs;
import dev.sgcommand.gate.Planet;
import dev.sgcommand.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.sgcommand.gate.SgcBase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;

/** Makes the SGC home: brand-new players start there, and anyone without a bed respawns there. */
public final class SgcSpawn {
    private static final String JOINED = "sgcommand_joined";
    /** A player counts as brand new if they have played less than this many ticks. */
    private static final int NEW_PLAYER_TICKS = 20 * 10;

    private SgcSpawn() {}

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) {
            root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        CompoundTag data = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (data.getBoolean(JOINED)) {
            return;
        }
        data.putBoolean(JOINED, true);
        // Players who were already in the world before this version keep their place.
        boolean brandNew = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) < NEW_PLAYER_TICKS;
        if (!brandNew || !SGConfig.SPAWN_NEW_PLAYERS_AT_SGC.getAsBoolean()) {
            return;
        }
        ServerLevel sgc = SgcBase.ensure(player.server);
        if (sgc != null) {
            player.teleportTo(sgc, SgcBase.SPAWN.x, SgcBase.SPAWN.y, SgcBase.SPAWN.z, SgcBase.SPAWN_YAW, 0.0f);
            giveStarterKit(player);
        }
    }

    public static void onRespawnPosition(PlayerRespawnPositionEvent event) {
        if (event.isFromEndFight() || !SGConfig.RESPAWN_AT_SGC.getAsBoolean()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean hasRespawnPoint = player.getRespawnPosition() != null && !event.getOriginalDimensionTransition().missingRespawnBlock();
        if (hasRespawnPoint) {
            return;
        }
        ServerLevel sgc = SgcBase.ensure(player.server);
        if (sgc != null) {
            event.setDimensionTransition(new DimensionTransition(sgc, SgcBase.SPAWN, Vec3.ZERO, SgcBase.SPAWN_YAW, 0.0f,
                    DimensionTransition.DO_NOTHING));
        }
    }

    /** Standard SGC issue for a new recruit, plus their first orders. */
    private static void giveStarterKit(ServerPlayer player) {
        for (ItemStack stack : new ItemStack[] {
                new ItemStack(ModItems.PISTOL.get()),
                new ItemStack(ModItems.PISTOL_ROUNDS.get(), 48),
                new ItemStack(ModItems.SGC_VEST.get()),
                new ItemStack(ModItems.SGC_HELMET.get()),
                new ItemStack(ModItems.SGC_TROUSERS.get()),
                new ItemStack(ModItems.SGC_BOOTS.get()),
                new ItemStack(Items.BREAD, 8)}) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        player.sendSystemMessage(Component.translatable("sgcommand.message.first_mission",
                Planet.TRAINING.displayName(), Glyphs.format(Planet.TRAINING.address())).withStyle(ChatFormatting.GOLD));
    }
}
