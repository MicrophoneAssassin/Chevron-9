package dev.sgcommand.gate;

import dev.sgcommand.SGCommand;
import dev.sgcommand.entity.JaffaEntity;
import dev.sgcommand.registry.ModBlocks;
import dev.sgcommand.registry.ModEntities;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.phys.AABB;

/**
 * P3X-118, the first off-world mission: a clearing with the gate on a stone dais and a Jaffa camp
 * a short walk south of it. A squad of Jaffa holds the camp, and another one turns up when a
 * traveller arrives after the camp has been cleared.
 */
public final class TrainingCamp {
    /** Camp centre, relative to the gate base. The gate faces south, toward the camp. */
    private static final int CAMP_X = 2;
    private static final int CAMP_Z = 18;
    private static final int SQUAD_SIZE = 3;
    /** Jaffa within this many blocks of the camp count as the garrison. */
    private static final double GARRISON_RADIUS = 40.0;
    /** Minimum time between reinforcement squads. */
    private static final long SQUAD_COOLDOWN_TICKS = 20 * 60 * 3;
    private static final ResourceKey<LootTable> CAMP_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, SGCommand.id("chests/jaffa_camp"));

    private static long lastSquadTick = Long.MIN_VALUE / 2;

    private TrainingCamp() {}

    /** Builds the clearing, gate dais, DHD and camp near (0, 0). Returns the gate base position. */
    static BlockPos build(ServerLevel level) {
        for (int x = -32; x <= 32; x += 16) {
            for (int z = -16; z <= 48; z += 16) {
                level.getChunk(x >> 4, z >> 4);
            }
        }
        int floor = floorHeight(level);
        int flags = Block.UPDATE_CLIENTS;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState path = Blocks.DIRT_PATH.defaultBlockState();
        BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        // Clearing: flat ground from just behind the gate to past the camp.
        for (int x = -16; x <= 18; x++) {
            for (int z = -7; z <= 28; z++) {
                for (int y = floor + 1; y <= floor + 24; y++) {
                    if (!level.getBlockState(p.set(x, y, z)).isAir()) {
                        level.setBlock(p, air, flags);
                    }
                }
                boolean onPath = Math.abs(x - CAMP_X / 2) <= 1 && z >= 2 && z <= CAMP_Z - 3;
                level.setBlock(p.set(x, floor, z), onPath ? path : grass, flags);
                for (int y = floor - 1; y > floor - 30 && y > level.getMinBuildHeight(); y--) {
                    BlockState s = level.getBlockState(p.set(x, y, z));
                    if (!s.canBeReplaced() && s.getFluidState().isEmpty()) {
                        break;
                    }
                    level.setBlock(p, dirt, flags);
                }
            }
        }

        // Stone dais under the gate and in front of it.
        for (int x = -4; x <= 4; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setBlock(p.set(x, floor, z), bricks, flags);
            }
        }
        BlockPos gateBase = new BlockPos(0, floor + 1, 0);
        PlanetSites.placeGate(level, gateBase, Direction.SOUTH);
        level.setBlock(new BlockPos(4, floor + 1, 3), ModBlocks.DHD.get().defaultBlockState(), Block.UPDATE_ALL);

        // The camp: a fire, two tents, supplies.
        int cx = CAMP_X;
        int cz = CAMP_Z;
        level.setBlock(p.set(cx, floor, cz), Blocks.COBBLESTONE.defaultBlockState(), flags);
        level.setBlock(p.set(cx, floor + 1, cz), Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_ALL);
        for (int[] o : new int[][] {{-2, 0}, {2, 0}, {0, -2}, {0, 2}}) {
            level.setBlock(p.set(cx + o[0], floor + 1, cz + o[1]), Blocks.OAK_LOG.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, o[0] == 0 ? Direction.Axis.X : Direction.Axis.Z), flags);
        }
        tent(level, cx - 7, floor, cz, Blocks.BROWN_WOOL.defaultBlockState());
        tent(level, cx + 7, floor, cz, Blocks.BROWN_WOOL.defaultBlockState());
        tent(level, cx, floor, cz + 7, Blocks.ORANGE_WOOL.defaultBlockState());

        BlockPos chestPos = new BlockPos(cx, floor + 1, cz + 8);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(CAMP_LOOT, level.getRandom().nextLong());
        }
        level.setBlock(p.set(cx - 4, floor + 1, cz - 4), Blocks.BARREL.defaultBlockState(), flags);
        level.setBlock(p.set(cx + 4, floor + 1, cz - 4), Blocks.HAY_BLOCK.defaultBlockState(), flags);
        for (int[] o : new int[][] {{-5, -5}, {5, -5}, {-5, 5}, {5, 5}}) {
            level.setBlock(p.set(cx + o[0], floor + 1, cz + o[1]), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(p.set(cx + o[0], floor + 2, cz + o[1]), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_ALL);
        }

        spawnSquad(level, gateBase, SQUAD_SIZE);
        lastSquadTick = level.getGameTime();
        return gateBase;
    }

    /** An A-frame tent, 5 long (north to south), open at both ends. */
    private static void tent(ServerLevel level, int x, int floor, int z, BlockState cloth) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dz = -2; dz <= 2; dz++) {
            for (int h = 0; h < 3; h++) {
                int half = 2 - h;
                level.setBlock(p.set(x - half, floor + 1 + h, z + dz), cloth, Block.UPDATE_CLIENTS);
                level.setBlock(p.set(x + half, floor + 1 + h, z + dz), cloth, Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * Called when a player steps out of the gate on P3X-118. If the camp has been cleared and the
     * last squad came a while ago, a new squad arrives at the camp.
     */
    public static void onArrive(ServerLevel level, ServerPlayer player) {
        BlockPos gate = GateNetwork.get(level.getServer()).planetSite(Planet.TRAINING.id());
        if (gate == null) {
            return;
        }
        BlockPos camp = gate.offset(CAMP_X, 0, CAMP_Z);
        List<JaffaEntity> garrison = level.getEntitiesOfClass(JaffaEntity.class, new AABB(camp).inflate(GARRISON_RADIUS));
        if (garrison.size() >= 2 || level.getGameTime() - lastSquadTick < SQUAD_COOLDOWN_TICKS) {
            return;
        }
        spawnSquad(level, gate, SQUAD_SIZE);
        lastSquadTick = level.getGameTime();
        player.displayClientMessage(Component.translatable("sgcommand.message.jaffa_patrol").withStyle(ChatFormatting.GOLD), true);
    }

    private static void spawnSquad(ServerLevel level, BlockPos gate, int count) {
        BlockPos camp = gate.offset(CAMP_X, 0, CAMP_Z);
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2 * i) / count + level.getRandom().nextDouble() * 0.5;
            int x = camp.getX() + (int) Math.round(Math.cos(angle) * 4);
            int z = camp.getZ() + (int) Math.round(Math.sin(angle) * 4);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            JaffaEntity jaffa = ModEntities.JAFFA.get().create(level);
            if (jaffa == null) {
                continue;
            }
            // Face the gate.
            jaffa.moveTo(x + 0.5, y, z + 0.5, 180.0f, 0.0f);
            jaffa.finalizeSpawn(level, level.getCurrentDifficultyAt(jaffa.blockPosition()), MobSpawnType.EVENT, null);
            jaffa.setPersistenceRequired();
            level.addFreshEntity(jaffa);
        }
    }

    private static int floorHeight(ServerLevel level) {
        int[][] samples = {{0, 0}, {-12, -6}, {12, -6}, {-12, 24}, {12, 24}, {0, 18}};
        int sum = 0;
        for (int[] s : samples) {
            sum += level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s[0], s[1]) - 1;
        }
        // Never sink the clearing below sea level.
        return Math.max(level.getSeaLevel(), sum / samples.length);
    }
}
