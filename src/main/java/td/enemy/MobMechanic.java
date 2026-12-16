package td.enemy;

import td.damage.AttackOrigin;
import td.world.GameWorld;

import java.util.Optional;

/** What one mob keeps of one {@link EnemyMechanic}. The frame build reads it; the mob alone moves it on. */
public interface MobMechanic {

    /** Once per live tick of {@code mob}, after it walked and before its abilities, whatever holds it. */
    default void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
    }

    /**
     * Once per tick {@code mob} lies dead and still listed, from the tick after the one that showed it died: for what its
     * rule does once a standstill at its death is over.
     */
    default void lies(DefinedEnemyMob mob, GameWorld world, int gameTime) {
    }

    /** {@code attacker} took {@code units} off {@code mob} or its shield. */
    default void hurtBy(DefinedEnemyMob mob, AttackOrigin attacker, int units) {
    }

    /** Whether a rewind another enemy casts turns back the health of its mob now, though the mob's rank keeps that out. */
    default boolean letsOthersRestore() {
        return false;
    }

    /** What the sheet of {@code mob} says of it among its traits. */
    default Optional<TraitEntry> traitEntry(DefinedEnemyMob mob) {
        return Optional.empty();
    }
}
