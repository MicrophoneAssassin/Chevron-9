package dev.sgcommand.research;

import dev.sgcommand.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ResearchLabMenu extends AbstractContainerMenu {
    public static final int ARTIFACT_X = 44;
    public static final int ARTIFACT_Y = 22;
    public static final int FUEL_X = 44;
    public static final int FUEL_Y = 50;
    public static final int OUTPUT_X = 116;
    public static final int OUTPUT_Y = 35;

    private final Container lab;
    private final ContainerData data;

    /** Client side. */
    public ResearchLabMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(3), new SimpleContainerData(3));
    }

    public ResearchLabMenu(int id, Inventory inv, Container lab, ContainerData data) {
        super(ModMenus.RESEARCH_LAB.get(), id);
        checkContainerSize(lab, 3);
        this.lab = lab;
        this.data = data;
        lab.startOpen(inv.player);
        addSlot(new Slot(lab, ResearchLabBlockEntity.SLOT_ARTIFACT, ARTIFACT_X, ARTIFACT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ResearchRecipes.get(stack) != null;
            }
        });
        addSlot(new Slot(lab, ResearchLabBlockEntity.SLOT_FUEL, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ResearchRecipes.isFuel(stack);
            }
        });
        addSlot(new Slot(lab, ResearchLabBlockEntity.SLOT_OUTPUT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    public int progress() {
        return data.get(0);
    }

    /** Ticks a full study takes (the server's config value). */
    public int total() {
        return data.get(2);
    }

    public ResearchLabBlockEntity.Status status() {
        int i = data.get(1);
        ResearchLabBlockEntity.Status[] all = ResearchLabBlockEntity.Status.values();
        return all[Math.max(0, Math.min(all.length - 1, i))];
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 3) {
            if (!moveItemStackTo(stack, 3, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (ResearchRecipes.isFuel(stack)) {
            if (!moveItemStackTo(stack, 1, 2, false)) {
                return ItemStack.EMPTY;
            }
        } else if (ResearchRecipes.get(stack) != null) {
            if (!moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return lab.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        lab.stopOpen(player);
    }
}
