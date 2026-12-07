package dev.sgcommand.gate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** World-wide registry of every Stargate: address -> dimension + position. Saved with the overworld. */
public class GateNetwork extends SavedData {
    private static final String NAME = "sgcommand_gate_network";

    public record Entry(List<Integer> address, ResourceKey<Level> dimension, BlockPos pos) {}

    private final Map<List<Integer>, Entry> gates = new LinkedHashMap<>();
    /** Planet id -> gate base position, for planets whose site has been built. */
    private final Map<String, BlockPos> planetSites = new LinkedHashMap<>();

    public static GateNetwork get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(GateNetwork::new, GateNetwork::load, null), NAME);
    }

    @Nullable
    public Entry lookup(List<Integer> address) {
        return gates.get(address);
    }

    public List<Entry> entries() {
        return new ArrayList<>(gates.values());
    }

    public void put(List<Integer> address, ResourceKey<Level> dimension, BlockPos pos) {
        gates.put(List.copyOf(address), new Entry(List.copyOf(address), dimension, pos.immutable()));
        setDirty();
    }

    /** Removes an address, but only if it still points at the given gate. */
    public void remove(List<Integer> address, ResourceKey<Level> dimension, BlockPos pos) {
        Entry e = gates.get(address);
        if (e != null && e.dimension().equals(dimension) && e.pos().equals(pos)) {
            gates.remove(address);
            setDirty();
        }
    }

    /** A random address that no gate uses and that isn't reserved for a planet. */
    public List<Integer> newAddress(RandomSource random) {
        List<Integer> address;
        do {
            address = Glyphs.random(random);
        } while (gates.containsKey(address) || Planet.isReserved(address));
        return address;
    }

    @Nullable
    public BlockPos planetSite(String planetId) {
        return planetSites.get(planetId);
    }

    public void setPlanetSite(String planetId, BlockPos gateBase) {
        planetSites.put(planetId, gateBase.immutable());
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry e : gates.values()) {
            CompoundTag t = new CompoundTag();
            t.putIntArray("Address", Glyphs.toArray(e.address()));
            t.putString("Dimension", e.dimension().location().toString());
            t.putLong("Pos", e.pos().asLong());
            list.add(t);
        }
        tag.put("Gates", list);
        CompoundTag sites = new CompoundTag();
        planetSites.forEach((id, pos) -> sites.putLong(id, pos.asLong()));
        tag.put("PlanetSites", sites);
        return tag;
    }

    private static GateNetwork load(CompoundTag tag, HolderLookup.Provider registries) {
        GateNetwork net = new GateNetwork();
        ListTag list = tag.getList("Gates", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            List<Integer> address = Glyphs.fromArray(t.getIntArray("Address"));
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dimension"));
            if (dim == null || !Glyphs.isValidAddress(address)) {
                continue;
            }
            net.gates.put(address, new Entry(address, ResourceKey.create(Registries.DIMENSION, dim), BlockPos.of(t.getLong("Pos"))));
        }
        CompoundTag sites = tag.getCompound("PlanetSites");
        for (String id : sites.getAllKeys()) {
            net.planetSites.put(id, BlockPos.of(sites.getLong(id)));
        }
        return net;
    }
}
