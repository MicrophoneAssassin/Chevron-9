package dev.sgcommand.registry;

import dev.sgcommand.SGCommand;
import dev.sgcommand.block.C4Block;
import dev.sgcommand.block.DhdBlock;
import dev.sgcommand.block.InfirmaryBedBlock;
import dev.sgcommand.block.IrisControlBlock;
import dev.sgcommand.block.SgcElevatorBlock;
import dev.sgcommand.block.StargateBlock;
import dev.sgcommand.block.StargateFrameBlock;
import dev.sgcommand.research.ResearchLabBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SGCommand.MODID);

    /** Storage block for naquadah, the core progression material. Off-world ore comes in M2. */
    public static final DeferredBlock<Block> NAQUADAH_BLOCK = BLOCKS.registerSimpleBlock("naquadah_block",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL));

    /** Naquadah ore. Only generates off-world (Abydos and later planets). */
    public static final DeferredBlock<DropExperienceBlock> NAQUADAH_ORE = BLOCKS.registerBlock("naquadah_ore",
            p -> new DropExperienceBlock(UniformInt.of(2, 5), p),
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(4.5f, 3.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)
                    .lightLevel(s -> 3));

    public static final DeferredBlock<DropExperienceBlock> SANDSTONE_NAQUADAH_ORE = BLOCKS.registerBlock("sandstone_naquadah_ore",
            p -> new DropExperienceBlock(UniformInt.of(2, 5), p),
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(3.0f, 3.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)
                    .lightLevel(s -> 3));

    /** Stargate controller (bottom-centre of the ring). */
    public static final DeferredBlock<StargateBlock> STARGATE = BLOCKS.registerBlock("stargate", StargateBlock::new,
            gateProperties());

    /** Invisible filler that makes up the rest of the ring. No item; drops nothing itself. */
    public static final DeferredBlock<StargateFrameBlock> STARGATE_FRAME = BLOCKS.registerBlock("stargate_frame", StargateFrameBlock::new,
            gateProperties().noLootTable());

    public static final DeferredBlock<DhdBlock> DHD = BLOCKS.registerBlock("dhd", DhdBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(4.0f, 1200.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .lightLevel(s -> 5)
                    .pushReaction(PushReaction.BLOCK));

    /** Opens and closes the iris of the nearest gate. */
    public static final DeferredBlock<IrisControlBlock> IRIS_CONTROL = BLOCKS.registerBlock("iris_control", IrisControlBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(3.5f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(s -> 4));

    /** Infirmary bed: clears harmful effects and heals fast. */
    public static final DeferredBlock<InfirmaryBedBlock> INFIRMARY_BED = BLOCKS.registerBlock("infirmary_bed", InfirmaryBedBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(2.0f, 3.0f)
                    .sound(SoundType.WOOL)
                    .noOcclusion());

    /** Elevator between Earth's surface and the SGC. */
    public static final DeferredBlock<SgcElevatorBlock> SGC_ELEVATOR = BLOCKS.registerBlock("sgc_elevator", SgcElevatorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(s -> 6));

    /** A brick of C4. Set off with a Detonator or by another explosion. */
    public static final DeferredBlock<C4Block> C4 = BLOCKS.registerBlock("c4", C4Block::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(0.5f, 0.0f)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY));

    /** Research lab: turns alien artifacts into addresses and gear. */
    public static final DeferredBlock<ResearchLabBlock> RESEARCH_LAB = BLOCKS.registerBlock("research_lab", ResearchLabBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(3.5f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(s -> 7));

    private static BlockBehaviour.Properties gateProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(10.0f, 1200.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.NETHERITE_BLOCK)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK);
    }

    private ModBlocks() {}
}
