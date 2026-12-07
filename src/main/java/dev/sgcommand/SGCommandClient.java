package dev.sgcommand;

import dev.sgcommand.client.DhdScreen;
import dev.sgcommand.client.StargateRenderer;
import dev.sgcommand.registry.ModBlockEntities;
import dev.sgcommand.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only entry point. Never loaded on a dedicated server. */
@Mod(value = SGCommand.MODID, dist = Dist.CLIENT)
public class SGCommandClient {
    public SGCommandClient(IEventBus modEventBus, ModContainer container) {
        // In-game config screen: Mods list > Stargate Command > Config.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(SGCommandClient::registerScreens);
        modEventBus.addListener(SGCommandClient::registerRenderers);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.DHD.get(), DhdScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.STARGATE.get(), StargateRenderer::new);
    }
}
