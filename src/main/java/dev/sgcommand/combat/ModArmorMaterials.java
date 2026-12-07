package dev.sgcommand.combat;

import dev.sgcommand.SGCommand;
import dev.sgcommand.registry.ModItems;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, SGCommand.MODID);

    /** Tier 1, Earth: SGC battle dress and tactical vest. Between chainmail and iron. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SGC_BDU = MATERIALS.register("sgc_bdu", () -> new ArmorMaterial(
            defense(2, 4, 5, 2), 12, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.LEATHER),
            List.of(new ArmorMaterial.Layer(SGCommand.id("sgc_bdu"))), 0.0f, 0.0f));

    /** Tier 2, Jaffa: heavier than iron, a little toughness. Full set boosts staff weapons. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> JAFFA = MATERIALS.register("jaffa", () -> new ArmorMaterial(
            defense(2, 5, 7, 2), 10, SoundEvents.ARMOR_EQUIP_CHAIN, () -> Ingredient.of(ModItems.NAQUADAH_INGOT.get()),
            List.of(new ArmorMaterial.Layer(SGCommand.id("jaffa"))), 1.0f, 0.0f));

    /** Cold-weather gear for the ice world: little protection, but two or more pieces keep the cold out. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> COLD_WEATHER = MATERIALS.register("cold_weather", () -> new ArmorMaterial(
            defense(1, 2, 3, 1), 15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.WHITE_WOOL),
            List.of(new ArmorMaterial.Layer(SGCommand.id("cold_weather"))), 0.0f, 0.0f));

    private ModArmorMaterials() {}

    private static EnumMap<ArmorItem.Type, Integer> defense(int helmet, int legs, int chest, int boots) {
        EnumMap<ArmorItem.Type, Integer> m = new EnumMap<>(ArmorItem.Type.class);
        m.put(ArmorItem.Type.HELMET, helmet);
        m.put(ArmorItem.Type.LEGGINGS, legs);
        m.put(ArmorItem.Type.CHESTPLATE, chest);
        m.put(ArmorItem.Type.BOOTS, boots);
        m.put(ArmorItem.Type.BODY, chest);
        return m;
    }
}
