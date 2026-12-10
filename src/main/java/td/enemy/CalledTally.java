package td.enemy;

import td.enemy.EnemyInspection.Fate;

/**
 * What became of the bodies one mob called, counted as they come and as they end: the roster's list of them only grows
 * while the wave lasts.
 *
 * @param called how many it has called in all
 * @param alive  how many of them live
 * @param killed how many were killed, a leak not among them
 */
public record CalledTally(int called, int alive, int killed) {

    private static final CalledTally NONE = new CalledTally(0, 0, 0);

    public static CalledTally none() {
        return NONE;
    }

    CalledTally withOneMore() {
        return new CalledTally(this.called + 1, this.alive + 1, this.killed);
    }

    CalledTally withOneEnded(Fate how) {
        return new CalledTally(this.called, this.alive - 1, this.killed + (how == Fate.KILLED ? 1 : 0));
    }
}
