package td.spell;

import td.enemy.EnemyMob;
import td.enemy.WallErrands;
import td.util.TickRate;

import java.util.List;

/**
 * One wall of honey, for the board: it comes down from the board's top over everything west of {@code edge}, with whom it
 * has taken so far.
 *
 * @param edge  in board pixels, as {@code foot} is, where it ends
 * @param speed pixels a tick
 * @param from  the tick it was cast on
 */
public record HoneyMark(float edge, float foot, float speed, List<Dragged> dragged, int from) implements LevelSpellMark {

    /** How long the wall stays on the board's record once its front is at the foot. */
    private static final int LINGER_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);

    public HoneyMark {
        dragged = List.copyOf(dragged);
    }

    /** A wall let down on tick {@code from} that has taken nobody yet. */
    static HoneyMark letDown(float edge, float foot, float speed, int from) {
        return new HoneyMark(edge, foot, speed, List.of(), from);
    }

    /** This wall having taken {@code all} so far. */
    HoneyMark withDragged(List<Dragged> all) {
        return new HoneyMark(this.edge, this.foot, this.speed, all, this.from);
    }

    /** How far down its front is on {@code tick}. */
    public double frontAt(double tick) {
        return (tick - this.from) * this.speed;
    }

    /** The tick its front is at the foot on. */
    public int until() {
        return this.from + (int) Math.ceil(this.foot / this.speed);
    }

    /** The tick the last of its honey has run off on. */
    public int goneBy() {
        return this.until() + LINGER_TICKS;
    }

    /** One enemy it took, its way down, and from and until when it is away. */
    public record Dragged(EnemyMob enemy, WallErrands.Drop way, int from, int until) {
    }
}
