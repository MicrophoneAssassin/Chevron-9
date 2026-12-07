package dev.sgcommand.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A player's skills: total XP per skill, bought perk ranks, and the planets they have been to
 * (first visits give Xenoarchaeology XP). Stored on the player as a data attachment that survives death.
 */
public final class PlayerSkills {
    public static final Codec<PlayerSkills> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("xp", Map.of()).forGetter(PlayerSkills::xpMap),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("perks", Map.of()).forGetter(PlayerSkills::perkMap),
            Codec.STRING.listOf().optionalFieldOf("visited", List.of()).forGetter(s -> new ArrayList<>(s.visited))
    ).apply(i, PlayerSkills::fromMaps));

    public static final StreamCodec<ByteBuf, PlayerSkills> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    private final EnumMap<Skill, Double> xp = new EnumMap<>(Skill.class);
    private final EnumMap<Perk, Integer> ranks = new EnumMap<>(Perk.class);
    private final Set<String> visited = new LinkedHashSet<>();

    public PlayerSkills() {}

    private static PlayerSkills fromMaps(Map<String, Double> xp, Map<String, Integer> perks, List<String> visited) {
        PlayerSkills s = new PlayerSkills();
        xp.forEach((id, v) -> {
            Skill skill = Skill.byId(id);
            if (skill != null) {
                s.xp.put(skill, Math.max(0, v));
            }
        });
        perks.forEach((id, r) -> {
            Perk perk = Perk.byId(id);
            if (perk != null && r > 0) {
                s.ranks.put(perk, Math.min(Perk.MAX_RANK, r));
            }
        });
        s.visited.addAll(visited);
        return s;
    }

    private Map<String, Double> xpMap() {
        Map<String, Double> m = new HashMap<>();
        xp.forEach((k, v) -> m.put(k.id(), v));
        return m;
    }

    private Map<String, Integer> perkMap() {
        Map<String, Integer> m = new HashMap<>();
        ranks.forEach((k, v) -> m.put(k.id(), v));
        return m;
    }

    public double xp(Skill skill) {
        return xp.getOrDefault(skill, 0.0);
    }

    public void setXp(Skill skill, double value) {
        xp.put(skill, Math.max(0, value));
    }

    public int level(Skill skill, int cap) {
        return SkillMath.level(xp(skill), cap);
    }

    public int rank(Perk perk) {
        return ranks.getOrDefault(perk, 0);
    }

    public void setRank(Perk perk, int rank) {
        if (rank <= 0) {
            ranks.remove(perk);
        } else {
            ranks.put(perk, Math.min(Perk.MAX_RANK, rank));
        }
    }

    public int spentPoints(Skill skill) {
        int spent = 0;
        for (Perk p : skill.perks()) {
            spent += rank(p);
        }
        return spent;
    }

    public int freePoints(Skill skill, int cap) {
        return Math.max(0, SkillMath.points(level(skill, cap)) - spentPoints(skill));
    }

    /** Records a visit; returns true if this is the first one. */
    public boolean visit(String placeId) {
        return visited.add(placeId);
    }

    public void resetAll() {
        xp.clear();
        ranks.clear();
    }
}
