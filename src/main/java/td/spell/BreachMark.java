package td.spell;

import td.path.Vec2;

import java.util.List;

/**
 * One breach, for the board: where the floor opened and how wide, where each enemy it took stood, and the ticks it
 * opened on.
 *
 * @param radius in board pixels
 */
public record BreachMark(Vec2 at, float radius, List<Vec2> taken, int from) {

    public BreachMark {
        taken = List.copyOf(taken);
    }

    /** The tick its enemies are back on. */
    public int until() {
        return this.from + BreachSpell.AWAY_TICKS;
    }
}
