package td.tower.mortar;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.util.TickRate;

/**
 * Aftershock: where a Normal or a Flare shell landed, the ground bursts again a moment later in the same Splash, for a
 * share of the shell's damage and nothing else.
 */
public final class AftershockMechanic implements MortarMechanic {

    private final float share;
    private final int delayTicks;

    /** An aftershock of {@code share} of the shell's damage, {@code delayTicks} after the shell lands. */
    public AftershockMechanic(float share, int delayTicks) {
        this.share = share;
        this.delayTicks = delayTicks;
    }

    @Override
    public MortarSpec refineSpec(MortarSpec spec) {
        return spec.withLanding(spec.landing().withAftershock(this.share, this.delayTicks));
    }

    @Override
    public TermText describe() {
        return TermText.of("where a Normal or a ").plus(TowerTerm.FLARE).plus(" shell lands, the ground bursts again "
                + TermNumbers.seconds(this.delayTicks / TickRate.TICKS_PER_SECOND) + " later in the same ")
                .plus(TowerTerm.SPLASH).plus(" for " + TermNumbers.percent(this.share)
                        + " of the shell's damage; it deals damage only");
    }
}
