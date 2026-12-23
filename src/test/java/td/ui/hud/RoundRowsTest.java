package td.ui.hud;

import org.junit.jupiter.api.Test;
import td.ui.hud.RoundRows.Row;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RoundRowsTest {

    @Test
    void everyKindOfEveryLaneStandsInExactlyOneRow() {
        for (int first = 0; first <= 40; first++) {
            for (int second = 0; second <= 40; second++) {
                RoundRows rows = RoundRows.of(List.of(first, second));

                assertThat(kindsOf(rows, 0)).as("%d and %d", first, second).isEqualTo(first);
                assertThat(kindsOf(rows, 1)).as("%d and %d", first, second).isEqualTo(second);
            }
        }
    }

    /** The kinds of {@code lane} its rows hold, each row starting where the one above it ended. */
    private static int kindsOf(RoundRows rows, int lane) {
        int held = 0;
        for (Row row : rows.rows()) {
            if (row.lane() == lane) {
                assertThat(row.first()).isEqualTo(held);
                held += row.kinds();
            }
        }
        return held;
    }

    @Test
    void aLaneTooLongForOneRowSplitsEvenly() {
        RoundRows rows = RoundRows.of(List.of(RoundRows.NAMED + 1));

        assertThat(rows.rows()).extracting(Row::kinds).containsExactly(4, 3);
        assertThat(rows.rows()).extracting(Row::style).containsOnly(RoundRows.Style.NAMED);
    }

    @Test
    void aRoundOfTooManyKindsLosesItsWordsRatherThanTakeMoreRows() {
        RoundRows rows = RoundRows.of(List.of(RoundRows.NAMED * RoundRows.MOST_ROWS + 1));

        assertThat(rows.rows()).extracting(Row::style).containsOnly(RoundRows.Style.CROWDED);
        assertThat(rows.rows()).hasSize(RoundRows.MOST_ROWS);
    }

    @Test
    void lanesNeverShareARowHoweverManyThereAre() {
        assertThat(RoundRows.of(Collections.nCopies(5, 1)).rows()).extracting(Row::lane).containsExactly(0, 1, 2, 3, 4);
    }
}
