package td.tower.aerie;

import td.tower.upgrade.Mechanic;

/**
 * What one owned node does to the Aerie. A mechanic reshapes the spec the tower reads whenever it loads, launches or
 * lands a missile, and, when it brings a spell, casts it; it does nothing by default, so a mechanic implements only
 * its own.
 */
public interface AerieMechanic extends Mechanic {

    default AerieSpec refineSpec(AerieSpec spec) {
        return spec;
    }

    /**
     * Casts this mechanic's spell through {@code actions}; whether it found a target and cast. The same call tries it
     * first through actions that only say whether its target is there, so it asks nothing but {@code actions}.
     */
    default boolean cast(SpellActions actions) {
        return false;
    }
}
