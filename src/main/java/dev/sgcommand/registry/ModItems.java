package dev.sgcommand.registry;

import dev.sgcommand.SGCommand;
import dev.sgcommand.combat.DetonatorItem;
import dev.sgcommand.combat.GdoItem;
import dev.sgcommand.combat.GunItem;
import dev.sgcommand.combat.ModArmorMaterials;
import dev.sgcommand.combat.StaffWeaponItem;
import dev.sgcommand.combat.ZatItem;
import dev.sgcommand.item.IrisItem;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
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

    // --- M5: tier 1 (Earth) gear ---
    public static final DeferredItem<Item> PISTOL_ROUNDS = ITEMS.registerSimpleItem("pistol_rounds");
    public static final DeferredItem<Item> SMG_ROUNDS = ITEMS.registerSimpleItem("smg_rounds");

    /** M9 Beretta: semi-automatic, accurate. */
    public static final DeferredItem<GunItem> PISTOL = ITEMS.registerItem("pistol", p -> new GunItem(p,
            new GunItem.Stats(6.0f, 48.0, 0.6f, 6, 15, 30, false, 1.6f, () -> PISTOL_ROUNDS.get())));
    /** P90: fully automatic, big magazine, weaker per round. */
    public static final DeferredItem<GunItem> SMG = ITEMS.registerItem("smg", p -> new GunItem(p,
            new GunItem.Stats(3.0f, 40.0, 2.5f, 2, 50, 50, true, 1.9f, () -> SMG_ROUNDS.get())));

    public static final DeferredItem<ArmorItem> SGC_HELMET = armor("sgc_helmet", ModArmorMaterials.SGC_BDU, ArmorItem.Type.HELMET, 15);
    public static final DeferredItem<ArmorItem> SGC_VEST = armor("sgc_vest", ModArmorMaterials.SGC_BDU, ArmorItem.Type.CHESTPLATE, 15);
    public static final DeferredItem<ArmorItem> SGC_TROUSERS = armor("sgc_trousers", ModArmorMaterials.SGC_BDU, ArmorItem.Type.LEGGINGS, 15);
    public static final DeferredItem<ArmorItem> SGC_BOOTS = armor("sgc_boots", ModArmorMaterials.SGC_BDU, ArmorItem.Type.BOOTS, 15);

    public static final DeferredItem<GdoItem> GDO = ITEMS.registerItem("gdo", GdoItem::new,
            new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> C4 = ITEMS.registerSimpleBlockItem(ModBlocks.C4);
    public static final DeferredItem<DetonatorItem> DETONATOR = ITEMS.registerItem("detonator", DetonatorItem::new);

    // --- M5: tier 2 (Jaffa) gear ---
    public static final DeferredItem<StaffWeaponItem> STAFF_WEAPON = ITEMS.registerItem("staff_weapon", StaffWeaponItem::new,
            new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ZatItem> ZAT = ITEMS.registerItem("zat", ZatItem::new,
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<ArmorItem> JAFFA_HELMET = armor("jaffa_helmet", ModArmorMaterials.JAFFA, ArmorItem.Type.HELMET, 22);
    public static final DeferredItem<ArmorItem> SERPENT_GUARD_HELMET = armor("serpent_guard_helmet", ModArmorMaterials.JAFFA, ArmorItem.Type.HELMET, 26);
    public static final DeferredItem<ArmorItem> JAFFA_CHESTPLATE = armor("jaffa_chestplate", ModArmorMaterials.JAFFA, ArmorItem.Type.CHESTPLATE, 22);
    public static final DeferredItem<ArmorItem> JAFFA_LEGGINGS = armor("jaffa_leggings", ModArmorMaterials.JAFFA, ArmorItem.Type.LEGGINGS, 22);
    public static final DeferredItem<ArmorItem> JAFFA_BOOTS = armor("jaffa_boots", ModArmorMaterials.JAFFA, ArmorItem.Type.BOOTS, 22);

    public static final DeferredItem<DeferredSpawnEggItem> JAFFA_SPAWN_EGG = ITEMS.registerItem("jaffa_spawn_egg",
            p -> new DeferredSpawnEggItem(ModEntities.JAFFA, 0x8A6A3A, 0xC9A227, p));

    private static DeferredItem<ArmorItem> armor(String name, Holder<ArmorMaterial> material, ArmorItem.Type type, int durabilityFactor) {
        return ITEMS.registerItem(name, p -> new ArmorItem(material, type, p.durability(type.getDurability(durabilityFactor))));
    }

    private ModItems() {}
}
