package com.octavianmironescu.tasklane.board;

import java.util.OptionalLong;

/**
 * Ordering with gaps, so moving a card usually updates one row instead of renumbering a column.
 *
 * <p>Items get positions GAP, 2*GAP, 3*GAP and so on. An item dropped between two others takes the
 * midpoint. When neighbours end up adjacent (no integer left between them, which takes about 16
 * moves into the same slot), the caller renumbers that column once.
 */
public final class Ranking {

    public static final long GAP = 1L << 16;

    private Ranking() {
    }

    /**
     * A position strictly between {@code before} and {@code after}. Either may be null, meaning
     * "start of the list" or "end of the list". Empty when there is no room left.
     */
    public static OptionalLong between(Long before, Long after) {
        if (before == null && after == null) {
            return OptionalLong.of(GAP);
        }
        if (before == null) {
            return OptionalLong.of(after - GAP);
        }
        if (after == null) {
            return OptionalLong.of(before + GAP);
        }
        if (after - before < 2) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(before + (after - before) / 2);
    }

    /** Position of the item at {@code index} after renumbering a list. */
    public static long evenlySpaced(int index) {
        return GAP * (index + 1L);
    }
}
