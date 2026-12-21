package td.tower.aerie;

import td.tower.upgrade.Mechanic;

import java.util.Optional;

/**
 * What one owned node does to the Aerie. A mechanic reshapes the spec the tower reads whenever it loads, launches or
 * lands a missile, and, when it brings a spell, tells what that spell is; it does nothing by default, so a mechanic
 * implements only its own.
 */
public interface AerieMechanic extends Mechanic {

    default AerieSpec refineSpec(AerieSpec spec) {
        return spec;
    }

    /** Tells {@code actions} what this mechanic's spell is, and gives back their answer; none without a spell. */
    default <R> Optional<R> spell(SpellActions<R> actions) {
        return Optional.empty();
    }
}
