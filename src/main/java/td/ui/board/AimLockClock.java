package td.ui.board;

import td.tower.spell.AimMark;
import td.ui.paint.MomentLength;
import td.util.ThreadConfined;

import java.util.Optional;

/**
 * How far the lock on the unit an aim takes has closed: it closes on each unit anew, on the wall clock, so it answers the
 * player's hand while the game is paused too (ADR 0056).
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class AimLockClock {

    private static final double CLOSE_SECONDS = MomentLength.BLINK.seconds();

    private Optional<AimMark> held = Optional.empty();
    private double sinceSeconds;

    /** How open the lock on {@code taken} is at {@code nowSeconds}: 1 as it is first aimed at, 0 once held. */
    float next(Optional<AimMark> taken, double nowSeconds) {
        if (!taken.equals(this.held)) {
            this.held = taken;
            this.sinceSeconds = nowSeconds;
        }
        double left = 1 - Math.clamp((nowSeconds - this.sinceSeconds) / CLOSE_SECONDS, 0, 1);
        return (float) (left * left);
    }
}
