package dev.sgcommand.registry;

import dev.sgcommand.SGCommand;
import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.research.ResearchLabBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SGCommand.MODID);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StargateBlockEntity>> STARGATE = BLOCK_ENTITIES.register("stargate",
            () -> BlockEntityType.Builder.of(StargateBlockEntity::new, ModBlocks.STARGATE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResearchLabBlockEntity>> RESEARCH_LAB = BLOCK_ENTITIES.register("research_lab",
            () -> BlockEntityType.Builder.of(ResearchLabBlockEntity::new, ModBlocks.RESEARCH_LAB.get()).build(null));

    private ModBlockEntities() {}
}
