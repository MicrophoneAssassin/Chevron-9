package dev.sgcommand.skill;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;

/** The five v1 skills. Each levels up from use and has its own small perk list. */
public enum Skill {
    MARKSMANSHIP(0xD9A441),
    CLOSE_COMBAT(0xC8553D),
    SURVIVAL(0x6AA84F),
    ENGINEERING(0x4A90D9),
    XENOARCHAEOLOGY(0xA678DE);

    /** Bar colour on the skill screen. */
    public final int color;

    Skill(int color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("sgcommand.skill." + id());
    }

    public Component description() {
        return Component.translatable("sgcommand.skill." + id() + ".desc");
    }

    public List<Perk> perks() {
        return Arrays.stream(Perk.values()).filter(p -> p.skill == this).toList();
    }

    @Nullable
    public static Skill byId(String id) {
        for (Skill s : values()) {
            if (s.id().equals(id)) {
                return s;
            }
        }
        return null;
    }
}
