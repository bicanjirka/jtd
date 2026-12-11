package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * A thread of sand along an enemy's lane between where it stands and where time turned back puts it, or put it.
 *
 * @param line  the middle of it, from the enemy outward
 * @param width how wide it is at the enemy, in board pixels; it thins to nothing at its far end
 * @param grain how bright the grain at its far end burns, 0 to 1: where the enemy will stand, or stood
 */
public record TimeTailDraw(List<Vec2> line, float width, float grain, float alpha) implements KeeperBossDraw {

    public TimeTailDraw {
        line = List.copyOf(line);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
