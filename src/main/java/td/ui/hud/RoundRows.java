package td.ui.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * How a round's kinds of enemies break into rows: a lane never shares a row with another, and one that needs several
 * splits evenly. Pure.
 *
 * @param rows top to bottom, in lane order; a lane that sends nothing has none
 */
record RoundRows(List<RoundRows.Row> rows) {

    /** The most kinds a row holds with their names under them. */
    static final int NAMED = 6;
    /** The most rows a round takes, unless it has more lanes than that. */
    static final int MOST_ROWS = 3;
    /** The most kinds a row holds with a sentence beside each. */
    private static final int DESCRIBED = 2;

    /**
     * How much a row has room to say of its kinds.
     */
    enum Style {
        /** A sentence beside each. */
        DESCRIBED,
        /** The name and affixes under each. */
        NAMED,
        /** Signs alone: the round holds too many kinds. */
        CROWDED
    }

    /**
     * One row of a lane's kinds.
     *
     * @param lane  the lane's place in the round
     * @param first the first kind's place in its lane
     * @param kinds how many it holds
     * @param style what it says of them
     */
    record Row(int lane, int first, int kinds, Style style) {

        boolean startsLane() {
            return this.first == 0;
        }
    }

    RoundRows {
        rows = List.copyOf(rows);
    }

    /** The rows of a round whose lanes send {@code kinds} kinds each. */
    static RoundRows of(List<Integer> kinds) {
        int most = Math.max(MOST_ROWS, (int) kinds.stream().filter(count -> count > 0).count());
        int perRow = NAMED;
        while (rowsAt(kinds, perRow) > most) {
            perRow++;
        }
        List<Row> rows = new ArrayList<>();
        for (int lane = 0; lane < kinds.size(); lane++) {
            int laneRows = Math.ceilDiv(kinds.get(lane), perRow);
            int first = 0;
            for (int row = 0; row < laneRows; row++) {
                int held = Math.ceilDiv(kinds.get(lane) - first, laneRows - row);
                rows.add(new Row(lane, first, held, perRow > NAMED ? Style.CROWDED : held <= DESCRIBED ? Style.DESCRIBED : Style.NAMED));
                first += held;
            }
        }
        return new RoundRows(rows);
    }

    private static int rowsAt(List<Integer> kinds, int perRow) {
        return kinds.stream().mapToInt(count -> Math.ceilDiv(count, perRow)).sum();
    }
}
