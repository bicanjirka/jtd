package td.tower.sniper;

import td.tower.upgrade.Mechanic;

import java.util.Optional;

/**
 * A node's spell, as the Sniper casts it once its cost is in: what {@link SniperSpells} asks of a mechanic. Does
 * nothing by default, so a mechanic that brings no spell implements nothing of it.
 */
public interface SniperSpellMechanic extends Mechanic {

    /** Casts the spell it brings, whose cost is in, through {@code casts}: whether its shot fired, which pays the cost. */
    default boolean cast(SniperCasts casts) {
        return false;
    }

    /** The Long Shot it brings, which the player casts, if it brings one. */
    default Optional<LongShot> longShot() {
        return Optional.empty();
    }
}
