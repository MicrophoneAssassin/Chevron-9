package dev.sgcommand.gate;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.util.RandomSource;

/**
 * Gate glyphs. There are 39: glyph 0 is the point of origin (appended automatically when dialing)
 * and glyphs 1..38 make up addresses. An address is 6 distinct glyphs.
 */
public final class Glyphs {
    public static final int COUNT = 39;
    public static final int ORIGIN = 0;
    public static final int ADDRESS_LENGTH = 6;

    private Glyphs() {}

    public static boolean isValidAddress(List<Integer> address) {
        if (address == null || address.size() != ADDRESS_LENGTH) {
            return false;
        }
        for (int g : address) {
            if (g <= ORIGIN || g >= COUNT) {
                return false;
            }
        }
        return address.stream().distinct().count() == ADDRESS_LENGTH;
    }

    public static List<Integer> random(RandomSource random) {
        List<Integer> pool = new ArrayList<>();
        for (int g = 1; g < COUNT; g++) {
            pool.add(g);
        }
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < ADDRESS_LENGTH; i++) {
            out.add(pool.remove(random.nextInt(pool.size())));
        }
        return List.copyOf(out);
    }

    public static String format(List<Integer> address) {
        if (address == null || address.isEmpty()) {
            return "-";
        }
        return address.stream().map(String::valueOf).collect(Collectors.joining("-"));
    }

    public static int[] toArray(List<Integer> address) {
        return address.stream().mapToInt(Integer::intValue).toArray();
    }

    public static List<Integer> fromArray(int[] array) {
        List<Integer> out = new ArrayList<>(array.length);
        for (int g : array) {
            out.add(g);
        }
        return List.copyOf(out);
    }
}
