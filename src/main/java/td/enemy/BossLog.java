package td.enemy;

import td.result.BossRow;

import java.util.ArrayList;
import java.util.List;

/**
 * How the Boss fights of the level ended, one row a fight, in the order they did. Only the game loop notes one; the rows
 * are one list replaced whole, so any thread may read it.
 */
public final class BossLog {

    private volatile List<BossRow> rows = List.of();

    void note(BossRow row) {
        List<BossRow> more = new ArrayList<>(this.rows);
        more.add(row);
        this.rows = List.copyOf(more);
    }

    public List<BossRow> rows() {
        return this.rows;
    }

    /** Takes up a saved game's rows in place of these. */
    public void restore(List<BossRow> saved) {
        this.rows = List.copyOf(saved);
    }

    public void clear() {
        this.rows = List.of();
    }
}
