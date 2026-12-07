package dev.sgcommand.gate;

import dev.sgcommand.SGCommand;
import dev.sgcommand.block.StargateBlock;
import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.registry.ModBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Builds the gate site on a planet the first time it is dialed, and repairs the gate if it was
 * broken since. Sites are placed near (0, 0) of the planet's dimension.
 */
public final class PlanetSites {
    /** Number of stepped layers in the pyramid (the top one is the gold capstone). */
    public static final int PYRAMID_LAYERS = Pyramid.LAYERS;

    private PlanetSites() {}

    /** Makes sure the planet has a registered gate, building its site if needed. Returns null if it can't. */
    @Nullable
    public static GateNetwork.Entry ensureGate(MinecraftServer server, Planet planet) {
        ServerLevel level = server.getLevel(planet.dimension());
        if (level == null) {
            SGCommand.LOGGER.warn("Planet {} has no dimension {}", planet.id(), planet.dimension().location());
            return null;
        }
        GateNetwork net = GateNetwork.get(server);
        BlockPos base = net.planetSite(planet.id());
        boolean fresh = base == null;
        if (fresh) {
            base = switch (planet.site()) {
                case PYRAMID -> Pyramid.build(level, BlockPos.ZERO);
                case SGC -> SgcBase.build(level);
                case CAMP -> TrainingCamp.build(level);
                case TEMPLE -> ChulakTemple.build(level);
                case OUTPOST -> IceOutpost.build(level);
                case HATAK -> Hatak.build(level);
            };
            net.setPlanetSite(planet.id(), base);
            SGCommand.LOGGER.info("Built the {} gate site at {}", planet.id(), base.toShortString());
        }
        level.getChunkAt(base);
        if (!level.getBlockState(base).is(ModBlocks.STARGATE.get())) {
            placeGate(level, base, Direction.SOUTH);
        }
        if (level.getBlockEntity(base) instanceof StargateBlockEntity gate) {
            gate.assignAddress(level, planet.address());
            if (fresh && planet.site() == Planet.SiteType.SGC) {
                gate.installIris();
            }
            return net.lookup(planet.address());
        }
        return null;
    }

    /**
     * Called after a player steps out of a gate onto a planet. The world learns the planet's address
     * (if they typed it by hand), and the site may send fresh enemies.
     */
    public static void onArrive(ServerLevel level, ServerPlayer player) {
        Planet planet = Planet.byDimension(level.dimension());
        if (planet == null) {
            return;
        }
        KnownAddresses.learnAndAnnounce(level.getServer(), planet, player.getDisplayName(), "sgcommand.message.address_visited");
        BlockPos gate = GateNetwork.get(level.getServer()).planetSite(planet.id());
        if (gate == null) {
            return;
        }
        switch (planet.site()) {
            case CAMP -> TrainingCamp.onArrive(level, player);
            case TEMPLE -> ChulakTemple.onArrive(level, player, gate);
            case OUTPOST -> IceOutpost.onArrive(level, player, gate);
            case HATAK -> Hatak.onArrive(level, player, gate);
            default -> {}
        }
    }

    static void placeGate(ServerLevel level, BlockPos base, Direction facing) {
        // Clear the ring area first so the frame can be placed.
        for (int[] c : GateShape.RING) {
            BlockPos p = GateShape.cellPos(base, facing, c[0], c[1]);
            if (!level.getBlockState(p).canBeReplaced()) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        level.setBlock(base, ModBlocks.STARGATE.get().defaultBlockState().setValue(StargateBlock.FACING, facing), Block.UPDATE_ALL);
    }

    /** A stepped sandstone pyramid with the gate room inside, entrance on the south face. */
    static final class Pyramid {
        static final int HALF = 19;
        static final int LAYERS = HALF + 1;

        static BlockPos build(ServerLevel level, BlockPos near) {
            int cx = near.getX();
            int cz = near.getZ();
            for (int x = cx - HALF - 8; x <= cx + HALF + 8; x += 16) {
                for (int z = cz - HALF - 8; z <= cz + HALF + 8; z += 16) {
                    level.getChunk(x >> 4, z >> 4);
                }
            }
            int floor = floorHeight(level, cx, cz);
            int flags = Block.UPDATE_CLIENTS;
            BlockState air = Blocks.AIR.defaultBlockState();
            BlockState smooth = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
            BlockState cut = Blocks.CUT_SANDSTONE.defaultBlockState();
            BlockState sandstone = Blocks.SANDSTONE.defaultBlockState();
            BlockState chiseled = Blocks.CHISELED_SANDSTONE.defaultBlockState();

            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

            // Clear everything above the floor (hills, cacti) so the pyramid stands free.
            for (int dx = -HALF - 1; dx <= HALF + 1; dx++) {
                for (int dz = -HALF - 1; dz <= HALF + 1; dz++) {
                    for (int y = floor + 1; y <= floor + LAYERS + 24; y++) {
                        p.set(cx + dx, y, cz + dz);
                        if (!level.getBlockState(p).isAir()) {
                            level.setBlock(p, air, flags);
                        }
                    }
                }
            }

            // Floor plus a foundation down to solid ground.
            for (int dx = -HALF; dx <= HALF; dx++) {
                for (int dz = -HALF; dz <= HALF; dz++) {
                    boolean line = Math.floorMod(dx, 6) == 0 || Math.floorMod(dz, 6) == 0;
                    level.setBlock(p.set(cx + dx, floor, cz + dz), line ? cut : smooth, flags);
                    for (int y = floor - 1; y > floor - 40 && y > level.getMinBuildHeight(); y--) {
                        p.set(cx + dx, y, cz + dz);
                        BlockState s = level.getBlockState(p);
                        if (!s.canBeReplaced() && s.getFluidState().isEmpty()) {
                            break;
                        }
                        level.setBlock(p, sandstone, flags);
                    }
                }
            }

            // Stepped shell; the top block is gold.
            for (int k = 0; k < LAYERS; k++) {
                int h = HALF - k;
                int y = floor + 1 + k;
                BlockState block = h == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : smooth;
                for (int dx = -h; dx <= h; dx++) {
                    for (int dz = -h; dz <= h; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == h) {
                            level.setBlock(p.set(cx + dx, y, cz + dz), block, flags);
                        }
                    }
                }
            }

            // Entrance tunnel through the south face, and a clear path outside it.
            for (int k = 0; k < 4; k++) {
                int h = HALF - k;
                for (int dx = -1; dx <= 1; dx++) {
                    level.setBlock(p.set(cx + dx, floor + 1 + k, cz + h), air, flags);
                }
            }
            for (int dz = HALF + 1; dz <= HALF + 6; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int y = floor + 1; y <= floor + 4; y++) {
                        level.setBlock(p.set(cx + dx, y, cz + dz), air, flags);
                    }
                    if (level.getBlockState(p.set(cx + dx, floor, cz + dz)).canBeReplaced()) {
                        level.setBlock(p, sandstone, flags);
                    }
                }
            }
            for (int y = floor + 1; y <= floor + 4; y++) {
                level.setBlock(p.set(cx - 2, y, cz + HALF), chiseled, flags);
                level.setBlock(p.set(cx + 2, y, cz + HALF), chiseled, flags);
            }

            // Lantern pedestals.
            for (int[] o : new int[][] {{-8, -8}, {8, -8}, {-8, 8}, {8, 8}, {-8, 0}, {8, 0}}) {
                level.setBlock(p.set(cx + o[0], floor + 1, cz + o[1]), chiseled, flags);
                level.setBlock(p.set(cx + o[0], floor + 2, cz + o[1]), Blocks.LANTERN.defaultBlockState(), flags);
            }

            // The gate, facing the entrance, with steps up to the ring and a DHD to its right.
            BlockPos gateBase = new BlockPos(cx, floor + 1, cz - 5);
            placeGate(level, gateBase, Direction.SOUTH);
            BlockState step = Blocks.SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
            for (int dx = -1; dx <= 1; dx++) {
                level.setBlock(gateBase.offset(dx, 0, 1), step, Block.UPDATE_ALL);
            }
            level.setBlock(new BlockPos(cx + 5, floor + 1, cz - 1), ModBlocks.DHD.get().defaultBlockState(), Block.UPDATE_ALL);
            // An offering chest by the gate holds the cartouche with Chulak's address.
            SiteKit.chest(level, new BlockPos(cx - 5, floor + 1, cz - 1), Direction.EAST, SiteKit.loot("chests/abydos_pyramid"));
            return gateBase;
        }

        /** Average surface height over the footprint (centre + corners), so it sits on the terrain. */
        private static int floorHeight(ServerLevel level, int cx, int cz) {
            int[][] samples = {{0, 0}, {-HALF, -HALF}, {HALF, -HALF}, {-HALF, HALF}, {HALF, HALF}, {0, HALF}, {0, -HALF}};
            int sum = 0;
            for (int[] s : samples) {
                sum += level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx + s[0], cz + s[1]) - 1;
            }
            return Math.max(level.getMinBuildHeight() + 10, sum / samples.length);
        }
    }
}
