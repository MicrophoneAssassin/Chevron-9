package dev.sgcommand.gate;

import dev.sgcommand.SGConfig;
import dev.sgcommand.entity.JaffaEntity;
import dev.sgcommand.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Chulak: the gate on a stone plaza in the forest, a road south to an open-sided temple of Apophis,
 * and a Jaffa garrison with Serpent Guards camped around it. The altar chest holds a Goa'uld tablet.
 */
final class ChulakTemple {
    /** Temple footprint, relative to the gate base. */
    private static final int TX0 = -8;
    private static final int TX1 = 8;
    private static final int TZ0 = 22;
    private static final int TZ1 = 40;
    private static final BlockPos CENTRE = new BlockPos(0, 0, 31);

    private ChulakTemple() {}

    static BlockPos build(ServerLevel level) {
        SiteKit.loadArea(level, -32, -16, 32, 56);
        int floor = SiteKit.floorHeight(level, new int[][] {{0, 0}, {-14, -6}, {14, -6}, {-14, 40}, {14, 40}, {0, 31}});
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState smooth = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState pillar = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();

        SiteKit.flatten(level, -20, -8, 20, 46, floor, 26, grass, dirt);
        BlockPos gate = SiteKit.gateDais(level, floor, stone);

        // Road from the gate to the temple steps.
        SiteKit.fill(level, -1, floor, 3, 1, floor, TZ0 - 1, Blocks.GRAVEL.defaultBlockState());
        SiteKit.fill(level, -1, floor - 1, 3, 1, floor - 1, TZ0 - 1, stone);

        // Temple: raised floor, pillars on the edge, a flat roof, gold trim and an altar at the back.
        SiteKit.fill(level, TX0, floor, TZ0, TX1, floor + 1, TZ1, stone);
        SiteKit.fill(level, TX0 + 1, floor + 1, TZ0 + 1, TX1 - 1, floor + 1, TZ1 - 1, smooth);
        BlockState step = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        SiteKit.fill(level, -2, floor + 1, TZ0, 2, floor + 1, TZ0, step);
        int roof = floor + 8;
        for (int x = TX0; x <= TX1; x += 4) {
            for (int z : new int[] {TZ0, TZ0 + 6, TZ0 + 12, TZ1}) {
                // Keep the entrance and the aisle to the altar clear.
                if (Math.abs(x) <= 2 && z != TZ1) {
                    continue;
                }
                SiteKit.fill(level, x, floor + 2, z, x, roof - 1, z, pillar);
            }
        }
        for (int z = TZ0; z <= TZ1; z += 6) {
            SiteKit.fill(level, TX0, floor + 2, z, TX0, roof - 1, z, pillar);
            SiteKit.fill(level, TX1, floor + 2, z, TX1, roof - 1, z, pillar);
        }
        SiteKit.fill(level, TX0, roof, TZ0, TX1, roof, TZ1, stone);
        BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        SiteKit.fill(level, TX0 + 2, roof + 1, TZ0 + 2, TX1 - 2, roof + 1, TZ1 - 2, slab);
        BlockState trim = Blocks.HONEYCOMB_BLOCK.defaultBlockState();
        for (int x = TX0; x <= TX1; x += 2) {
            level.setBlock(new BlockPos(x, roof, TZ0), trim, SiteKit.FLAGS);
        }

        // Altar: a gold-trimmed dais at the back with the chest on it, braziers either side.
        SiteKit.fill(level, -3, floor + 2, TZ1 - 4, 3, floor + 2, TZ1 - 2, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        level.setBlock(new BlockPos(-3, floor + 3, TZ1 - 3), Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(3, floor + 3, TZ1 - 3), Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(new BlockPos(0, floor + 3, TZ1 - 2), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), SiteKit.FLAGS);
        level.setBlock(new BlockPos(0, floor + 4, TZ1 - 2), gold, SiteKit.FLAGS);
        SiteKit.chest(level, new BlockPos(0, floor + 3, TZ1 - 4), Direction.NORTH, SiteKit.loot("chests/chulak_temple"));
        for (int x : new int[] {TX0 + 2, TX1 - 2}) {
            for (int z = TZ0 + 3; z < TZ1 - 4; z += 6) {
                level.setBlock(new BlockPos(x, floor + 2, z), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_ALL);
            }
        }

        // Jaffa tents either side of the road.
        SiteKit.tent(level, -12, floor, 10, Blocks.BROWN_WOOL.defaultBlockState());
        SiteKit.tent(level, 12, floor, 10, Blocks.BROWN_WOOL.defaultBlockState());
        SiteKit.tent(level, -14, floor, 30, Blocks.RED_WOOL.defaultBlockState());
        SiteKit.tent(level, 14, floor, 30, Blocks.RED_WOOL.defaultBlockState());
        level.setBlock(new BlockPos(-6, floor + 1, 10), Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_ALL);
        SiteKit.chest(level, new BlockPos(-12, floor + 1, 14), Direction.NORTH, SiteKit.loot("chests/jaffa_camp"));

        garrison(level, floor);
        SiteKit.markWave(level, Planet.CHULAK.id());
        return gate;
    }

    private static void garrison(ServerLevel level, int floor) {
        SiteKit.ring(level, ModEntities.JAFFA.get(), new BlockPos(0, floor, 12), 4, 6.0);
        SiteKit.spawn(level, ModEntities.SERPENT_GUARD.get(), -2.5, floor + 2, TZ0 + 3.5, 180.0f);
        SiteKit.spawn(level, ModEntities.SERPENT_GUARD.get(), 3.5, floor + 2, TZ0 + 3.5, 180.0f);
    }

    /** A fresh garrison marches in when travellers return to a cleared Chulak. */
    static void onArrive(ServerLevel level, ServerPlayer player, BlockPos gate) {
        BlockPos centre = gate.offset(0, 0, CENTRE.getZ() - 12);
        if (SiteKit.waveDue(level, Planet.CHULAK.id(), centre, 48, 3, e -> e instanceof JaffaEntity, SiteKit.minutes(SGConfig.GARRISON_RETURN_MINUTES))) {
            garrison(level, gate.getY() - 1);
            player.displayClientMessage(Component.translatable("sgcommand.message.jaffa_patrol").withStyle(ChatFormatting.GOLD), true);
        }
    }
}
