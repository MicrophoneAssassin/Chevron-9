package dev.sgcommand.blockentity;

import dev.sgcommand.registry.ModSounds;
import dev.sgcommand.SGConfig;
import dev.sgcommand.block.StargateBlock;
import dev.sgcommand.gate.GateNetwork;
import dev.sgcommand.gate.GateShape;
import dev.sgcommand.gate.GateState;
import dev.sgcommand.gate.Glyphs;
import dev.sgcommand.gate.Planet;
import dev.sgcommand.gate.PlanetSites;
import dev.sgcommand.registry.ModBlockEntities;
import dev.sgcommand.skill.SkillEvents;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Server-side brain of a Stargate. State machine:
 * IDLE -> DIALING (6 chevrons + final lock) -> OPENING (kawoosh) -> OPEN -> CLOSING -> IDLE,
 * or DIALING -> FAILED -> IDLE when the final chevron won't lock.
 * Only the outgoing (dialing) gate transports; travel is one-way, as in the show.
 */
public class StargateBlockEntity extends BlockEntity {
    public static final int CHEVRON_TICKS = 16;
    public static final int OPENING_TICKS = 40;
    public static final int CLOSING_TICKS = 20;
    public static final int FAIL_TICKS = 40;
    /** How long the iris blades take to close or open. */
    public static final int IRIS_TICKS = 15;

    private List<Integer> address = List.of();
    private GateState state = GateState.IDLE;
    private long stateStart;
    private int chevrons;
    private int chevronTicks = CHEVRON_TICKS;
    private boolean outgoing;
    private List<Integer> dialing = List.of();
    @Nullable private ResourceKey<Level> remoteDim;
    @Nullable private BlockPos remotePos;
    private long openUntil;
    private boolean registered;
    private boolean hasIris;
    private boolean irisClosed;
    private long irisChangedAt = -1000;

    public StargateBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.STARGATE.get(), pos, blockState);
    }

    // ---------------------------------------------------------------- accessors

    public List<Integer> getAddress() { return address; }
    public GateState getState() { return state; }
    public long getStateStart() { return stateStart; }
    public int getChevrons() { return chevrons; }
    public boolean isOutgoing() { return outgoing; }
    public boolean hasIris() { return hasIris; }
    public boolean isIrisClosed() { return hasIris && irisClosed; }
    public long getIrisChangedAt() { return irisChangedAt; }

    public Direction getFacing() {
        return getBlockState().getValue(StargateBlock.FACING);
    }

    public int getSecondsRemaining() {
        if (level == null || !(state == GateState.OPEN || state == GateState.OPENING)) {
            return 0;
        }
        return (int) Math.max(0, (openUntil - level.getGameTime()) / 20);
    }

    private boolean isConnectedTo(ResourceKey<Level> dim, BlockPos pos) {
        return dim.equals(remoteDim) && pos.equals(remotePos);
    }

    // ---------------------------------------------------------------- network registration

    /** Gives this gate an address (if it has none or a clashing one) and records it in the network. */
    public void ensureRegistered(ServerLevel level) {
        if (registered) {
            return;
        }
        GateNetwork net = GateNetwork.get(level.getServer());
        GateNetwork.Entry existing = Glyphs.isValidAddress(address) ? net.lookup(address) : null;
        boolean ours = existing != null && existing.dimension().equals(level.dimension()) && existing.pos().equals(worldPosition);
        if (!ours) {
            if (existing != null || !Glyphs.isValidAddress(address)) {
                address = net.newAddress(level.getRandom());
            }
            net.put(address, level.dimension(), worldPosition);
            sync();
        }
        registered = true;
    }

    /** Gives this gate a specific address (used for planet gates) and registers it. */
    public void assignAddress(ServerLevel level, List<Integer> fixed) {
        if (address.equals(fixed) && registered) {
            GateNetwork.Entry e = GateNetwork.get(level.getServer()).lookup(fixed);
            if (e != null && e.pos().equals(worldPosition) && e.dimension().equals(level.dimension())) {
                return;
            }
        }
        GateNetwork net = GateNetwork.get(level.getServer());
        if (Glyphs.isValidAddress(address) && !address.equals(fixed)) {
            net.remove(address, level.dimension(), worldPosition);
        }
        address = List.copyOf(fixed);
        net.put(address, level.dimension(), worldPosition);
        registered = true;
        sync();
    }

    public void onBroken(ServerLevel level) {
        if (state.hasHorizon() || state == GateState.DIALING) {
            disconnect(level);
        }
        if (Glyphs.isValidAddress(address)) {
            GateNetwork.get(level.getServer()).remove(address, level.dimension(), worldPosition);
        }
    }

    /** The gate at the other end of an open wormhole, if it is loaded. */
    @Nullable
    public StargateBlockEntity getRemoteGate(ServerLevel level) {
        if (remoteDim == null || remotePos == null || !state.hasHorizon()) {
            return null;
        }
        ServerLevel other = level.getServer().getLevel(remoteDim);
        if (other == null || !other.isLoaded(remotePos)) {
            return null;
        }
        return other.getBlockEntity(remotePos) instanceof StargateBlockEntity g ? g : null;
    }

    // ---------------------------------------------------------------- iris

    /** Fits an iris (open). Returns false if the gate already has one. */
    public boolean installIris() {
        if (hasIris) {
            return false;
        }
        hasIris = true;
        irisClosed = false;
        irisChangedAt = level != null ? level.getGameTime() - IRIS_TICKS : 0;
        sync();
        return true;
    }

    /** Takes the iris out without dropping it (used when the SGC is rebuilt, which fits a new one). */
    public void removeIrisSilently() {
        hasIris = false;
        irisClosed = false;
        sync();
    }

    /** Opens or closes the iris. Returns the new state (true = closed). */
    public boolean toggleIris() {
        irisClosed = !irisClosed;
        irisChangedAt = level != null ? level.getGameTime() : 0;
        playSound(irisClosed ? ModSounds.IRIS_CLOSE.get() : ModSounds.IRIS_OPEN.get(), 1.5f, 1.0f);
        sync();
        return irisClosed;
    }

    // ---------------------------------------------------------------- player actions (from the DHD)

    /** Starts dialing. Returns an error message, or null on success. */
    @Nullable
    public Component startDialing(List<Integer> target) {
        return startDialing(target, CHEVRON_TICKS);
    }

    /** Starts dialing with a custom time per chevron (the Quick Dial perk shortens it). */
    @Nullable
    public Component startDialing(List<Integer> target, int ticksPerChevron) {
        if (state != GateState.IDLE) {
            return Component.translatable("sgcommand.message.busy");
        }
        if (!Glyphs.isValidAddress(target)) {
            return Component.translatable("sgcommand.message.bad_address");
        }
        dialing = List.copyOf(target);
        chevronTicks = Math.max(1, ticksPerChevron);
        outgoing = true;
        chevrons = 0;
        setState(GateState.DIALING);
        playSound(ModSounds.GATE_DIAL.get(), 1.0f, 1.0f);
        return null;
    }

    /** Shuts down the wormhole or aborts dialing. Returns an error message, or null on success. */
    @Nullable
    public Component closeFromDhd(ServerLevel level) {
        if (state == GateState.DIALING) {
            chevrons = 0;
            setState(GateState.IDLE);
            return null;
        }
        if (state == GateState.OPEN || state == GateState.OPENING) {
            if (!outgoing) {
                return Component.translatable("sgcommand.message.not_outgoing");
            }
            disconnect(level);
            return null;
        }
        return Component.translatable("sgcommand.message.not_active");
    }

    // ---------------------------------------------------------------- tick

    public static void serverTick(Level level, BlockPos pos, BlockState blockState, StargateBlockEntity gate) {
        gate.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        ensureRegistered(level);
        long now = level.getGameTime();
        long elapsed = now - stateStart;
        switch (state) {
            case IDLE -> { }
            case DIALING -> {
                if (elapsed >= (long) chevronTicks * (chevrons + 1)) {
                    if (chevrons < Glyphs.ADDRESS_LENGTH) {
                        chevrons++;
                        playSound(ModSounds.GATE_CHEVRON.get(), 1.0f, 1.0f);
                        sync();
                    } else {
                        lockFinalChevron(level);
                    }
                }
            }
            case FAILED -> {
                if (elapsed >= FAIL_TICKS) {
                    chevrons = 0;
                    setState(GateState.IDLE);
                }
            }
            case OPENING -> {
                kawoosh(level, elapsed);
                if (outgoing && now % 100 == 0) {
                    keepRemoteLoaded(level);
                }
                if (elapsed >= OPENING_TICKS) {
                    setState(GateState.OPEN);
                }
            }
            case OPEN -> {
                if (outgoing) {
                    if (now % 100 == 0) {
                        keepRemoteLoaded(level);
                    }
                    transport(level);
                    if (now >= openUntil) {
                        disconnect(level);
                    }
                } else if (now >= openUntil + 40) {
                    // Safety net: the dialing gate went away (unloaded or broken) without telling us.
                    beginClosing();
                }
            }
            case CLOSING -> {
                if (elapsed >= CLOSING_TICKS) {
                    chevrons = 0;
                    outgoing = false;
                    setState(GateState.IDLE);
                }
            }
        }
    }

    private void lockFinalChevron(ServerLevel level) {
        GateNetwork.Entry target = GateNetwork.get(level.getServer()).lookup(dialing);
        if (target == null) {
            Planet planet = Planet.byAddress(dialing);
            if (planet != null) {
                target = PlanetSites.ensureGate(level.getServer(), planet);
            }
        }
        if (target == null ||(target.dimension().equals(level.dimension()) && target.pos().equals(worldPosition))) {
            fail();
            return;
        }
        ServerLevel targetLevel = level.getServer().getLevel(target.dimension());
        if (targetLevel == null) {
            fail();
            return;
        }
        addTicket(targetLevel, target.pos());
        targetLevel.getChunkAt(target.pos());
        if (!(targetLevel.getBlockEntity(target.pos()) instanceof StargateBlockEntity other)) {
            GateNetwork.get(level.getServer()).remove(dialing, target.dimension(), target.pos());
            fail();
            return;
        }
        other.catchUp(targetLevel);
        if (other.state != GateState.IDLE) {
            fail();
            return;
        }
        long until = level.getGameTime() + SGConfig.WORMHOLE_DURATION_SECONDS.getAsInt() * 20L;
        chevrons = 7;
        remoteDim = target.dimension();
        remotePos = target.pos();
        openUntil = until;
        setState(GateState.OPENING);
        playSound(ModSounds.GATE_OPEN.get(), 2.0f, 1.0f);
        other.acceptIncoming(level.dimension(), worldPosition, until);
    }

    private void acceptIncoming(ResourceKey<Level> fromDim, BlockPos fromPos, long until) {
        outgoing = false;
        chevrons = 7;
        remoteDim = fromDim;
        remotePos = fromPos;
        openUntil = until;
        setState(GateState.OPENING);
        playSound(ModSounds.GATE_OPEN.get(), 2.0f, 1.0f);
    }

    /**
     * Brings this gate up to date before another gate connects to it. A dimension with no players
     * stops ticking block entities after 15 seconds, so a gate left behind there (say, the SGC
     * gate after you walk through it) stays frozen mid-wormhole and would refuse every incoming
     * call. Anything that should have finished by now is finished here.
     */
    private void catchUp(ServerLevel level) {
        long now = level.getGameTime();
        long elapsed = now - stateStart;
        boolean expired = switch (state) {
            case IDLE -> false;
            case DIALING -> elapsed >= (long) chevronTicks * (Glyphs.ADDRESS_LENGTH + 2);
            case OPENING, OPEN -> outgoing ? now >= openUntil : now >= openUntil + 40;
            case FAILED -> elapsed >= FAIL_TICKS;
            case CLOSING -> elapsed >= CLOSING_TICKS;
        };
        if (expired) {
            remoteDim = null;
            remotePos = null;
            chevrons = 0;
            outgoing = false;
            setState(GateState.IDLE);
        }
    }

    private void fail() {
        setState(GateState.FAILED);
        playSound(ModSounds.GATE_FAIL.get(), 1.5f, 1.0f);
    }

    /** Closes this gate and, if it is still linked to us, the gate at the other end. */
    private void disconnect(ServerLevel level) {
        if (remoteDim != null && remotePos != null) {
            ServerLevel other = level.getServer().getLevel(remoteDim);
            if (other != null && other.isLoaded(remotePos)
                    && other.getBlockEntity(remotePos) instanceof StargateBlockEntity remote
                    && remote.isConnectedTo(level.dimension(), worldPosition)) {
                remote.beginClosing();
            }
        }
        beginClosing();
    }

    private void beginClosing() {
        remoteDim = null;
        remotePos = null;
        setState(GateState.CLOSING);
        playSound(ModSounds.GATE_CLOSE.get(), 2.0f, 1.0f);
    }

    private void keepRemoteLoaded(ServerLevel level) {
        if (remoteDim != null && remotePos != null) {
            ServerLevel other = level.getServer().getLevel(remoteDim);
            if (other != null) {
                addTicket(other, remotePos);
            }
        }
    }

    private static void addTicket(ServerLevel level, BlockPos pos) {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pos), 3, pos);
    }

    // ---------------------------------------------------------------- wormhole effects

    /** The unstable vortex vaporises anything standing right in front of the gate as it opens. */
    private void kawoosh(ServerLevel level, long elapsed) {
        if (isIrisClosed()) {
            return; // the vortex forms behind the iris
        }
        if (elapsed < 6 || elapsed > 22 || elapsed % 2 != 0) {
            return;
        }
        AABB box = GateShape.kawooshBox(worldPosition, getFacing());
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            e.hurt(level.damageSources().magic(), 40.0f);
        }
    }

    private void transport(ServerLevel level) {
        if (remoteDim == null || remotePos == null) {
            return;
        }
        Direction facing = getFacing();
        List<Entity> travellers = level.getEntitiesOfClass(Entity.class, GateShape.horizonBox(worldPosition, facing),
                e -> e.isAlive() && !e.isSpectator() && !e.isPassenger() && !e.isVehicle()
                        && GateShape.insideCircle(worldPosition, facing, e.getBoundingBox().getCenter(), GateShape.HORIZON_RADIUS + 0.1));
        if (travellers.isEmpty()) {
            return;
        }
        ServerLevel targetLevel = level.getServer().getLevel(remoteDim);
        if (targetLevel == null || !(targetLevel.getBlockEntity(remotePos) instanceof StargateBlockEntity dest)) {
            disconnect(level);
            return;
        }
        if (dest.isIrisClosed()) {
            hitIris(travellers, facing, dest);
            return;
        }
        Direction destFacing = dest.getFacing();
        Vec3 arrive = GateShape.arrivalPoint(remotePos, destFacing);
        for (Entity e : travellers) {
            e.teleportTo(targetLevel, arrive.x, arrive.y, arrive.z, Set.of(), destFacing.toYRot(), e.getXRot());
            if (e instanceof ServerPlayer player) {
                SkillEvents.onGateTravel(player, targetLevel.dimension());
                PlanetSites.onArrive(targetLevel, player);
            }
        }
        playSound(ModSounds.GATE_TRAVEL.get(), 1.0f, 1.0f);
        dest.playSound(ModSounds.GATE_TRAVEL.get(), 1.0f, 1.0f);
    }

    /**
     * The far side's iris is shut. Players (and their pets) are thrown back out of the horizon with a
     * warning; anything else is destroyed against the iris, as in the show, unless the config lets it through.
     */
    private void hitIris(List<Entity> travellers, Direction facing, StargateBlockEntity dest) {
        boolean destroy = SGConfig.IRIS_BLOCKS_MOBS.getAsBoolean();
        boolean anyHit = false;
        for (Entity e : travellers) {
            boolean protectedEntity = e instanceof Player
                    || (e instanceof OwnableEntity pet && pet.getOwnerUUID() != null);
            if (protectedEntity || !destroy) {
                if (protectedEntity) {
                    e.setDeltaMovement(GateShape.forward(facing).scale(0.9).add(0, 0.3, 0));
                    e.hurtMarked = true;
                    if (e instanceof Player player) {
                        player.displayClientMessage(Component.translatable("sgcommand.message.iris_closed_remote"), true);
                    }
                    continue;
                }
                // Config allows non-players through a closed iris.
                Direction destFacing = dest.getFacing();
                Vec3 arrive = GateShape.arrivalPoint(dest.getBlockPos(), destFacing);
                if (dest.getLevel() instanceof ServerLevel destLevel) {
                    e.teleportTo(destLevel, arrive.x, arrive.y, arrive.z, Set.of(), destFacing.toYRot(), e.getXRot());
                }
                continue;
            }
            anyHit = true;
            if (e instanceof LivingEntity living) {
                living.kill();
            } else {
                e.discard();
            }
        }
        if (anyHit) {
            dest.playSound(ModSounds.GATE_IRIS_IMPACT.get(), 1.0f, 1.0f);
            playSound(ModSounds.GATE_TRAVEL.get(), 1.0f, 1.0f);
        }
    }

    // ---------------------------------------------------------------- helpers

    private void setState(GateState newState) {
        state = newState;
        stateStart = level != null ? level.getGameTime() : 0;
        sync();
    }

    private void playSound(SoundEvent sound, float volume, float pitch) {
        if (level != null) {
            level.playSound(null, BlockPos.containing(GateShape.center(worldPosition)), sound, SoundSource.BLOCKS, volume, pitch);
        }
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Box around the whole ring plus the kawoosh, used by StargateRenderer for culling. */
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(5, 0, 5).expandTowards(0, 7, 0);
    }

    // ---------------------------------------------------------------- save / sync

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putIntArray("Address", Glyphs.toArray(address));
        tag.putString("State", state.name());
        tag.putLong("StateStart", stateStart);
        tag.putInt("Chevrons", chevrons);
        tag.putInt("ChevronTicks", chevronTicks);
        tag.putBoolean("Outgoing", outgoing);
        tag.putIntArray("Dialing", Glyphs.toArray(dialing));
        tag.putLong("OpenUntil", openUntil);
        tag.putBoolean("HasIris", hasIris);
        tag.putBoolean("IrisClosed", irisClosed);
        tag.putLong("IrisChangedAt", irisChangedAt);
        if (remoteDim != null && remotePos != null) {
            tag.putString("RemoteDim", remoteDim.location().toString());
            tag.putLong("RemotePos", remotePos.asLong());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        address = Glyphs.fromArray(tag.getIntArray("Address"));
        try {
            state = GateState.valueOf(tag.getString("State"));
        } catch (IllegalArgumentException e) {
            state = GateState.IDLE;
        }
        stateStart = tag.getLong("StateStart");
        chevrons = tag.getInt("Chevrons");
        chevronTicks = tag.contains("ChevronTicks") ? Math.max(1, tag.getInt("ChevronTicks")) : CHEVRON_TICKS;
        outgoing = tag.getBoolean("Outgoing");
        dialing = Glyphs.fromArray(tag.getIntArray("Dialing"));
        openUntil = tag.getLong("OpenUntil");
        hasIris = tag.getBoolean("HasIris");
        irisClosed = tag.getBoolean("IrisClosed");
        irisChangedAt = tag.contains("IrisChangedAt") ? tag.getLong("IrisChangedAt") : -1000;
        ResourceLocation dim = tag.contains("RemoteDim") ? ResourceLocation.tryParse(tag.getString("RemoteDim")) : null;
        if (dim != null) {
            remoteDim = ResourceKey.create(Registries.DIMENSION, dim);
            remotePos = BlockPos.of(tag.getLong("RemotePos"));
        } else {
            remoteDim = null;
            remotePos = null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
