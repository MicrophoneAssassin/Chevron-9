package dev.sgcommand.registry;

import dev.sgcommand.SGCommand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SGCommand.MODID);

    public static final DeferredItem<BlockItem> STARGATE = ITEMS.registerSimpleBlockItem(ModBlocks.STARGATE,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<BlockItem> DHD = ITEMS.registerSimpleBlockItem(ModBlocks.DHD,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    public static final DeferredItem<BlockItem> NAQUADAH_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.NAQUADAH_ORE);
    public static final DeferredItem<BlockItem> SANDSTONE_NAQUADAH_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.SANDSTONE_NAQUADAH_ORE);
    public static final DeferredItem<Item> RAW_NAQUADAH = ITEMS.registerSimpleItem("raw_naquadah");
    public static final DeferredItem<Item> NAQUADAH_INGOT = ITEMS.registerSimpleItem("naquadah_ingot");

    public static final DeferredItem<BlockItem> NAQUADAH_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.NAQUADAH_BLOCK);

    private ModItems() {}
}
