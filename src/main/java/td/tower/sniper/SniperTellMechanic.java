package td.tower.sniper;

import td.enemy.EnemyMob;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * What a node lets the rifle show of the enemy it aims at: what {@link SniperTells} asks of a mechanic. Every answer is
 * none by default, so a mechanic implements only its own.
 */
public interface SniperTellMechanic {

    /** Whether it singles {@code target} out, which the rifle shows while it aims there. */
    default boolean hunts(EnemyMob target) {
        return false;
    }

    /** How full the Grudge it holds is, 0..1, for the rifle to show; empty for a mechanic that holds none. */
    default OptionalDouble grudgeShare() {
        return OptionalDouble.empty();
    }

    /** The execute it owns and how many it has killed, for the rifle to show; empty for a mechanic that executes none. */
    default Optional<ExecutionTally> executions() {
        return Optional.empty();
    }
}
