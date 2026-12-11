package td;

import td.enemy.PhaseTurn;
import td.util.ThreadConfined;

import java.util.function.ToDoubleFunction;

/**
 * Carries a boss's turn through on the wall clock, so the game stands still as long at every speed (ADR 0045).
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class Standstill {

    private final PhaseTurn turn;
    private final ToDoubleFunction<PhaseTurn.Occasion> seconds;

    /** Which of the turns begun it carries through. */
    private int carried;
    private double since;
    private double length;

    /** @param seconds how long the game stands still for an occasion; for several at once, as long as the longest */
    public Standstill(PhaseTurn turn, ToDoubleFunction<PhaseTurn.Occasion> seconds) {
        this.turn = turn;
        this.seconds = seconds;
    }

    /** Whether no tick may run. */
    public boolean isOn() {
        return this.turn.isOn();
    }

    /** Takes the turn on to {@code nowSeconds}; the first time since it began is its start. */
    public void advance(double nowSeconds) {
        if (!this.isOn()) {
            return;
        }
        if (this.carried != this.turn.begun()) {
            this.carried = this.turn.begun();
            this.since = nowSeconds;
            this.length = this.turn.occasions().stream().mapToDouble(this.seconds).reduce(0, Math::max);
        }
        this.turn.reach((float) Math.min(1, (nowSeconds - this.since) / this.length));
    }
}
