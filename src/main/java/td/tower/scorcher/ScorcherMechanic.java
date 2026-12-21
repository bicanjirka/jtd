package td.tower.scorcher;

import td.tower.upgrade.Mechanic;


/**
 * What one owned node does to the Scorcher. A mechanic reshapes the spec the tower reads whenever it aims
 * or fires; it does nothing by default, so a mechanic implements only its own.
 */
public interface ScorcherMechanic extends Mechanic {

    default ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec;
    }

    /** The tower's tank holds {@code fuel} this turn: an ability its captive casts costs what that captive's does. */
    default void serve(ScorcherFuel fuel) {
    }

    /** The stream drew {@code fuel} from the tank at {@code gameTime}: what its ability earns by it. */
    default void burned(float fuel, int gameTime) {
    }

    /** Whether its ability, once its cost is in, breaks the captive loose. */
    default boolean breaksLoose() {
        return false;
    }

}
