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

    /** What the aftershock deals, a share of the shell's damage. */
    public static final float SHARE = 0.75f;
    public static final int DELAY_TICKS = Math.round(TickRate.TICKS_PER_SECOND * 1f);

    @Override
    public MortarSpec refineSpec(MortarSpec spec) {
        return spec.withLanding(spec.landing().withAftershock(SHARE, DELAY_TICKS));
    }

    @Override
    public TermText describe() {
        return TermText.of("where a Normal or a ").plus(TowerTerm.FLARE).plus(" shell lands, the ground bursts again "
                + TermNumbers.seconds(DELAY_TICKS / TickRate.TICKS_PER_SECOND) + " later in the same ")
                .plus(TowerTerm.SPLASH).plus(" for " + TermNumbers.percent(SHARE)
                        + " of the shell's damage; it deals damage only");
    }
}
