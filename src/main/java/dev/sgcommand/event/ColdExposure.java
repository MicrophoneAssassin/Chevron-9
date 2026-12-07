package dev.sgcommand.event;

import dev.sgcommand.SGConfig;
import dev.sgcommand.combat.ModDamageTypes;
import dev.sgcommand.gate.Planet;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The ice world is bitterly cold. Players there slowly freeze (the vanilla frost overlay) and then
 * take cold damage, unless they are warm enough: two pieces of cold-weather gear, a full set of
 * leather, or standing near a fire, campfire, lava or magma.
 */
public final class ColdExposure {
    /** Warmth needed to stay comfortable: 2 per cold-weather piece, 1 per leather piece. */
    private static final int WARM = 4;
    /** Frost is kept just under the vanilla threshold so only our own damage applies. */
    private static final int FROST_CAP = 139;
    private static final int HEAT_RADIUS = 4;

    private static final Map<ServerPlayer, Boolean> NEAR_HEAT = new WeakHashMap<>();
    private static final Map<UUID, Long> LAST_HINT = new java.util.HashMap<>();

    private ColdExposure() {}

    public static void register(IEventBus bus) {
        bus.addListener(ColdExposure::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()
                || !player.level().dimension().equals(Planet.ICE.dimension()) || !SGConfig.COLD_EXPOSURE.getAsBoolean()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (player.tickCount % 20 == 0) {
            NEAR_HEAT.put(player, nearHeat(level, player.blockPosition()));
        }
        int warmth = warmth(player);
        if (warmth >= WARM || NEAR_HEAT.getOrDefault(player, false)) {
            return;
        }
        // Vanilla thaws 2 per tick; adding 3 (or 2.5 when half dressed) makes the frost creep up.
        int add = warmth >= 2 ? (player.tickCount % 2 == 0 ? 3 : 2) : 3;
        int frozen = Math.min(FROST_CAP, player.getTicksFrozen() + add);
        player.setTicksFrozen(frozen);
        if (frozen >= FROST_CAP && player.tickCount % 40 == 0) {
            player.hurt(ModDamageTypes.environment(level, ModDamageTypes.COLD), (float) SGConfig.COLD_DAMAGE.getAsDouble());
        }
        long now = level.getGameTime();
        Long last = LAST_HINT.get(player.getUUID());
        if (frozen > 60 && (last == null || now - last > 20 * 90)) {
            LAST_HINT.put(player.getUUID(), now);
            player.displayClientMessage(Component.translatable("sgcommand.message.freezing"), true);
        }
    }

    private static int warmth(ServerPlayer player) {
        int warmth = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof ArmorItem armor) {
                if (armor.getMaterial().value() == dev.sgcommand.combat.ModArmorMaterials.COLD_WEATHER.get()) {
                    warmth += 2;
                } else if (armor.getMaterial().value() == ArmorMaterials.LEATHER.value()) {
                    warmth += 1;
                }
            }
        }
        return warmth;
    }

    private static boolean nearHeat(ServerLevel level, BlockPos centre) {
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-HEAT_RADIUS, -2, -HEAT_RADIUS), centre.offset(HEAT_RADIUS, 2, HEAT_RADIUS))) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.CAMPFIRES) || s.is(BlockTags.FIRE) || s.is(Blocks.LAVA) || s.is(Blocks.MAGMA_BLOCK)) {
                return true;
            }
        }
        return false;
    }
}
