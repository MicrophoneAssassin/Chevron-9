package dev.sgcommand.registry;

import dev.sgcommand.SGCommand;
import dev.sgcommand.menu.DhdMenu;
import dev.sgcommand.research.ResearchLabMenu;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, SGCommand.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<DhdMenu>> DHD = MENUS.register("dhd", () -> IMenuTypeExtension.create(DhdMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ResearchLabMenu>> RESEARCH_LAB = MENUS.register("research_lab",
            () -> new MenuType<>(ResearchLabMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {}
}
