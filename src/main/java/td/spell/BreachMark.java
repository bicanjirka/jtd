package td.spell;

import td.enemy.EnemyMob;
import td.path.PathPose;
import td.path.Vec2;

import java.util.List;

/**
 * One breach, for the board: where the floor opened and how wide, each enemy it took, and the tick it opened on.
 *
 * @param radius in board pixels
 */
public record BreachMark(Vec2 at, float radius, List<Taken> taken, int from) implements LevelSpellMark {

    public BreachMark {
        taken = List.copyOf(taken);
    }

    /** The tick its enemies are back on. */
    public int until() {
        return this.from + BreachSpell.AWAY_TICKS;
    }

    /**
     * One enemy the floor took: where it stood, and where and facing which way it walks in again, the start of its own
     * lane as that ran when it went. It stays among the enemies while it is away.
     */
    public record Taken(EnemyMob enemy, Vec2 stood, PathPose back) {
    }
}
