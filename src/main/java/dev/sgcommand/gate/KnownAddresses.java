package dev.sgcommand.gate;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Planet addresses the world knows. Shared by every player: when anyone learns an address (from a
 * cartouche, the research lab, or by stepping through the gate), it shows up in every DHD's
 * address book. Unknown planets can still be dialed by typing the glyphs by hand.
 */
public class KnownAddresses extends SavedData {
    private static final String NAME = "sgcommand_known_addresses";

    private final Set<String> known = new LinkedHashSet<>();

    public static KnownAddresses get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(KnownAddresses::new, KnownAddresses::load, null), NAME);
    }

    public boolean isKnown(Planet planet) {
        return planet.knownFromStart() || known.contains(planet.id());
    }

    /** Adds the planet. Returns true if it was new. */
    public boolean learn(Planet planet) {
        if (isKnown(planet)) {
            return false;
        }
        known.add(planet.id());
        setDirty();
        return true;
    }

    public void forgetAll() {
        known.clear();
        setDirty();
    }

    /**
     * Learns the planet and tells everyone on the server. {@code finder} is who found it (may be
     * null), {@code how} is a translation key taking the finder's name and the planet's name.
     */
    public static boolean learnAndAnnounce(MinecraftServer server, Planet planet, Component finder, String how) {
        if (!get(server).learn(planet)) {
            return false;
        }
        Component msg = Component.translatable(how, finder, planet.displayName(), Glyphs.format(planet.address()))
                .withStyle(ChatFormatting.AQUA);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(msg);
        }
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (String id : known) {
            list.add(StringTag.valueOf(id));
        }
        tag.put("Known", list);
        return tag;
    }

    private static KnownAddresses load(CompoundTag tag, HolderLookup.Provider registries) {
        KnownAddresses k = new KnownAddresses();
        ListTag list = tag.getList("Known", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            k.known.add(list.getString(i));
        }
        return k;
    }
}
