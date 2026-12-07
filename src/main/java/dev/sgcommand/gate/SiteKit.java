package dev.sgcommand.gate;

import dev.sgcommand.SGCommand;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;

/** Small building and spawning helpers shared by the planet sites. */
final class SiteKit {
    static final int FLAGS = Block.UPDATE_CLIENTS;
    /** Planet id -> game time of the last reinforcement wave. Resets on restart, which is fine. */
    private static final Map<String, Long> LAST_WAVE = new HashMap<>();

    private SiteKit() {}

    static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, SGCommand.id(path));
    }

    /** Loads every chunk overlapping the box so the builder can write into it. */
    static void loadArea(ServerLevel level, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1 + 15; x += 16) {
            for (int z = z0; z <= z1 + 15; z += 16) {
                level.getChunk(Math.min(x, x1) >> 4, Math.min(z, z1) >> 4);
            }
        }
    }

    /** Average surface height at the sample points, never below sea level. */
    static int floorHeight(ServerLevel level, int[][] samples) {
        int sum = 0;
        for (int[] s : samples) {
            sum += level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s[0], s[1]) - 1;
        }
        return Math.max(level.getSeaLevel(), sum / samples.length);
    }

    /**
     * Flattens a rectangle: clears everything up to {@code clear} blocks above the floor, sets the
     * floor block, and fills holes (air, water, lava) below it with {@code fill}.
     */
    static void flatten(ServerLevel level, int x0, int z0, int x1, int z1, int floor, int clear, BlockState surface, BlockState fill) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = floor + 1; y <= floor + clear; y++) {
                    if (!level.getBlockState(p.set(x, y, z)).isAir()) {
                        level.setBlock(p, air, FLAGS);
                    }
                }
                level.setBlock(p.set(x, floor, z), surface, FLAGS);
                for (int y = floor - 1; y > floor - 30 && y > level.getMinBuildHeight(); y--) {
                    BlockState s = level.getBlockState(p.set(x, y, z));
                    if (!s.canBeReplaced() && s.getFluidState().isEmpty()) {
                        break;
                    }
                    level.setBlock(p, fill, FLAGS);
                }
            }
        }
    }

    static void fill(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    level.setBlock(p.set(x, y, z), state, FLAGS);
                }
            }
        }
    }

    /** A hollow box: walls, floor and ceiling of {@code shell}, air inside. */
    static void room(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState shell) {
        fill(level, x0, y0, z0, x1, y1, z1, shell);
        fill(level, x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1, Blocks.AIR.defaultBlockState());
    }

    /** Stone dais under and in front of the gate, the gate itself, and a DHD to its right. */
    static BlockPos gateDais(ServerLevel level, int floor, BlockState dais) {
        fill(level, -4, floor, -2, 4, floor, 2, dais);
        BlockPos gateBase = new BlockPos(0, floor + 1, 0);
        PlanetSites.placeGate(level, gateBase, Direction.SOUTH);
        level.setBlock(new BlockPos(4, floor + 1, 3), dev.sgcommand.registry.ModBlocks.DHD.get().defaultBlockState(), Block.UPDATE_ALL);
        return gateBase;
    }

    static void chest(ServerLevel level, BlockPos pos, Direction facing, ResourceKey<LootTable> table) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(table, level.getRandom().nextLong());
        }
    }

    /** An A-frame tent, 5 long (north to south), open at both ends. */
    static void tent(ServerLevel level, int x, int floor, int z, BlockState cloth) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dz = -2; dz <= 2; dz++) {
            for (int h = 0; h < 3; h++) {
                int half = 2 - h;
                level.setBlock(p.set(x - half, floor + 1 + h, z + dz), cloth, FLAGS);
                level.setBlock(p.set(x + half, floor + 1 + h, z + dz), cloth, FLAGS);
            }
        }
    }

    /**
     * Spawns a persistent mob standing at (x, y, z), facing {@code yaw}. If {@code y} is null the
     * mob is put on the surface.
     */
    @Nullable
    static <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, double x, @Nullable Integer y, double z, float yaw) {
        T mob = type.create(level);
        if (mob == null) {
            return null;
        }
        int yy = y != null ? y : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        mob.moveTo(x, yy, z, yaw, 0.0f);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }

    /** Spawns {@code count} mobs in a ring of the given radius around {@code centre}, on the surface. */
    static void ring(ServerLevel level, EntityType<? extends Mob> type, BlockPos centre, int count, double radius) {
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2 * i) / count + level.getRandom().nextDouble() * 0.5;
            double x = centre.getX() + 0.5 + Math.cos(angle) * radius;
            double z = centre.getZ() + 0.5 + Math.sin(angle) * radius;
            spawn(level, type, x, null, z, 180.0f);
        }
    }

    /**
     * True (and the wave timer is reset) if a new wave should come: fewer than {@code min} matching
     * entities near {@code centre} and at least {@code cooldown} ticks since the last wave.
     */
    /** A config value in minutes, as ticks. */
    static long minutes(java.util.function.Supplier<Integer> config) {
        return 20L * 60 * config.get();
    }

    static boolean waveDue(ServerLevel level, String planetId, BlockPos centre, double radius, int min,
                           Predicate<Entity> counts, long cooldown) {
        long now = level.getGameTime();
        Long last = LAST_WAVE.get(planetId);
        if (last != null && now - last < cooldown) {
            return false;
        }
        int present = level.getEntities((Entity) null, new AABB(centre).inflate(radius), counts).size();
        if (present >= min) {
            return false;
        }
        LAST_WAVE.put(planetId, now);
        return true;
    }

    /** Starts the wave timer (called when a site is first built, since it comes with its garrison). */
    static void markWave(ServerLevel level, String planetId) {
        LAST_WAVE.put(planetId, level.getGameTime());
    }
}
