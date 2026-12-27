package erp.seed;

import java.util.ArrayList;
import java.util.List;

/**
 * Looks random, but is the same in every run, whatever the version of Java. A run after an
 * interrupted one has to continue with the same data.
 */
final class Picks {

    private long state;

    Picks(long seed) {
        state = seed;
    }

    /** From the first number to the last one, with both of them. */
    int between(int first, int last) {
        // SplitMix64.
        state += 0x9E3779B97F4A7C15L;
        var mixed = state;
        mixed = (mixed ^ (mixed >>> 30)) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94D049BB133111EBL;
        mixed ^= mixed >>> 31;
        return first + (int) Long.remainderUnsigned(mixed, last - first + 1);
    }

    <T> T one(List<T> items) {
        return items.get(between(0, items.size() - 1));
    }

    /**
     * Different ones. The first items of the list come more often, as some goods sell better than
     * others.
     */
    <T> List<T> few(List<T> items, int count) {
        var chosen = new ArrayList<Integer>();
        while (chosen.size() < Math.min(count, items.size())) {
            var place = Math.min(between(0, items.size() - 1), between(0, items.size() - 1));
            if (!chosen.contains(place)) {
                chosen.add(place);
            }
        }
        return chosen.stream().map(items::get).toList();
    }
}
