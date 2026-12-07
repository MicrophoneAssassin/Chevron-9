package dev.sgcommand.gate;

import dev.sgcommand.SGCommand;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * An off-world destination with a fixed gate address. Its gate site is built the first time
 * someone dials it (see {@link PlanetSites}).
 */
public record Planet(String id, ResourceKey<Level> dimension, List<Integer> address, SiteType site) {
    public enum SiteType { PYRAMID, SGC, CAMP }

    public static final Planet ABYDOS = new Planet("abydos",
            ResourceKey.create(Registries.DIMENSION, SGCommand.id("abydos")),
            List.of(27, 7, 15, 32, 12, 30),
            SiteType.PYRAMID);

    /** Stargate Command, Earth's gate. Its own dimension, a base carved into solid rock (see {@link SgcBase}). */
    public static final Planet SGC = new Planet("sgc",
            ResourceKey.create(Registries.DIMENSION, SGCommand.id("sgc")),
            List.of(28, 26, 5, 36, 11, 29),
            SiteType.SGC);

    /**
     * P3X-118: a wooded training world and the first off-world mission. A Jaffa camp sits near the
     * gate, and a squad turns up whenever someone arrives (see {@link TrainingCamp}).
     */
    public static final Planet TRAINING = new Planet("p3x_118",
            ResourceKey.create(Registries.DIMENSION, SGCommand.id("p3x_118")),
            List.of(3, 18, 22, 9, 34, 14),
            SiteType.CAMP);

    /** Order here is the order in the DHD address book: the first mission comes first. */
    public static final List<Planet> ALL = List.of(SGC, TRAINING, ABYDOS);

    public Component displayName() {
        return Component.translatable("sgcommand.planet." + id);
    }

    @Nullable
    public static Planet byAddress(List<Integer> address) {
        for (Planet p : ALL) {
            if (p.address.equals(address)) {
                return p;
            }
        }
        return null;
    }

    @Nullable
    public static Planet byDimension(ResourceKey<Level> dimension) {
        for (Planet p : ALL) {
            if (p.dimension.equals(dimension)) {
                return p;
            }
        }
        return null;
    }

    public static boolean isReserved(List<Integer> address) {
        return byAddress(address) != null;
    }

    /** Friendly name for any dimension: Earth, a planet name, or the raw id. */
    public static Component worldName(ResourceKey<Level> dimension) {
        if (dimension.equals(Level.OVERWORLD)) {
            return Component.translatable("sgcommand.world.earth");
        }
        if (dimension.equals(Level.NETHER)) {
            return Component.translatable("sgcommand.world.nether");
        }
        if (dimension.equals(Level.END)) {
            return Component.translatable("sgcommand.world.end");
        }
        Planet p = byDimension(dimension);
        return p != null ? p.displayName() : Component.literal(dimension.location().toString());
    }
}
