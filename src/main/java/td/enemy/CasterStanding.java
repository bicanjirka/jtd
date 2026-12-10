package td.enemy;

import java.util.OptionalInt;

/** How a caster stands this tick, for a trigger that waits on a level, an idle spell, its kin or a phase. */
public interface CasterStanding {

    /** Current health over max health, in {@code [0, 1]}. */
    float healthFraction();

    /** {@code 0} on the tick a hit landed. */
    int ticksSinceLastHit();

    /** Whether any enemy of {@code definitionId} is on the board and not dead, this mob aside. */
    boolean kinAlive(String definitionId);

    /**
     * Ticks since the latest kill of an enemy of {@code definitionId} within {@code radiusCells} of it, as each fallen
     * one has seen its own death; empty if none lies there.
     */
    OptionalInt ticksSinceKinFellWithin(String definitionId, float radiusCells);

    /** The phase of its fight it has reached, the first being 0; one that fights in none stays in it. */
    int phaseReached();
}
