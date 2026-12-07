package dev.sgcommand.registry;

import dev.sgcommand.SGCommand;
import dev.sgcommand.entity.JaffaEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, SGCommand.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<JaffaEntity>> JAFFA = ENTITIES.register("jaffa",
            () -> EntityType.Builder.of(JaffaEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.74f)
                    .clientTrackingRange(8)
                    .build("sgcommand:jaffa"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(JAFFA.get(), JaffaEntity.createAttributes().build());
    }

    /** Jaffa patrol in daylight too, so they ignore the usual darkness rule. */
    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(JAFFA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {}
}
