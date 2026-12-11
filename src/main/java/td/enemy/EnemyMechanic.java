package td.enemy;

import td.world.LoadedLevel;

import java.util.Optional;

/** A rule of a boss's fight that remembers how the fight went: each mob of a definition that lists it begins its own. */
public interface EnemyMechanic {

    /** The state one mob of {@code definition}, which enters on lane {@code pathIndex} of {@code level}, keeps of it. */
    MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex);

    /** Whether {@code definition} has all that this works by. */
    default boolean fits(EnemyDefinition definition) {
        return true;
    }

    /** What the sheet of a mob that keeps it says among its abilities, if what it does reads as one. */
    default Optional<AbilityEntry> entry() {
        return Optional.empty();
    }
}
