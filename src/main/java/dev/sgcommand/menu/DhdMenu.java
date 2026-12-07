package dev.sgcommand.menu;

import dev.sgcommand.blockentity.StargateBlockEntity;
import dev.sgcommand.gate.GateNetwork;
import dev.sgcommand.gate.GateState;
import dev.sgcommand.gate.Glyphs;
import dev.sgcommand.registry.ModBlocks;
import dev.sgcommand.registry.ModMenus;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Slot-less menu behind the DHD screen. Opening data carries the local address and an address book;
 * live gate status (state, chevrons, seconds left) is synced through ContainerData.
 */
public class DhdMenu extends AbstractContainerMenu {
    public static final int MAX_BOOK = 12;

    public record BookEntry(List<Integer> address, String dimension, BlockPos pos) {}

    public final BlockPos dhdPos;
    public final List<Integer> localAddress;
    public final List<BookEntry> book;
    private final ContainerData data;

    /** Server side. */
    public DhdMenu(int id, Inventory inv, BlockPos dhdPos, StargateBlockEntity gate) {
        super(ModMenus.DHD.get(), id);
        this.dhdPos = dhdPos;
        this.localAddress = gate.getAddress();
        this.book = List.of();
        this.data = new ContainerData() {
            @Override
            public int get(int index) {
                if (gate.isRemoved()) {
                    return 0;
                }
                return switch (index) {
                    case 0 -> gate.getState().ordinal();
                    case 1 -> gate.getChevrons();
                    case 2 -> gate.getSecondsRemaining();
                    case 3 -> gate.isOutgoing() ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return 4;
            }
        };
        addDataSlots(data);
    }

    /** Client side, built from the data written by {@link #writeOpenData}. */
    public DhdMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        super(ModMenus.DHD.get(), id);
        this.dhdPos = buf.readBlockPos();
        this.localAddress = Glyphs.fromArray(buf.readVarIntArray());
        this.book = buf.readList(b -> new BookEntry(Glyphs.fromArray(b.readVarIntArray()), b.readUtf(), b.readBlockPos()));
        this.data = new SimpleContainerData(4);
        addDataSlots(data);
    }

    public static void writeOpenData(RegistryFriendlyByteBuf buf, BlockPos dhdPos, List<Integer> localAddress, List<BookEntry> book) {
        buf.writeBlockPos(dhdPos);
        buf.writeVarIntArray(Glyphs.toArray(localAddress));
        buf.writeCollection(book, (b, e) -> {
            b.writeVarIntArray(Glyphs.toArray(e.address()));
            b.writeUtf(e.dimension());
            b.writeBlockPos(e.pos());
        });
    }

    /** Every other known gate, nearest first, same dimension before others. */
    public static List<BookEntry> buildAddressBook(ServerLevel level, StargateBlockEntity gate) {
        BlockPos here = gate.getBlockPos();
        return GateNetwork.get(level.getServer()).entries().stream()
                .filter(e -> !e.address().equals(gate.getAddress()))
                .sorted(Comparator.<GateNetwork.Entry>comparingInt(e -> e.dimension().equals(level.dimension()) ? 0 : 1)
                        .thenComparingDouble(e -> e.pos().distSqr(here)))
                .limit(MAX_BOOK)
                .map(e -> new BookEntry(e.address(), e.dimension().location().toString(), e.pos()))
                .toList();
    }

    public GateState getGateState() {
        return GateState.byOrdinal(data.get(0));
    }

    public int getChevrons() {
        return data.get(1);
    }

    public int getSecondsRemaining() {
        return data.get(2);
    }

    public boolean isOutgoing() {
        return data.get(3) == 1;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(Vec3.atCenterOf(dhdPos)) <= 64.0
                && player.level().getBlockState(dhdPos).is(ModBlocks.DHD.get());
    }
}
