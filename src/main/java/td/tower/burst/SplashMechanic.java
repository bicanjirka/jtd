package td.tower.burst;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/**
 * Splash: the stone bursts where it lands. It names what every Burst does from the start; the burst itself is how the
 * tower lands a stone, so the tower holds no check for it.
 */
public final class SplashMechanic implements BurstMechanic {

    /** What the edge of a blast deals, a share of its core's damage. */
    public static final float EDGE_SHARE = 0.5f;

    @Override
    public TermText describe() {
        return TermText.of("every stone bursts in a ").plus(TowerTerm.SPLASH).plus(" where it lands: every enemy within "
                + "its blast edge takes " + TermNumbers.percent(EDGE_SHARE) + " of its hit, every enemy within its "
                + "blast radius all of it");
    }
}
