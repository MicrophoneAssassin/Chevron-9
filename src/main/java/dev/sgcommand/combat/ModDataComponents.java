package dev.sgcommand.combat;

import com.mojang.serialization.Codec;
import dev.sgcommand.SGCommand;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SGCommand.MODID);

    /** Rounds left in a gun's magazine. */
    public static final Supplier<DataComponentType<Integer>> AMMO = COMPONENTS.registerComponentType("ammo",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Shots left in an energy weapon. Recharges on its own. */
    public static final Supplier<DataComponentType<Integer>> CHARGE = COMPONENTS.registerComponentType("charge",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** C4 charges linked to a detonator (packed block positions). */
    public static final Supplier<DataComponentType<List<Long>>> LINKED_CHARGES = COMPONENTS.registerComponentType("linked_charges",
            b -> b.persistent(Codec.LONG.listOf()).networkSynchronized(ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list())));

    private ModDataComponents() {}
}
