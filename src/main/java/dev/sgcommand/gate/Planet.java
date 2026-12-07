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
    public enum SiteType { PYRAMID, SGC }

    public static final Planet ABYDOS = new Planet("abydos",
            ResourceKey.create(Registries.DIMENSION, SGCommand.id("abydos")),
            List.of(27, 7, 15, 32, 12, 30),
            SiteType.PYRAMID);

    /** Stargate Command, Earth's gate. Its own dimension, a base carved into solid rock (see {@link SgcBase}). */
    public static final Planet SGC = new Planet("sgc",
            ResourceKey.create(Registries.DIMENSION, SGCommand.id("sgc")),
            List.of(28, 26, 5, 36, 11, 29),
            SiteType.SGC);

    public static final List<Planet> ALL = List.of(SGC, ABYDOS);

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
