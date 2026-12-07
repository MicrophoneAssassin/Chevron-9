package dev.sgcommand.research;

import dev.sgcommand.registry.ModSounds;
import dev.sgcommand.gate.KnownAddresses;
import dev.sgcommand.registry.ModBlockEntities;
import dev.sgcommand.skill.Skill;
import dev.sgcommand.skill.SkillManager;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Research lab: put an artifact in the top slot and a naquadah ingot in the bottom one, and after
 * ten seconds the artifact becomes an address (for everyone) or a new item in the output slot.
 */
public class ResearchLabBlockEntity extends BaseContainerBlockEntity {
    public static final int SLOT_ARTIFACT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_OUTPUT = 2;

    public enum Status { IDLE, RESEARCHING, NEED_NAQUADAH, ALREADY_KNOWN, OUTPUT_FULL, UNKNOWN_ITEM }

    private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    private int progress;
    private Status status = Status.IDLE;
    /** Whoever last opened the lab gets the XP and the credit. */
    @Nullable
    private UUID researcher;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> status.ordinal();
                case 2 -> ResearchRecipes.time();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                progress = value;
            } else if (index == 1) {
                status = Status.values()[Math.max(0, Math.min(Status.values().length - 1, value))];
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public ResearchLabBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESEARCH_LAB.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ResearchLabBlockEntity lab) {
        lab.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        Status before = status;
        status = check(level);
        if (status != Status.RESEARCHING) {
            if (progress != 0 || before != status) {
                progress = 0;
                setChanged();
            }
            return;
        }
        progress++;
        if (progress % 40 == 1) {
            level.playSound(null, worldPosition, ModSounds.RESEARCH_WORKING.get(), SoundSource.BLOCKS, 0.4f, 1.0f);
        }
        if (progress >= ResearchRecipes.time()) {
            progress = 0;
            finish(level);
        }
        setChanged();
    }

    private Status check(ServerLevel level) {
        ResearchRecipes.Result result = ResearchRecipes.get(items.get(SLOT_ARTIFACT));
        if (items.get(SLOT_ARTIFACT).isEmpty()) {
            return Status.IDLE;
        }
        if (result == null) {
            return Status.UNKNOWN_ITEM;
        }
        if (result.planet() != null && KnownAddresses.get(level.getServer()).isKnown(result.planet())) {
            return Status.ALREADY_KNOWN;
        }
        if (result.item() != null) {
            ItemStack out = items.get(SLOT_OUTPUT);
            ItemStack made = result.item().get();
            if (!out.isEmpty() && (!ItemStack.isSameItemSameComponents(out, made) || out.getCount() + made.getCount() > out.getMaxStackSize())) {
                return Status.OUTPUT_FULL;
            }
        }
        if (!ResearchRecipes.isFuel(items.get(SLOT_FUEL))) {
            return Status.NEED_NAQUADAH;
        }
        return Status.RESEARCHING;
    }

    private void finish(ServerLevel level) {
        ResearchRecipes.Result result = ResearchRecipes.get(items.get(SLOT_ARTIFACT));
        if (result == null) {
            return;
        }
        ServerPlayer player = researcher != null ? level.getServer().getPlayerList().getPlayer(researcher) : null;
        Component who = player != null ? player.getDisplayName() : Component.translatable("sgcommand.lab.someone");
        if (result.planet() != null) {
            KnownAddresses.learnAndAnnounce(level.getServer(), result.planet(), who, "sgcommand.message.research_address");
        } else if (result.item() != null) {
            ItemStack made = result.item().get();
            ItemStack out = items.get(SLOT_OUTPUT);
            if (out.isEmpty()) {
                items.set(SLOT_OUTPUT, made);
            } else {
                out.grow(made.getCount());
            }
        }
        items.get(SLOT_ARTIFACT).shrink(1);
        items.get(SLOT_FUEL).shrink(1);
        if (player != null) {
            SkillManager.addXp(player, Skill.XENOARCHAEOLOGY, 80);
        }
        level.playSound(null, worldPosition, ModSounds.RESEARCH_DONE.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
    }

    public void setResearcher(Player player) {
        this.researcher = player.getUUID();
        setChanged();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.sgcommand.research_lab");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        setResearcher(inventory.player);
        return new ResearchLabMenu(id, inventory, this, data);
    }

    @Override
    public int getContainerSize() {
        return 3;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_ARTIFACT -> ResearchRecipes.get(stack) != null;
            case SLOT_FUEL -> ResearchRecipes.isFuel(stack);
            default -> false;
        };
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        progress = tag.getInt("Progress");
        researcher = tag.hasUUID("Researcher") ? tag.getUUID("Researcher") : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("Progress", progress);
        if (researcher != null) {
            tag.putUUID("Researcher", researcher);
        }
    }
}
