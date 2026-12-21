package td.tower.burst;

import td.tower.upgrade.Mechanic;

import java.util.Optional;

/**
 * What one owned node does to the Burst. A mechanic may change what its passive, its Arc and its hexes are like, and,
 * when it brings an ability, cast it. Every hook does nothing by default, so a mechanic implements only its own.
 */
public interface BurstMechanic extends Mechanic {

    /** What the Burst's fork, Arc and hexes are like, as this mechanic changes them. */
    default BurstSpec refineSpec(BurstSpec spec) {
        return spec;
    }

    /** The spell it brings that the player casts, if it brings one. */
    default Optional<BurstSpell> playerSpell() {
        return Optional.empty();
    }

    /** Casts this mechanic's ability through {@code actions}; whether it found a target and cast. */
    default boolean cast(CastActions actions) {
        return false;
    }
}
