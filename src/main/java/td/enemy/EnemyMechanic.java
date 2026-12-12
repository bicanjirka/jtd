package td.enemy;

import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;

/** A rule of a boss's fight that remembers how the fight went: each mob of a definition that lists it begins its own. */
public interface EnemyMechanic {

    /** The state one mob of {@code definition}, which enters on lane {@code pathIndex} of {@code level}, keeps of it. */
    MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex);

    /** Whether {@code definition} has all that this works by. */
    default boolean fits(EnemyDefinition definition) {
        return true;
    }

    /** The ids of the enemies it may bring onto the board, so the catalogue can check them as it checks an ability's. */
    default List<String> brings() {
        return List.of();
    }

    /** Where the squads a mob that keeps it calls come in, said on its sheet, if not where its lane begins. */
    default Optional<String> squadsCome() {
        return Optional.empty();
    }

    /** What the sheet of a mob that keeps it says among its abilities, if what it does reads as one. */
    default Optional<AbilityEntry> entry() {
        return Optional.empty();
    }
}
