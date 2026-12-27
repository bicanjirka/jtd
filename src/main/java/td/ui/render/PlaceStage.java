package td.ui.render;

import td.board.GroundMotif;
import td.path.Path;
import td.path.Vec2;

import java.util.List;

/**
 * How far the place a finished level lies in has come: all that its ground's still relief is cut from.
 *
 * @param lanes  the lanes as authored, which the relief keeps clear of, however a fight turns them
 * @param marks  where the level's sign marks the ground, in board pixels: what lightning strikes, what sand falls on
 * @param past   how many of the level's {@code rounds} are over, as far as its ground tells them apart
 * @param opened whether the boss of the level's sign is past, whose fall opens the ground of a level that has one before its end
 */
public record PlaceStage(GroundMotif motif, List<Path> lanes, List<Vec2> marks, int past, int rounds, boolean opened) {

    public PlaceStage {
        lanes = List.copyOf(lanes);
        marks = List.copyOf(marks);
    }

    /** How far the level has got, from 0 before its first round to 1 after its last. */
    public double grown() {
        return this.rounds == 0 ? 0 : (double) this.past / this.rounds;
    }
}
