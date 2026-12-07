package dev.sgcommand.gate;

import dev.sgcommand.SGConfig;
import dev.sgcommand.entity.UnasEntity;
import dev.sgcommand.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * P3X-421, the ice world: the gate stands on a stone dais in the snow, with a campfire to warm up
 * by. East of it a stairwell leads down to a buried Ancient outpost: a copper-and-quartz chamber
 * with a chest holding the Ancient data crystal. Unas roam the surface and lair in the outpost.
 */
final class IceOutpost {
    /** Stairwell columns (x), and where it starts (z). */
    private static final int SX0 = 10;
    private static final int SX1 = 11;
    private static final int SZ = 4;
    private static final int STEPS = 17;
    /** Chamber shell, relative to the gate base (y relative to the floor). */
    private static final int CX0 = 4;
    private static final int CX1 = 18;
    private static final int CZ0 = SZ + STEPS;
    private static final int CZ1 = CZ0 + 14;

    private IceOutpost() {}

    static BlockPos build(ServerLevel level) {
        SiteKit.loadArea(level, -24, -16, 32, 48);
        int floor = SiteKit.floorHeight(level, new int[][] {{0, 0}, {-10, -6}, {14, -6}, {-10, 10}, {14, 10}, {11, 4}});
        BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        SiteKit.flatten(level, -12, -8, 16, 12, floor, 24, snow, Blocks.PACKED_ICE.defaultBlockState());
        BlockPos gate = SiteKit.gateDais(level, floor, stone);
        // A fire by the gate: the one warm spot on the planet.
        level.setBlock(new BlockPos(-4, floor + 1, 3), Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_ALL);

        int cy0 = floor - STEPS;
        int cy1 = floor - STEPS + 5;
        // The outpost chamber: copper walls, quartz floor, lights in the ceiling.
        SiteKit.room(level, CX0, cy0, CZ0, CX1, cy1, CZ1, Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState());
        SiteKit.fill(level, CX0 + 1, cy0, CZ0 + 1, CX1 - 1, cy0, CZ1 - 1, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        for (int x = CX0 + 3; x < CX1; x += 4) {
            for (int z = CZ0 + 3; z < CZ1; z += 4) {
                level.setBlock(new BlockPos(x, cy1, z), Blocks.SEA_LANTERN.defaultBlockState(), SiteKit.FLAGS);
            }
        }
        for (int z = CZ0 + 2; z < CZ1 - 1; z += 3) {
            for (int y = cy0 + 2; y <= cy0 + 3; y++) {
                level.setBlock(new BlockPos(CX0, y, z), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), SiteKit.FLAGS);
                level.setBlock(new BlockPos(CX1, y, z), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), SiteKit.FLAGS);
            }
        }
        // The console in the middle and the chest at the back.
        int mx = (CX0 + CX1) / 2;
        int mz = (CZ0 + CZ1) / 2;
        level.setBlock(new BlockPos(mx, cy0 + 1, mz), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(), SiteKit.FLAGS);
        level.setBlock(new BlockPos(mx, cy0 + 2, mz), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), SiteKit.FLAGS);
        level.setBlock(new BlockPos(mx - 1, cy0 + 1, mz), Blocks.QUARTZ_PILLAR.defaultBlockState(), SiteKit.FLAGS);
        level.setBlock(new BlockPos(mx + 1, cy0 + 1, mz), Blocks.QUARTZ_PILLAR.defaultBlockState(), SiteKit.FLAGS);
        SiteKit.chest(level, new BlockPos(mx, cy0 + 1, CZ1 - 1), Direction.NORTH, SiteKit.loot("chests/ancient_outpost"));

        // Stairwell from the surface down to the chamber door, lined with stone bricks.
        BlockState stair = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int k = 0; k <= STEPS; k++) {
            int y = floor - k;
            int z = SZ + k;
            for (int yy = y - 1; yy <= Math.min(floor, y + 5); yy++) {
                level.setBlock(new BlockPos(SX0 - 1, yy, z), stone, SiteKit.FLAGS);
                level.setBlock(new BlockPos(SX1 + 1, yy, z), stone, SiteKit.FLAGS);
            }
            for (int x = SX0; x <= SX1; x++) {
                level.setBlock(new BlockPos(x, y - 1, z), stone, SiteKit.FLAGS);
                level.setBlock(new BlockPos(x, y, z), k == STEPS ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : stair, SiteKit.FLAGS);
                for (int yy = y + 1; yy <= y + 4; yy++) {
                    level.setBlock(new BlockPos(x, yy, z), air, SiteKit.FLAGS);
                }
                if (y + 5 <= floor) {
                    level.setBlock(new BlockPos(x, y + 5, z), stone, SiteKit.FLAGS);
                }
            }
        }
        // A rim and lanterns around the top of the stairwell.
        for (int[] o : new int[][] {{SX0 - 1, SZ - 1}, {SX1 + 1, SZ - 1}}) {
            level.setBlock(new BlockPos(o[0], floor + 1, o[1]), Blocks.STONE_BRICK_WALL.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(new BlockPos(o[0], floor + 2, o[1]), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_ALL);
        }

        SiteKit.spawn(level, ModEntities.UNAS.get(), mx - 3.5, cy0 + 1, mz - 2.5, 0.0f);
        SiteKit.spawn(level, ModEntities.UNAS.get(), mx + 3.5, cy0 + 1, mz + 2.5, 0.0f);
        surfaceUnas(level, floor);
        SiteKit.markWave(level, Planet.ICE.id());
        return gate;
    }

    private static void surfaceUnas(ServerLevel level, int floor) {
        SiteKit.ring(level, ModEntities.UNAS.get(), new BlockPos(-2, floor, 22), 2, 6.0);
    }

    /** Unas come back to the gate area if travellers return after a while. */
    static void onArrive(ServerLevel level, ServerPlayer player, BlockPos gate) {
        if (SiteKit.waveDue(level, Planet.ICE.id(), gate, 48, 2, e -> e instanceof UnasEntity, SiteKit.minutes(SGConfig.GARRISON_RETURN_MINUTES))) {
            surfaceUnas(level, gate.getY() - 1);
            player.displayClientMessage(Component.translatable("sgcommand.message.unas_nearby").withStyle(ChatFormatting.GOLD), true);
        }
    }
}
