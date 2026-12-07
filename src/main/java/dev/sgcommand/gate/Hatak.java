package dev.sgcommand.gate;

import dev.sgcommand.entity.GoauldEntity;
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
 * Netu: a ha'tak mothership has set down a short walk south of the gate. A dark hull with the
 * golden pyramid on top; inside the pyramid is the throne room where the Goa'uld waits with his
 * treasure. Serpent Guards hold the door and Jaffa patrol the landing field.
 */
final class Hatak {
    /** Ship centre, relative to the gate base. */
    private static final int HZ = 46;
    private static final int HULL_RX = 24;
    private static final int HULL_RZ = 20;
    private static final int PYRAMID_HALF = 13;
    /** Boss respawn: no sooner than this after the last one. */
    private static final long BOSS_COOLDOWN = 20L * 60 * 20;

    private Hatak() {}

    static BlockPos build(ServerLevel level) {
        SiteKit.loadArea(level, -32, -16, 32, HZ + HULL_RZ + 8);
        int floor = SiteKit.floorHeight(level, new int[][] {{0, 0}, {-16, -6}, {16, -6}, {-20, HZ}, {20, HZ}, {0, HZ + 16}, {0, HZ}});
        BlockState ground = Blocks.BLACKSTONE.defaultBlockState();
        SiteKit.flatten(level, -30, -8, 30, HZ + HULL_RZ + 4, floor, 30, ground, Blocks.BASALT.defaultBlockState());
        BlockPos gate = SiteKit.gateDais(level, floor, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());

        // Landing road from the gate to the ship.
        SiteKit.fill(level, -1, floor, 3, 1, floor, HZ - HULL_RZ, Blocks.POLISHED_BLACKSTONE.defaultBlockState());

        // Hull: a low, wide ellipse of dark plating with a lit rim.
        int top = floor + 2;
        BlockState plating = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState rim = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        for (int dx = -HULL_RX; dx <= HULL_RX; dx++) {
            for (int dz = -HULL_RZ; dz <= HULL_RZ; dz++) {
                double e = (dx * dx) / (double) (HULL_RX * HULL_RX) + (dz * dz) / (double) (HULL_RZ * HULL_RZ);
                if (e > 1.0) {
                    continue;
                }
                boolean edge = e > 0.86;
                SiteKit.fill(level, dx, floor + 1, HZ + dz, dx, top, HZ + dz, edge ? rim : plating);
                if (edge && Math.floorMod(dx + dz, 5) == 0) {
                    level.setBlock(new BlockPos(dx, top, HZ + dz), Blocks.SHROOMLIGHT.defaultBlockState(), SiteKit.FLAGS);
                }
            }
        }
        // Steps up onto the hull at the bow.
        BlockState step = Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        int bow = HZ - HULL_RZ;
        SiteKit.fill(level, -1, floor + 1, bow - 2, 1, floor + 1, bow - 2, step);
        SiteKit.fill(level, -1, floor + 1, bow - 1, 1, floor + 1, bow - 1, rim);
        SiteKit.fill(level, -1, floor + 2, bow - 1, 1, floor + 2, bow - 1, step);
        SiteKit.fill(level, -1, floor + 1, bow, 1, top, bow, rim);

        // The pyramid: stepped golden sandstone shell, hollow inside, gold capstone.
        int base = top + 1;
        BlockState shell = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        BlockState band = Blocks.CUT_SANDSTONE.defaultBlockState();
        for (int k = 0; k <= PYRAMID_HALF; k++) {
            int h = PYRAMID_HALF - k;
            BlockState block = h == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : (k % 4 == 3 ? band : shell);
            for (int dx = -h; dx <= h; dx++) {
                for (int dz = -h; dz <= h; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == h) {
                        level.setBlock(new BlockPos(dx, base + k, HZ + dz), block, SiteKit.FLAGS);
                    }
                }
            }
        }
        // Throne room floor and the doorway in the north face.
        SiteKit.fill(level, -PYRAMID_HALF + 1, top, HZ - PYRAMID_HALF + 1, PYRAMID_HALF - 1, top, HZ + PYRAMID_HALF - 1,
                Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        for (int k = 0; k <= 2; k++) {
            SiteKit.fill(level, -1, base + k, HZ - PYRAMID_HALF + k, 1, base + k, HZ - PYRAMID_HALF + k, Blocks.AIR.defaultBlockState());
        }
        // Carpet aisle, lights, throne and treasure.
        SiteKit.fill(level, 0, top, HZ - PYRAMID_HALF + 1, 0, top, HZ + 7, Blocks.GILDED_BLACKSTONE.defaultBlockState());
        for (int dz = -8; dz <= 8; dz += 4) {
            level.setBlock(new BlockPos(-5, top, HZ + dz), Blocks.SHROOMLIGHT.defaultBlockState(), SiteKit.FLAGS);
            level.setBlock(new BlockPos(5, top, HZ + dz), Blocks.SHROOMLIGHT.defaultBlockState(), SiteKit.FLAGS);
        }
        SiteKit.fill(level, -2, base, HZ + 8, 2, base, HZ + 10, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        level.setBlock(new BlockPos(0, base + 1, HZ + 9),
                Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH), SiteKit.FLAGS);
        level.setBlock(new BlockPos(0, base + 2, HZ + 10), Blocks.GOLD_BLOCK.defaultBlockState(), SiteKit.FLAGS);
        level.setBlock(new BlockPos(-1, base + 1, HZ + 10), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), SiteKit.FLAGS);
        level.setBlock(new BlockPos(1, base + 1, HZ + 10), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), SiteKit.FLAGS);
        for (int x : new int[] {-3, 3}) {
            level.setBlock(new BlockPos(x, base + 1, HZ + 8), Blocks.SOUL_CAMPFIRE.defaultBlockState(), Block.UPDATE_ALL);
        }
        SiteKit.chest(level, new BlockPos(-6, base, HZ + 9), Direction.EAST, SiteKit.loot("chests/hatak_treasury"));
        SiteKit.chest(level, new BlockPos(6, base, HZ + 9), Direction.WEST, SiteKit.loot("chests/hatak_treasury"));

        spawnBoss(level, base);
        SiteKit.ring(level, ModEntities.JAFFA.get(), new BlockPos(0, floor, 16), 3, 5.0);
        SiteKit.markWave(level, Planet.NETU.id());
        return gate;
    }

    private static void spawnBoss(ServerLevel level, int base) {
        SiteKit.spawn(level, ModEntities.GOAULD.get(), 0.5, base, HZ + 4.5, 180.0f);
        SiteKit.spawn(level, ModEntities.SERPENT_GUARD.get(), -2.5, base, HZ - PYRAMID_HALF - 2.5, 180.0f);
        SiteKit.spawn(level, ModEntities.SERPENT_GUARD.get(), 3.5, base, HZ - PYRAMID_HALF - 2.5, 180.0f);
    }

    /** A new Goa'uld takes the throne if travellers return long after the last one fell. */
    static void onArrive(ServerLevel level, ServerPlayer player, BlockPos gate) {
        BlockPos throne = gate.offset(0, 0, HZ);
        if (SiteKit.waveDue(level, Planet.NETU.id(), throne, 64, 1, e -> e instanceof GoauldEntity, BOSS_COOLDOWN)) {
            // Base of the pyramid sits 3 above the ground (two hull layers + floor).
            spawnBoss(level, gate.getY() + 2);
            player.displayClientMessage(Component.translatable("sgcommand.message.goauld_returned").withStyle(ChatFormatting.GOLD), true);
        }
    }
}
