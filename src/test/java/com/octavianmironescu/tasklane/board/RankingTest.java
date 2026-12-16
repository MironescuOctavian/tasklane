package com.octavianmironescu.tasklane.board;

import static com.octavianmironescu.tasklane.board.Ranking.GAP;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

class RankingTest {

    @Test
    void firstItemInEmptyListGetsOneGap() {
        assertThat(Ranking.between(null, null)).hasValue(GAP);
    }

    @Test
    void appendGoesOneGapAfterTheLastItem() {
        assertThat(Ranking.between(3 * GAP, null)).hasValue(4 * GAP);
    }

    @Test
    void prependGoesOneGapBeforeTheFirstItem() {
        assertThat(Ranking.between(null, GAP)).hasValue(0L);
    }

    @Test
    void insertTakesTheMidpoint() {
        assertThat(Ranking.between(100L, 200L)).hasValue(150L);
    }

    @Test
    void adjacentNeighboursLeaveNoRoom() {
        assertThat(Ranking.between(5L, 6L)).isEmpty();
        assertThat(Ranking.between(5L, 5L)).isEmpty();
    }

    @Test
    void repeatedInsertsIntoTheSameSlotEventuallyNeedARenumber() {
        long before = GAP;
        long after = 2 * GAP;
        int inserts = 0;
        OptionalLong next;
        while ((next = Ranking.between(before, after)).isPresent()) {
            after = next.getAsLong();
            inserts++;
        }
        assertThat(inserts).isEqualTo(16);
    }

    @Test
    void renumberingSpacesItemsEvenly() {
        assertThat(Ranking.evenlySpaced(0)).isEqualTo(GAP);
        assertThat(Ranking.evenlySpaced(2)).isEqualTo(3 * GAP);
    }
}
