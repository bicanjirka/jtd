package td.enemy;

import java.util.Optional;

/** What a caster keeps of the rules of its fight, for a trigger that waits on one of them. */
public interface CasterMechanics {

    /** Its mechanic of {@code type}, if it keeps one. */
    <T extends MobMechanic> Optional<T> mechanic(Class<T> type);
}
