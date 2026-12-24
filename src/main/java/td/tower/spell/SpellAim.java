package td.tower.spell;

import td.enemy.EnemyMob;
import td.path.Vec2;

import java.util.Optional;

/**
 * An aim the engine resolved from the player's input: the point aimed at, where a drawn line was pressed, and the enemy
 * a single-unit spell takes, or the one it refuses if none near may be taken.
 */
public record SpellAim(Vec2 at, Optional<Vec2> from, Optional<EnemyMob> enemy) {

    /** An aim at {@code at}, nobody in particular. */
    public static SpellAim at(Vec2 at) {
        return new SpellAim(at, Optional.empty(), Optional.empty());
    }

    /** An aim at {@code enemy}, where it stands now. */
    public static SpellAim on(EnemyMob enemy) {
        return new SpellAim(enemy.position(), Optional.empty(), Optional.of(enemy));
    }

    /** A line drawn from {@code from} toward {@code at}. */
    public static SpellAim drawn(Vec2 from, Vec2 at) {
        return new SpellAim(at, Optional.of(from), Optional.empty());
    }
}
