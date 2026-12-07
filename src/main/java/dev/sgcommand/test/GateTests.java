package dev.sgcommand.test;

import dev.sgcommand.SGCommand;
import dev.sgcommand.block.StargateBlock;
import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.gate.GateNetwork;
import dev.sgcommand.gate.GateShape;
import dev.sgcommand.gate.GateState;
import dev.sgcommand.gate.Glyphs;
import dev.sgcommand.gate.Planet;
import dev.sgcommand.gate.PlanetSites;
import dev.sgcommand.gate.SgcBase;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import dev.sgcommand.registry.ModBlocks;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Server-side tests for M1. Run them all with {@code .\gradlew.bat runGameTestServer},
 * or in a dev world with {@code /test runall}.
 */
@GameTestHolder(SGCommand.MODID)
@PrefixGameTestTemplate(false)
public final class GateTests {
    private static final String AREA = "gate_test_area";
    private static final BlockPos GATE_A = new BlockPos(4, 1, 3);
    private static final BlockPos GATE_B = new BlockPos(15, 1, 3);

    private GateTests() {}

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 22; x++) {
            for (int z = 0; z < 12; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
            }
        }
    }

    private static StargateBlockEntity placeGate(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel, ModBlocks.STARGATE.get().defaultBlockState().setValue(StargateBlock.FACING, Direction.SOUTH));
        StargateBlockEntity gate = helper.getBlockEntity(rel);
        gate.ensureRegistered(helper.getLevel());
        return gate;
    }

    @GameTest(template = AREA, timeoutTicks = 600)
    public static void dialTravelAndShutDown(GameTestHelper helper) {
        floor(helper);
        StargateBlockEntity a = placeGate(helper, GATE_A);
        StargateBlockEntity b = placeGate(helper, GATE_B);
        helper.assertTrue(Glyphs.isValidAddress(a.getAddress()) && Glyphs.isValidAddress(b.getAddress()), "gates should get addresses");
        helper.assertTrue(!a.getAddress().equals(b.getAddress()), "addresses should be unique");
        helper.assertTrue(a.startDialing(b.getAddress()) == null, "dialing should start");

        AtomicReference<Pig> pig = new AtomicReference<>();
        Vec3 arrival = GateShape.arrivalPoint(helper.absolutePos(GATE_B), Direction.SOUTH);
        long started = helper.getLevel().getGameTime();

        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(a.getState() == GateState.OPEN, "dialing gate should be OPEN, is " + a.getState());
                    helper.assertTrue(b.getState() == GateState.OPEN, "target gate should be OPEN, is " + b.getState());
                })
                .thenExecute(() -> {
                    long ticks = helper.getLevel().getGameTime() - started;
                    SGCommand.LOGGER.info("[GateTests] wormhole open after {} ticks", ticks);
                    helper.assertTrue(ticks >= 7 * StargateBlockEntity.CHEVRON_TICKS + StargateBlockEntity.OPENING_TICKS,
                            "gate opened too fast (" + ticks + " ticks)");
                    helper.assertTrue(a.getChevrons() == 7, "all 7 chevrons should be locked");
                    helper.assertTrue(b.closeFromDhd(helper.getLevel()) != null, "incoming side must not be able to shut down");
                    // Walk a pig into gate A's event horizon (standing on the bottom of the ring).
                    pig.set(helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4.5, 2.0, 3.5)));
                })
                .thenWaitUntil(() -> {
                    double d = pig.get().position().distanceTo(arrival);
                    helper.assertTrue(d < 1.5, "pig should arrive in front of gate B (distance " + d + ")");
                })
                .thenExecute(() -> SGCommand.LOGGER.info("[GateTests] pig arrived at gate B, tick {}", helper.getLevel().getGameTime() - started))
                .thenExecute(() -> helper.assertTrue(a.closeFromDhd(helper.getLevel()) == null, "dialing side should shut down"))
                .thenWaitUntil(() -> {
                    helper.assertTrue(a.getState() == GateState.IDLE, "gate A should return to IDLE, is " + a.getState());
                    helper.assertTrue(b.getState() == GateState.IDLE, "gate B should return to IDLE, is " + b.getState());
                })
                .thenSucceed();
    }

    /**
     * Optional: the vanilla GameTest server builds its world without datapack dimensions, so Abydos
     * doesn't exist there and this fails. It runs properly via {@code /test run} in a normal dev world.
     */
    @GameTest(template = AREA, timeoutTicks = 600, required = false)
    public static void dialAbydosBuildsPyramidAndTravels(GameTestHelper helper) {
        floor(helper);
        StargateBlockEntity a = placeGate(helper, GATE_A);
        helper.assertTrue(a.startDialing(Planet.ABYDOS.address()) == null, "dialing Abydos should start");
        MinecraftServer server = helper.getLevel().getServer();
        AtomicReference<Pig> pig = new AtomicReference<>();

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(a.getState() == GateState.OPEN, "gate should open to Abydos, is " + a.getState()))
                .thenExecute(() -> {
                    ServerLevel abydos = server.getLevel(Planet.ABYDOS.dimension());
                    helper.assertTrue(abydos != null, "Abydos dimension should exist");
                    BlockPos site = GateNetwork.get(server).planetSite(Planet.ABYDOS.id());
                    helper.assertTrue(site != null, "Abydos site should be recorded");
                    helper.assertTrue(abydos.getBlockEntity(site) instanceof StargateBlockEntity g && g.getState() == GateState.OPEN,
                            "Abydos gate should be open (incoming)");
                    BlockPos apex = new BlockPos(0, site.getY() - 1 + PlanetSites.PYRAMID_LAYERS, 0);
                    helper.assertTrue(abydos.getBlockState(apex).is(Blocks.GOLD_BLOCK), "pyramid capstone should be gold at " + apex.toShortString());
                    helper.assertTrue(abydos.getBlockState(new BlockPos(5, site.getY(), -1)).is(ModBlocks.DHD.get()), "pyramid should have a DHD");
                    pig.set(helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4.5, 2.0, 3.5)));
                })
                .thenWaitUntil(() -> {
                    ServerLevel abydos = server.getLevel(Planet.ABYDOS.dimension());
                    BlockPos site = GateNetwork.get(server).planetSite(Planet.ABYDOS.id());
                    Vec3 arrival = GateShape.arrivalPoint(site, Direction.SOUTH);
                    List<Pig> pigs = abydos.getEntitiesOfClass(Pig.class, new AABB(arrival, arrival).inflate(2));
                    helper.assertTrue(!pigs.isEmpty(), "pig should arrive on Abydos");
                })
                .thenExecute(() -> {
                    SGCommand.LOGGER.info("[GateTests] pig reached Abydos; site at {}", GateNetwork.get(server).planetSite(Planet.ABYDOS.id()));
                    a.closeFromDhd(helper.getLevel());
                })
                .thenWaitUntil(() -> helper.assertTrue(a.getState() == GateState.IDLE, "gate should close"))
                .thenSucceed();
    }

    /**
     * Optional for the same reason as the Abydos test: dials the SGC, checks the base was built with
     * a DHD, iris control and an iris, then closes the iris and checks a pig is stopped by it.
     */
    @GameTest(template = AREA, timeoutTicks = 600, required = false)
    public static void dialSgcBuildsBaseAndIrisStopsPig(GameTestHelper helper) {
        floor(helper);
        StargateBlockEntity a = placeGate(helper, GATE_A);
        MinecraftServer server = helper.getLevel().getServer();
        helper.assertTrue(a.startDialing(Planet.SGC.address()) == null, "dialing the SGC should start");
        AtomicReference<Pig> pig = new AtomicReference<>();

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(a.getState() == GateState.OPEN, "gate should open to the SGC, is " + a.getState()))
                .thenExecute(() -> {
                    ServerLevel sgc = server.getLevel(Planet.SGC.dimension());
                    helper.assertTrue(sgc != null, "SGC dimension should exist");
                    helper.assertTrue(SgcBase.GATE.equals(GateNetwork.get(server).planetSite(Planet.SGC.id())), "SGC site should be recorded");
                    helper.assertTrue(sgc.getBlockEntity(SgcBase.GATE) instanceof StargateBlockEntity g && g.hasIris(), "SGC gate should have an iris");
                    helper.assertTrue(sgc.getBlockState(SgcBase.DHD).is(ModBlocks.DHD.get()), "control room should have a DHD");
                    helper.assertTrue(sgc.getBlockState(SgcBase.IRIS_CONTROL).is(ModBlocks.IRIS_CONTROL.get()), "control room should have an iris control");
                    helper.assertTrue(sgc.getBlockState(SgcBase.ELEVATOR).is(ModBlocks.SGC_ELEVATOR.get()), "corridor should end in the elevator");
                    StargateBlockEntity sgcGate = (StargateBlockEntity) sgc.getBlockEntity(SgcBase.GATE);
                    if (!sgcGate.isIrisClosed()) {
                        sgcGate.toggleIris();
                    }
                    pig.set(helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4.5, 2.0, 3.5)));
                })
                .thenWaitUntil(() -> helper.assertTrue(!pig.get().isAlive(), "pig should be stopped by the closed iris"))
                .thenExecute(() -> {
                    ServerLevel sgc = server.getLevel(Planet.SGC.dimension());
                    Vec3 arrival = GateShape.arrivalPoint(SgcBase.GATE, Direction.SOUTH);
                    helper.assertTrue(sgc.getEntitiesOfClass(Pig.class, new AABB(arrival, arrival).inflate(3)).isEmpty(),
                            "no pig should arrive in the SGC");
                    ((StargateBlockEntity) sgc.getBlockEntity(SgcBase.GATE)).toggleIris();
                    a.closeFromDhd(helper.getLevel());
                })
                .thenWaitUntil(() -> helper.assertTrue(a.getState() == GateState.IDLE, "gate should close"))
                .thenSucceed();
    }

    @GameTest(template = AREA, timeoutTicks = 400)
    public static void unknownAddressFails(GameTestHelper helper) {
        floor(helper);
        StargateBlockEntity a = placeGate(helper, GATE_A);
        GateNetwork net = GateNetwork.get(helper.getLevel().getServer());
        List<Integer> nowhere = net.newAddress(helper.getLevel().getRandom());

        helper.assertTrue(a.startDialing(List.of(1, 2, 3)) != null, "a 3-glyph address must be rejected");
        helper.assertTrue(a.startDialing(nowhere) == null, "dialing should start");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(a.getState() == GateState.FAILED, "gate should fail at chevron 7, is " + a.getState()))
                .thenWaitUntil(() -> helper.assertTrue(a.getState() == GateState.IDLE, "gate should reset to IDLE, is " + a.getState()))
                .thenSucceed();
    }

    @GameTest(template = AREA)
    public static void breakingRingBreaksWholeGate(GameTestHelper helper) {
        floor(helper);
        StargateBlockEntity a = placeGate(helper, GATE_A);
        List<Integer> address = a.getAddress();
        for (int[] c : GateShape.RING) {
            BlockPos p = GateShape.cellPos(GATE_A, Direction.SOUTH, c[0], c[1]);
            helper.assertBlockPresent(c[0] == 0 && c[1] == 0 ? ModBlocks.STARGATE.get() : ModBlocks.STARGATE_FRAME.get(), p);
        }

        helper.destroyBlock(GateShape.cellPos(GATE_A, Direction.SOUTH, 3, 3));

        for (int[] c : GateShape.RING) {
            helper.assertBlockPresent(Blocks.AIR, GateShape.cellPos(GATE_A, Direction.SOUTH, c[0], c[1]));
        }
        helper.assertTrue(GateNetwork.get(helper.getLevel().getServer()).lookup(address) == null, "broken gate should leave the network");
        helper.succeed();
    }
}
