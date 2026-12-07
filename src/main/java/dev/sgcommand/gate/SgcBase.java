package dev.sgcommand.gate;

import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.registry.ModBlocks;
import dev.sgcommand.registry.ModItems;
import dev.sgcommand.research.ResearchLabBlock;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Stargate Command: a base carved into the solid rock of the SGC dimension (a flat world that is
 * stone up to y=194). Built in code the first time anyone needs it, through {@link PlanetSites}.
 *
 * <pre>
 * Layout (top view, north is up; floor at y=64):
 *
 *            [ Infirmary ]   [ Armory ]
 *  [Gate room]==== corridor ======================[Elevator]
 *     |  ^gate    | spur  [ Quarters ]   [ Research lab ]
 *  [Control room]-+  (stairs up to the control room)
 * </pre>
 *
 * The gate faces south at the north end of the gate room. The control room sits above floor level
 * behind a window on the south wall, with the DHD and the iris control facing the gate.
 */
public final class SgcBase {
    public static final int FLOOR = 64;
    /** Gate controller (bottom-centre of the ring). */
    public static final BlockPos GATE = new BlockPos(0, FLOOR + 1, -8);
    public static final BlockPos DHD = new BlockPos(0, FLOOR + 6, 8);
    public static final BlockPos IRIS_CONTROL = new BlockPos(2, FLOOR + 6, 8);
    public static final BlockPos ELEVATOR = new BlockPos(45, FLOOR + 2, 0);
    /** Where new players and players without a bed appear: the corridor outside the quarters. */
    public static final Vec3 SPAWN = new Vec3(21.5, FLOOR + 1, 0.5);
    /** Where the surface elevator drops you off, facing down the corridor. */
    public static final Vec3 ELEVATOR_ARRIVAL = new Vec3(43.5, FLOOR + 1, 0.5);
    public static final float SPAWN_YAW = 90.0f; // facing west, toward the gate room

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState CONCRETE = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final BlockState LIGHT_CONCRETE = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final BlockState WHITE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState IRON = Blocks.IRON_BLOCK.defaultBlockState();
    private static final BlockState LAMP = Blocks.SEA_LANTERN.defaultBlockState();
    private static final int FLAGS = Block.UPDATE_CLIENTS;

    private SgcBase() {}

    /** Makes sure the SGC exists (building it if needed) and returns its level, or null if the dimension is missing. */
    @Nullable
    public static ServerLevel ensure(MinecraftServer server) {
        if (PlanetSites.ensureGate(server, Planet.SGC) == null) {
            return null;
        }
        return server.getLevel(Planet.SGC.dimension());
    }

    /** Everything the base can occupy, with a margin. {@link #rebuild} turns this back into rock first. */
    private static final int MIN_X = -12, MAX_X = 50, MIN_Y = FLOOR - 2, MAX_Y = FLOOR + 16, MIN_Z = -13, MAX_Z = 18;

    /**
     * Tears the base down to solid rock and builds it again from the current code, so layout
     * changes show up in an existing world. Anything placed inside the base is lost (container
     * contents drop as items). Players inside are moved to the spawn point afterwards.
     */
    public static void rebuild(ServerLevel level) {
        for (int cx = MIN_X >> 4; cx <= MAX_X >> 4; cx++) {
            for (int cz = MIN_Z >> 4; cz <= MAX_Z >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        if (level.getBlockEntity(GATE) instanceof StargateBlockEntity old) {
            old.removeIrisSilently();
        }
        AABB bounds = new AABB(MIN_X, MIN_Y, MIN_Z, MAX_X + 1, MAX_Y + 1, MAX_Z + 1);
        for (Entity e : level.getEntitiesOfClass(Entity.class, bounds, e -> e instanceof ArmorStand || e instanceof ItemFrame)) {
            e.discard();
        }
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = MIN_X; x <= MAX_X; x++) {
            for (int z = MIN_Z; z <= MAX_Z; z++) {
                for (int y = MIN_Y; y <= MAX_Y; y++) {
                    p.set(x, y, z);
                    if (!level.getBlockState(p).is(Blocks.STONE)) {
                        level.setBlock(p, stone, FLAGS);
                    }
                }
            }
        }
        build(level);
        if (level.getBlockEntity(GATE) instanceof StargateBlockEntity gate) {
            gate.assignAddress(level, Planet.SGC.address());
            gate.installIris();
        }
        GateNetwork.get(level.getServer()).setPlanetSite(Planet.SGC.id(), GATE);
        AABB area = new AABB(MIN_X, MIN_Y, MIN_Z, MAX_X + 1, MAX_Y + 1, MAX_Z + 1);
        for (ServerPlayer player : level.getPlayers(pl -> pl.getBoundingBox().intersects(area))) {
            player.teleportTo(level, SPAWN.x, SPAWN.y, SPAWN.z, SPAWN_YAW, 0.0f);
        }
    }

    static BlockPos build(ServerLevel level) {
        for (int cx = -2; cx <= 3; cx++) {
            for (int cz = -2; cz <= 1; cz++) {
                level.getChunk(cx, cz);
            }
        }
        Builder b = new Builder(level);
        gateRoom(b);
        controlRoom(b);
        corridors(b);
        rooms(b);
        PlanetSites.placeGate(level, GATE, Direction.SOUTH);
        return GATE;
    }

    // ---------------------------------------------------------------- rooms

    private static void gateRoom(Builder b) {
        // Interior x -8..8, z -9..6, eleven blocks high.
        b.room(-8, -9, 8, 6, FLOOR, 11, CONCRETE, ANDESITE, CONCRETE);
        // Pillars along the side walls, framing the blast door on the east side.
        for (int z : new int[] {-6, -2, 2, 6}) {
            for (int y = FLOOR + 1; y <= FLOOR + 11; y++) {
                b.set(-8, y, z, ANDESITE);
                b.set(8, y, z, ANDESITE);
            }
        }
        // Metal ramp up to the gate, with a step onto the ring.
        for (int x = -2; x <= 2; x++) {
            for (int z = -6; z <= -1; z++) {
                b.set(x, FLOOR, z, IRON);
            }
            b.set(x, FLOOR + 1, -7, Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        }
        // Control room window in the south wall.
        for (int x = -6; x <= 6; x++) {
            for (int y = FLOOR + 6; y <= FLOOR + 9; y++) {
                b.set(x, y, 7, Blocks.GLASS.defaultBlockState());
            }
        }
        // Blast door to the corridor (east wall), with an iron frame.
        for (int y = FLOOR + 1; y <= FLOOR + 4; y++) {
            b.set(9, y, -2, IRON);
            b.set(9, y, 2, IRON);
        }
        for (int z = -1; z <= 1; z++) {
            b.set(9, FLOOR + 4, z, IRON);
            for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
                b.set(9, y, z, AIR);
            }
        }
    }

    private static void controlRoom(Builder b) {
        // Interior x -8..8, z 8..14, floor five blocks above the gate room floor.
        int floor = FLOOR + 5;
        b.room(-8, 8, 8, 14, floor, 5, CONCRETE, ANDESITE, CONCRETE);
        // Consoles along the window, with the DHD in the middle and the iris control beside it.
        for (int x = -6; x <= 6; x += 2) {
            b.set(x, floor + 1, 8, Blocks.DAYLIGHT_DETECTOR.defaultBlockState());
        }
        b.set(DHD, ModBlocks.DHD.get().defaultBlockState());
        b.set(IRIS_CONTROL, ModBlocks.IRIS_CONTROL.get().defaultBlockState());
        // Chairs facing the window.
        for (int x = -4; x <= 4; x += 4) {
            b.set(x, floor + 1, 10, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        }
    }

    private static void corridors(Builder b) {
        // Main corridor running east from the gate room's blast door to the elevator.
        b.room(10, -1, 44, 1, FLOOR, 4, CONCRETE, ANDESITE, LIGHT_CONCRETE);

        // Spur from the corridor up a flight of stairs to the control room. Interior x 11..13, z 2..12.
        for (int z = 2; z <= 13; z++) {
            int base = z <= 2 ? FLOOR : z <= 7 ? FLOOR - 2 + z : FLOOR + 5;
            for (int x = 10; x <= 14; x++) {
                boolean wall = x == 10 || x == 14 || z == 13;
                if (wall) {
                    for (int y = base; y <= base + 5; y++) {
                        b.wall(x, y, z, CONCRETE);
                    }
                    continue;
                }
                if (z == 2) {
                    // Cut through the corridor's south wall.
                    for (int y = FLOOR + 1; y <= FLOOR + 4; y++) {
                        b.set(x, y, z, AIR);
                    }
                    continue;
                }
                b.set(x, base, z, z <= 7
                        ? Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH)
                        : ANDESITE);
                for (int y = base + 1; y <= base + 4; y++) {
                    b.set(x, y, z, AIR);
                }
                b.wall(x, base + 5, z, x == 12 && z == 10 ? LAMP : LIGHT_CONCRETE);
            }
        }
        // Doorway from the spur into the control room's east wall.
        for (int x = 9; x <= 10; x++) {
            for (int z = 10; z <= 12; z++) {
                for (int y = FLOOR + 6; y <= FLOOR + 8; y++) {
                    b.set(x, y, z, AIR);
                }
            }
        }
    }

    private static void rooms(Builder b) {
        // Infirmary (north side): white, with healing beds along the back wall.
        b.room(16, -9, 26, -3, FLOOR, 4, WHITE, Blocks.SMOOTH_QUARTZ.defaultBlockState(), WHITE);
        b.door(21, -2);
        for (int x = 17; x <= 26; x += 3) {
            b.set(x, FLOOR + 1, -9, ModBlocks.INFIRMARY_BED.get().defaultBlockState());
        }
        b.set(16, FLOOR + 1, -3, Blocks.BREWING_STAND.defaultBlockState());
        b.sign(22, FLOOR + 2, -1, Direction.SOUTH, "sgcommand.sign.infirmary", null);

        // Living quarters (south side): bunks and lockers. Sleeping here sets your respawn point.
        b.room(16, 3, 26, 9, FLOOR, 4, CONCRETE, Blocks.SPRUCE_PLANKS.defaultBlockState(), LIGHT_CONCRETE);
        b.door(21, 2);
        for (int x : new int[] {17, 19, 23, 25}) {
            BlockState bed = Blocks.BLUE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
            b.set(x, FLOOR + 1, 8, bed.setValue(BedBlock.PART, BedPart.FOOT));
            b.set(x, FLOOR + 1, 9, bed.setValue(BedBlock.PART, BedPart.HEAD));
        }
        for (int x : new int[] {18, 24}) {
            b.set(x, FLOOR + 1, 9, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
        }
        b.sign(22, FLOOR + 2, 1, Direction.NORTH, "sgcommand.sign.quarters", null);

        armory(b);
        researchWing(b);

        // Surface elevator at the east end of the corridor.
        b.set(ELEVATOR, ModBlocks.SGC_ELEVATOR.get().defaultBlockState());
        b.sign(44, FLOOR + 3, 0, Direction.WEST, "sgcommand.sign.elevator", null);
        // Gate room sign by the blast door.
        b.sign(10, FLOOR + 4, -1, Direction.EAST, "sgcommand.sign.gate_room", null);
    }

    /**
     * Armory (north side, interior x 30..40, z -9..-3): ammo lockers and gear on mannequins along the
     * back wall, workbenches on the east wall and a short firing range with targets on the west wall.
     */
    private static void armory(Builder b) {
        b.room(30, -9, 40, -3, FLOOR, 4, CONCRETE, ANDESITE, LIGHT_CONCRETE);
        b.door(35, -2);
        b.sign(36, FLOOR + 2, -1, Direction.SOUTH, "sgcommand.sign.armory", null);
        // Ammo lockers with their contents labelled in frames above them.
        b.chest(33, -9, Direction.SOUTH, "chests/sgc_armory");
        b.chest(37, -9, Direction.SOUTH, "chests/sgc_armory");
        b.frame(33, FLOOR + 2, -9, Direction.SOUTH, new ItemStack(ModItems.PISTOL_ROUNDS.get()));
        b.frame(37, FLOOR + 2, -9, Direction.SOUTH, new ItemStack(ModItems.SMG_ROUNDS.get()));
        // Mannequins: SGC field kit, and a captured set of Jaffa armor.
        b.mannequin(35, -9, ModItems.SGC_HELMET.get(), ModItems.SGC_VEST.get(), ModItems.SGC_TROUSERS.get(), ModItems.SGC_BOOTS.get());
        b.mannequin(39, -9, ModItems.JAFFA_HELMET.get(), ModItems.JAFFA_CHESTPLATE.get(), ModItems.JAFFA_LEGGINGS.get(), ModItems.JAFFA_BOOTS.get());
        // Workbenches.
        b.set(40, FLOOR + 1, -7, Blocks.CRAFTING_TABLE.defaultBlockState());
        b.set(40, FLOOR + 1, -6, Blocks.SMITHING_TABLE.defaultBlockState());
        b.set(40, FLOOR + 1, -5, Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.NORTH));
        b.set(40, FLOOR + 1, -4, Blocks.GRINDSTONE.defaultBlockState()
                .setValue(GrindstoneBlock.FACE, AttachFace.FLOOR).setValue(GrindstoneBlock.FACING, Direction.WEST));
        // Firing range: targets on the west wall, a yellow line to shoot from.
        for (int z : new int[] {-8, -6, -4}) {
            b.set(30, FLOOR + 2, z, Blocks.TARGET.defaultBlockState());
            b.set(30, FLOOR + 1, z, Blocks.HAY_BLOCK.defaultBlockState());
        }
        for (int z = -9; z <= -3; z++) {
            b.set(34, FLOOR, z, Blocks.YELLOW_CONCRETE.defaultBlockState());
        }
    }

    /**
     * Research lab (south side, interior x 30..40, z 3..9): two research stations on the back wall,
     * a supply chest with naquadah to run them, bookshelves, a lectern and a map table.
     */
    private static void researchWing(Builder b) {
        b.room(30, 3, 40, 9, FLOOR, 4, CONCRETE, Blocks.SMOOTH_QUARTZ.defaultBlockState(), WHITE);
        b.door(35, 2);
        b.sign(36, FLOOR + 2, 1, Direction.NORTH, "sgcommand.sign.lab", null);
        BlockState lab = ModBlocks.RESEARCH_LAB.get().defaultBlockState().setValue(ResearchLabBlock.FACING, Direction.NORTH);
        b.set(33, FLOOR + 1, 9, lab);
        b.set(37, FLOOR + 1, 9, lab);
        b.set(35, FLOOR + 1, 9, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        b.chest(40, 8, Direction.WEST, "chests/sgc_research");
        for (int z = 4; z <= 8; z++) {
            b.set(30, FLOOR + 1, z, Blocks.BOOKSHELF.defaultBlockState());
            b.set(30, FLOOR + 2, z, Blocks.BOOKSHELF.defaultBlockState());
        }
        b.set(40, FLOOR + 1, 5, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.WEST));
        b.set(40, FLOOR + 1, 4, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        b.set(35, FLOOR + 1, 6, Blocks.WHITE_CONCRETE.defaultBlockState());
        b.set(35, FLOOR + 2, 6, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
    }

    // ---------------------------------------------------------------- building helpers

    private record Builder(ServerLevel level) {
        void set(int x, int y, int z, BlockState state) {
            level.setBlock(new BlockPos(x, y, z), state, FLAGS);
        }

        void set(BlockPos pos, BlockState state) {
            level.setBlock(pos, state, FLAGS);
        }

        /** Places a wall block only into untouched rock, so walls never fill another room. */
        void wall(int x, int y, int z, BlockState state) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState here = level.getBlockState(p);
            if (here.is(Blocks.STONE) || here.is(Blocks.DEEPSLATE) || here.is(Blocks.DIRT)) {
                level.setBlock(p, state, FLAGS);
            }
        }

        /**
         * A box room: interior x1..x2 / z1..z2, {@code height} blocks of air above {@code floorY},
         * walls only where there was rock, and a ceiling with a lamp every four blocks.
         */
        void room(int x1, int z1, int x2, int z2, int floorY, int height, BlockState walls, BlockState floor, BlockState ceiling) {
            int top = floorY + height + 1;
            for (int x = x1 - 1; x <= x2 + 1; x++) {
                for (int z = z1 - 1; z <= z2 + 1; z++) {
                    boolean inside = x >= x1 && x <= x2 && z >= z1 && z <= z2;
                    for (int y = floorY; y <= top; y++) {
                        if (!inside) {
                            wall(x, y, z, walls);
                        } else if (y == floorY) {
                            set(x, y, z, floor);
                        } else if (y == top) {
                            boolean lamp = Math.floorMod(x - x1, 4) == 1 && Math.floorMod(z - z1, 4) == 1;
                            set(x, y, z, lamp ? LAMP : ceiling);
                        } else {
                            set(x, y, z, AIR);
                        }
                    }
                }
            }
        }

        /** A loot chest at floor level, filled the first time someone opens it. */
        void chest(int x, int z, Direction facing, String table) {
            SiteKit.chest(level, new BlockPos(x, FLOOR + 1, z), facing, SiteKit.loot(table));
        }

        /** An item frame in the block at (x, y, z), hung on the wall behind it and facing {@code facing}. */
        void frame(int x, int y, int z, Direction facing, ItemStack stack) {
            ItemFrame frame = new ItemFrame(level, new BlockPos(x, y, z), facing);
            frame.setItem(stack, false);
            level.addFreshEntity(frame);
        }

        /** An armor stand on the floor at (x, z), facing south, wearing the given set. */
        void mannequin(int x, int z, Item head, Item chest, Item legs, Item feet) {
            ArmorStand stand = new ArmorStand(level, x + 0.5, FLOOR + 1, z + 0.5);
            stand.setYRot(0.0f);
            stand.setYBodyRot(0.0f);
            stand.setYHeadRot(0.0f);
            stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(head));
            stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
            stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(legs));
            stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(feet));
            level.addFreshEntity(stand);
        }

        /** A one-wide, two-high doorway at floor level through the wall at (x, z). */
        void door(int x, int z) {
            set(x, FLOOR + 1, z, AIR);
            set(x, FLOOR + 2, z, AIR);
        }

        /** A waxed wall sign facing {@code facing}, hung on the block behind it. Lines are translation keys. */
        void sign(int x, int y, int z, Direction facing, String line1, @Nullable String line2) {
            BlockPos p = new BlockPos(x, y, z);
            level.setBlock(p, Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing), FLAGS);
            if (level.getBlockEntity(p) instanceof SignBlockEntity sign) {
                SignText text = new SignText().setMessage(1, Component.translatable(line1));
                if (line2 != null) {
                    text = text.setMessage(2, Component.translatable(line2));
                }
                sign.setText(text, true);
                sign.setWaxed(true);
            }
        }
    }
}
