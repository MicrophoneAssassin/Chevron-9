package dev.sgcommand;

import com.mojang.logging.LogUtils;
import dev.sgcommand.combat.ModArmorMaterials;
import dev.sgcommand.combat.ModDataComponents;
import dev.sgcommand.combat.ModEffects;
import dev.sgcommand.combat.Tier3Events;
import dev.sgcommand.event.ColdExposure;
import dev.sgcommand.event.EnemyDamage;
import dev.sgcommand.event.SgcCommand;
import dev.sgcommand.event.SgcSpawn;
import dev.sgcommand.network.ModNetwork;
import dev.sgcommand.registry.ModBlockEntities;
import dev.sgcommand.registry.ModBlocks;
import dev.sgcommand.registry.ModCreativeTabs;
import dev.sgcommand.registry.ModEntities;
import dev.sgcommand.registry.ModItems;
import dev.sgcommand.registry.ModMenus;
import dev.sgcommand.registry.ModSounds;
import dev.sgcommand.skill.ModAttachments;
import dev.sgcommand.skill.SkillEvents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/** Entry point for Stargate Command. Registers every registry and the common config. */
@Mod(SGCommand.MODID)
public class SGCommand {
    public static final String MODID = "sgcommand";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SGCommand(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.COMPONENTS.register(modEventBus);
        ModArmorMaterials.MATERIALS.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        ModAttachments.ATTACHMENTS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ModNetwork::register);
        modEventBus.addListener(ModEntities::registerAttributes);
        modEventBus.addListener(ModEntities::registerSpawnPlacements);
        modContainer.registerConfig(ModConfig.Type.COMMON, SGConfig.SPEC);

        NeoForge.EVENT_BUS.addListener(SgcSpawn::onLogin);
        NeoForge.EVENT_BUS.addListener(SgcSpawn::onRespawnPosition);
        NeoForge.EVENT_BUS.addListener(SgcCommand::register);
        SkillEvents.register(NeoForge.EVENT_BUS);
        Tier3Events.register(NeoForge.EVENT_BUS);
        ColdExposure.register(NeoForge.EVENT_BUS);
        EnemyDamage.register(NeoForge.EVENT_BUS);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Stargate Command online. Wormhole duration: {}s", SGConfig.WORMHOLE_DURATION_SECONDS.getAsInt());
    }

    /** Shorthand for a ResourceLocation in this mod's namespace. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
