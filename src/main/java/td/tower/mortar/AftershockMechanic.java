package td.tower.mortar;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.util.TickRate;

/**
 * An aftershock: where a shell of some kinds landed, the ground bursts again a moment later in the same Splash, for a
 * share of the shell's damage and nothing else.
 */
public final class AftershockMechanic implements MortarMechanic {

    static final int DELAY_TICKS = Math.round(TickRate.TICKS_PER_SECOND);

    private final float share;
    private final boolean heavies;

    private AftershockMechanic(float share, boolean heavies) {
        this.share = share;
        this.heavies = heavies;
    }

    /** An aftershock of {@code share} of the damage of each Normal and Flare. */
    public static AftershockMechanic ofLightShells(float share) {
        return new AftershockMechanic(share, false);
    }

    /** An aftershock of {@code share} of the damage of each Heavy. */
    public static AftershockMechanic ofHeavies(float share) {
        return new AftershockMechanic(share, true);
    }

    @Override
    public MortarSpec refineSpec(MortarSpec spec) {
        LandingSpec landing = spec.landing();
        return spec.withLanding(this.heavies ? landing.withHeavyShock(this.share) : landing.withLightShock(this.share));
    }

    @Override
    public TermText describe() {
        TermText shells = this.heavies ? TermText.of("where a ").plus(TowerTerm.HEAVY_SHELL).plus(" shell")
                : TermText.of("where a Normal or a ").plus(TowerTerm.FLARE).plus(" shell");
        return shells.plus(" lands, the ground bursts again " + TermNumbers.seconds(DELAY_TICKS / TickRate.TICKS_PER_SECOND)
                + " later in the same ").plus(TowerTerm.SPLASH).plus(" for " + TermNumbers.percent(this.share)
                        + " of the shell's damage; it deals damage only");
    }
}
