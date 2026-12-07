package dev.sgcommand.registry;

import dev.sgcommand.SGCommand;
import dev.sgcommand.entity.GoauldEntity;
import dev.sgcommand.entity.JaffaEntity;
import dev.sgcommand.entity.SerpentGuardEntity;
import dev.sgcommand.entity.UnasEntity;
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

    public static final DeferredHolder<EntityType<?>, EntityType<SerpentGuardEntity>> SERPENT_GUARD = ENTITIES.register("serpent_guard",
            () -> EntityType.Builder.of(SerpentGuardEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.74f)
                    .clientTrackingRange(8)
                    .build("sgcommand:serpent_guard"));

    public static final DeferredHolder<EntityType<?>, EntityType<UnasEntity>> UNAS = ENTITIES.register("unas",
            () -> EntityType.Builder.of(UnasEntity::new, MobCategory.MONSTER)
                    .sized(0.75f, 2.3f)
                    .eyeHeight(2.0f)
                    .clientTrackingRange(8)
                    .build("sgcommand:unas"));

    public static final DeferredHolder<EntityType<?>, EntityType<GoauldEntity>> GOAULD = ENTITIES.register("goauld",
            () -> EntityType.Builder.of(GoauldEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.74f)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("sgcommand:goauld"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(JAFFA.get(), JaffaEntity.createAttributes().build());
        event.put(SERPENT_GUARD.get(), SerpentGuardEntity.createAttributes().build());
        event.put(UNAS.get(), UnasEntity.createAttributes().build());
        event.put(GOAULD.get(), GoauldEntity.createAttributes().build());
    }

    /** Jaffa, Serpent Guards and Unas roam in daylight too, so they ignore the usual darkness rule. */
    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        anyLight(event, JAFFA.get());
        anyLight(event, SERPENT_GUARD.get());
        anyLight(event, UNAS.get());
    }

    private static <T extends Monster> void anyLight(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {}
}
