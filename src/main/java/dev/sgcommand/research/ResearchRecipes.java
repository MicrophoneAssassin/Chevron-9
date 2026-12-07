package dev.sgcommand.research;

import dev.sgcommand.gate.Planet;
import dev.sgcommand.registry.ModItems;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What the research lab makes of each artifact. Each study takes one naquadah ingot as power.
 * A result is either a planet address (learned by the whole world) or an item.
 */
public final class ResearchRecipes {
    public record Result(@Nullable Planet planet, @Nullable Supplier<ItemStack> item) {
        static Result address(Planet planet) {
            return new Result(planet, null);
        }

        static Result item(Supplier<ItemStack> item) {
            return new Result(null, item);
        }
    }

    /** Ticks one study takes. */
    /** Ticks to study one artifact (from the config). */
    public static int time() {
        return 20 * dev.sgcommand.SGConfig.RESEARCH_SECONDS.getAsInt();
    }

    private static Map<Item, Result> recipes;

    private ResearchRecipes() {}

    private static Map<Item, Result> all() {
        if (recipes == null) {
            Map<Item, Result> m = new LinkedHashMap<>();
            m.put(ModItems.ABYDOS_CARTOUCHE.get(), Result.address(Planet.ABYDOS));
            m.put(ModItems.CHULAK_CARTOUCHE.get(), Result.address(Planet.CHULAK));
            m.put(ModItems.GOAULD_TABLET.get(), Result.address(Planet.ICE));
            m.put(ModItems.ANCIENT_DATA_CRYSTAL.get(), Result.address(Planet.NETU));
            m.put(ModItems.ANCIENT_RELIC.get(), Result.item(() -> new ItemStack(ModItems.ANCIENT_TOME.get())));
            m.put(ModItems.GOAULD_TECH.get(), Result.item(() -> new ItemStack(ModItems.PERSONAL_SHIELD.get())));
            recipes = m;
        }
        return recipes;
    }

    @Nullable
    public static Result get(ItemStack stack) {
        return stack.isEmpty() ? null : all().get(stack.getItem());
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.is(ModItems.NAQUADAH_INGOT.get());
    }
}
