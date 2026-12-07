package td.enemy;

import java.util.List;

/**
 * What landed since the feed was last drained.
 *
 * @param hits     every hit, in the order it landed
 * @param periodic the periodic damage per enemy, in the order each enemy first took some
 * @param missed   how many hits, or enemies under periodic damage, a full feed dropped
 */
public record LandedDamage(List<LandedHit> hits, List<PeriodicLanding> periodic, int missed) {

    private static final LandedDamage NONE = new LandedDamage(List.of(), List.of(), 0);

    public LandedDamage {
        hits = List.copyOf(hits);
        periodic = List.copyOf(periodic);
    }

    /** Nothing landed. */
    public static LandedDamage none() {
        return NONE;
    }

    public boolean isNone() {
        return this.hits.isEmpty() && this.periodic.isEmpty() && this.missed == 0;
    }
}
