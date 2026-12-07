package dev.sgcommand.registry;

import dev.sgcommand.SGCommand;
import dev.sgcommand.item.IrisItem;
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

    public static final DeferredItem<IrisItem> IRIS = ITEMS.registerItem("iris", IrisItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> IRIS_CONTROL = ITEMS.registerSimpleBlockItem(ModBlocks.IRIS_CONTROL);
    public static final DeferredItem<BlockItem> INFIRMARY_BED = ITEMS.registerSimpleBlockItem(ModBlocks.INFIRMARY_BED);
    public static final DeferredItem<BlockItem> SGC_ELEVATOR = ITEMS.registerSimpleBlockItem(ModBlocks.SGC_ELEVATOR);

    private ModItems() {}
}
