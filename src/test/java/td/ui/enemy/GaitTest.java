package td.ui.enemy;

import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class GaitTest {

    private static final double BODY_RADIUS = 10;
    private static final Gait USUAL = Gait.of(2, 0);

    /** The steps {@code gait} shows over the stride that starts at {@code from}, looked at in the middle of each. */
    private static List<Integer> stepsShown(Gait gait, double from) {
        double pose = gait.strideLength(BODY_RADIUS) / gait.poses();
        return IntStream.range(0, gait.poses()).mapToObj(i -> gait.stepAt(from + (i + 0.5) * pose, BODY_RADIUS)).toList();
    }

    @Test
    void aStrideWalkedShowsEachPoseOnceInOrder() {
        List<Integer> shown = stepsShown(USUAL.fine(), 0);

        assertThat(shown).isEqualTo(IntStream.range(0, Gait.STEPS).boxed().toList());
    }

    @Test
    void everyStrideShowsTheSamePoses() {
        List<Integer> later = stepsShown(USUAL, 7 * USUAL.strideLength(BODY_RADIUS));

        assertThat(later).isEqualTo(stepsShown(USUAL, 0));
    }

    @Test
    void theUsualPosesAreAmongTheFineOnes() {
        assertThat(stepsShown(USUAL.fine(), 0)).containsAll(stepsShown(USUAL, 0));
    }

    @Test
    void aLargerBodyWalksFartherInAStride() {
        double half = USUAL.strideLength(BODY_RADIUS) / 2;

        assertThat(USUAL.stepAt(2 * half, 2 * BODY_RADIUS)).isEqualTo(USUAL.stepAt(half, BODY_RADIUS));
    }

    @Test
    void aFewOtherPosesTheLookShowsStandInForOneNearestFirst() {
        for (Gait gait : List.of(USUAL, USUAL.fine())) {
            List<Integer> shown = stepsShown(gait, 0);
            for (int step : shown) {
                List<Integer> alike = gait.stepsLike(step).boxed().toList();

                assertThat(alike).isNotEmpty().hasSizeLessThan(gait.poses() / 2).doesNotHaveDuplicates()
                        .isSubsetOf(shown).doesNotContain(step)
                        .isSortedAccordingTo(Comparator.comparingInt(other -> stepsBetween(step, other)));
            }
        }
    }

    /** How far apart two steps are, the shorter way round the stride. */
    private static int stepsBetween(int step, int other) {
        return Math.min(Math.floorMod(other - step, Gait.STEPS), Math.floorMod(step - other, Gait.STEPS));
    }
}
