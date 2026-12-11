package td.enemy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.board.BoardGeometry;
import td.path.Path;
import td.path.PathColor;
import td.path.Vec2;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class HauntedWayTest {

    private static final int CELL = 10;
    private static final int CELLS = 4;
    private static final double STRETCH = CELL * CELLS;

    private final Way way = Way.haunting(CELLS, 1);

    @ParameterizedTest
    @ValueSource(ints = {1, 4, 5, 9, 16, 19, 30})
    void aLoneLaneIsWalkedWholeEachStretchOnceFromItsHeadToItsFinish(int stretches) {
        List<Integer> walked = numbersOn(0, this.way.stretchesOn(level(lane(0, stretches)), 0));

        assertThat(walked).containsExactlyInAnyOrderElementsOf(IntStream.range(0, stretches).boxed().toList());
        assertThat(walked.getFirst()).isZero();
        assertThat(walked.getLast()).isEqualTo(stretches - 1);
    }

    @Test
    void ofEveryOtherLaneAllIsWalkedButItsFinish() {
        LoadedLevel level = level(lane(0, 9.4), lane(300, 2), lane(600, 5.5));

        List<HauntedStretch> walked = this.way.stretchesOn(level, 1);

        assertThat(numbersOn(0, walked)).containsExactlyInAnyOrder(0, 1, 2, 3, 4, 5, 6, 7);
        assertThat(numbersOn(1, walked)).containsExactly(0, 1);
        assertThat(numbersOn(2, walked)).containsExactlyInAnyOrder(0, 1, 2, 3);
        assertThat(walked.getFirst().lane()).isEqualTo(1);
        assertThat(walked.getLast()).matches(finish -> finish.lane() == 1 && finish.ground().to() == 2 * STRETCH);
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 5, 6, 7, 9, 12, 16, 17, 19, 24, 31})
    void noStretchFollowsTheOneItGoesOnFrom(int stretches) {
        assertThat(jumps(this.way.stretchesOn(level(lane(0, stretches)), 0))).allMatch(jump -> jump > 1);
        // The second lane takes over where the first ends, and the third ends where the first begins.
        LoadedLevel several = level(lane(0, stretches), new Path(List.of(new Vec2(stretches * STRETCH, 0),
                new Vec2(stretches * STRETCH, 5 * STRETCH))), new Path(List.of(new Vec2(0, 7 * STRETCH), new Vec2(0, 0))));
        assertThat(jumps(this.way.stretchesOn(several, 0))).allMatch(jump -> jump > 1);
    }

    @Test
    void itNeverReachesTheExitOfAnotherLane() {
        LoadedLevel level = level(lane(0, 8), lane(300, 3.9));
        Vec2 exit = level.pathAt(1).points().getLast();

        assertThat(this.way.courseOn(level, 0).orElseThrow().nearest(exit.x(), exit.y()).distance())
                .isGreaterThanOrEqualTo(STRETCH);
    }

    /** How far, in cells, each stretch begins from where the one before ended. */
    private static List<Double> jumps(List<HauntedStretch> walked) {
        return IntStream.range(1, walked.size()).mapToObj(i -> {
            Vec2 from = walked.get(i - 1).end();
            Vec2 to = walked.get(i).start();
            return Math.hypot(to.x() - from.x(), to.y() - from.y()) / CELL;
        }).toList();
    }

    private static List<Integer> numbersOn(int lane, List<HauntedStretch> walked) {
        return walked.stream().filter(stretch -> stretch.lane() == lane)
                .map(stretch -> (int) Math.round(stretch.ground().from() / STRETCH)).toList();
    }

    /** A straight lane of {@code stretches}. */
    private static Path lane(double y, double stretches) {
        return new Path(List.of(new Vec2(0, y), new Vec2(stretches * STRETCH, y)));
    }

    private static LoadedLevel level(Path... lanes) {
        LoadedLevel none = LoadedLevel.none();
        return new LoadedLevel(none.cells(), BoardGeometry.of(CELL, 200, 200),
                Arrays.stream(lanes).map(lane -> new PathRuntime(lane, List.of(), PathColor.DEFAULT)).toList(), none.catalog());
    }
}
