package td.enemy;

import td.path.ArcLengthPath;
import td.world.LoadedLevel;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * How an enemy walks the level: the course it takes from the lane it entered on to its exit. A course of several pieces
 * stays as it was when its lane changes in play.
 */
public interface Way {

    /** The course of one that entered on lane {@code pathIndex}; empty where that is no more than a spot. */
    Optional<ArcLengthPath> courseOn(LoadedLevel level, int pathIndex);

    /** The stretches of its course that it may haunt, in the order it walks them; none for most. */
    default List<HauntedStretch> stretchesOn(LoadedLevel level, int pathIndex) {
        return List.of();
    }

    /** Whether its course has any such stretches. */
    default boolean haunts() {
        return false;
    }

    /** How long it is off the board between one piece of its course and the next. */
    int goneTicks();

    /** Its lane, once. */
    static Way lane() {
        return new Laps(1, 1);
    }

    /** Its lane, {@code count} times over, off the board for {@code goneTicks} between laps. */
    static Way laps(int count, int goneTicks) {
        return new Laps(count, goneTicks);
    }

    /** Every lane in stretches of about {@code cells}, as {@link HauntedWay} says, off the board for {@code goneTicks} between them. */
    static Way haunting(float cells, int goneTicks) {
        return new HauntedWay(cells, goneTicks);
    }

    /** Its lane, {@code count} times over. */
    record Laps(int count, int goneTicks) implements Way {

        public Laps {
            if (count < 1 || goneTicks < 1) {
                throw new IllegalArgumentException("No way to walk: " + count + " laps, " + goneTicks + " ticks between them");
            }
        }

        @Override
        public Optional<ArcLengthPath> courseOn(LoadedLevel level, int pathIndex) {
            Optional<ArcLengthPath> lane = level.laneAt(pathIndex).course();
            return this.count == 1 ? lane : lane.map(once ->
                    ArcLengthPath.stitched(Collections.nCopies(this.count, ArcLengthPath.Stretch.whole(once))));
        }
    }
}
