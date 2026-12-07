package dev.sgcommand;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sgcommand.client.DhdScreen;
import dev.sgcommand.client.JaffaRenderer;
import dev.sgcommand.client.ResearchLabScreen;
import dev.sgcommand.client.SimpleHumanoidRenderer;
import dev.sgcommand.registry.ModEntities;
import dev.sgcommand.client.SkillScreen;
import dev.sgcommand.registry.ModItems;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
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
        modEventBus.addListener(SGCommandClient::registerKeys);
        modEventBus.addListener(SGCommandClient::registerItemExtensions);
        NeoForge.EVENT_BUS.addListener(SGCommandClient::onClientTick);
    }

    /** Opens the skill screen. */
    public static final KeyMapping SKILLS_KEY = new KeyMapping("key.sgcommand.skills", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K, "key.categories.sgcommand");

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SKILLS_KEY);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (SKILLS_KEY.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                mc.setScreen(new SkillScreen());
            }
        }
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.DHD.get(), DhdScreen::new);
        event.register(ModMenus.RESEARCH_LAB.get(), ResearchLabScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.STARGATE.get(), StargateRenderer::new);
        event.registerEntityRenderer(ModEntities.JAFFA.get(), JaffaRenderer::new);
        event.registerEntityRenderer(ModEntities.SERPENT_GUARD.get(), JaffaRenderer::new);
        event.registerEntityRenderer(ModEntities.UNAS.get(),
                ctx -> new SimpleHumanoidRenderer<>(ctx, SGCommand.id("textures/entity/unas.png"), 1.15f));
        event.registerEntityRenderer(ModEntities.GOAULD.get(),
                ctx -> new SimpleHumanoidRenderer<>(ctx, SGCommand.id("textures/entity/goauld.png"), 1.0f));
    }

    /** Guns and the zat are held up and aimed with both arms in third person, like a loaded crossbow. */
    private static void registerItemExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
        }, ModItems.PISTOL.get(), ModItems.SMG.get(), ModItems.ZAT.get());
    }
}
