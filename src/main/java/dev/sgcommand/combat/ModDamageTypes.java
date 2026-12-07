package dev.sgcommand.combat;

import dev.sgcommand.SGCommand;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Damage types for hitscan weapons (defined in data/sgcommand/damage_type). */
public final class ModDamageTypes {
    public static final ResourceKey<DamageType> BULLET = key("bullet");
    public static final ResourceKey<DamageType> STAFF_BLAST = key("staff_blast");
    public static final ResourceKey<DamageType> ZAT = key("zat");
    /** Every hitscan damage type. Counts as ranged for Marksmanship XP and perks. */
    public static final TagKey<DamageType> RANGED = TagKey.create(Registries.DAMAGE_TYPE, SGCommand.id("ranged"));

    private ModDamageTypes() {}

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, SGCommand.id(name));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> type, Entity shooter) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), shooter, shooter);
    }
}
