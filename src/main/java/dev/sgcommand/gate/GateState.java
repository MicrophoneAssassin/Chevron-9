package dev.sgcommand.gate;

import java.util.Locale;

import net.minecraft.network.chat.Component;

public enum GateState {
    IDLE,
    /** Chevrons are locking one by one. */
    DIALING,
    /** The final chevron would not lock (bad address, busy or missing gate). */
    FAILED,
    /** Wormhole forming: the unstable vortex ("kawoosh"). */
    OPENING,
    OPEN,
    CLOSING;

    public boolean hasHorizon() {
        return this == OPENING || this == OPEN || this == CLOSING;
    }

    public Component displayName() {
        return Component.translatable("sgcommand.gate.state." + name().toLowerCase(Locale.ROOT));
    }

    public static GateState byOrdinal(int ordinal) {
        GateState[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : IDLE;
    }
}
