package td.tower.scorcher;

import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * A captive gone from its chains and not yet where it was cast: it does nothing until its way there is over, and only
 * then is what it does begun, on what the board holds by then.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class LeavingCaptive implements LooseCaptive {

    static final float AWAY_SECONDS = 0.2f;
    static final int AWAY_TICKS = Math.round(AWAY_SECONDS * TickRate.TICKS_PER_SECOND);

    private final Supplier<Optional<LooseCaptive>> arrival;
    private final LooseMark.Leaving leaving;
    private Optional<LooseCaptive> arrived = Optional.empty();
    private int ticks;

    /** A captive showing as {@code leaving} on its way; {@code arrival} is what it does there, empty if nothing is left to do. */
    LeavingCaptive(LooseMark.Leaving leaving, Supplier<Optional<LooseCaptive>> arrival) {
        this.leaving = leaving;
        this.arrival = arrival;
    }

    @Override
    public boolean act() {
        this.ticks++;
        if (this.ticks <= AWAY_TICKS) {
            return false;
        }
        if (this.arrived.isEmpty()) {
            this.arrived = this.arrival.get();
        }
        return this.arrived.map(LooseCaptive::act).orElse(true);
    }

    @Override
    public LooseMark mark() {
        return this.arrived.map(LooseCaptive::mark).orElseGet(() -> this.leaving.after(this.ticks));
    }
}
