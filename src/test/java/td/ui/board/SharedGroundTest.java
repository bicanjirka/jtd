package td.ui.board;

import org.junit.jupiter.api.Test;
import td.path.ArcLengthPath;
import td.path.Path;
import td.path.Vec2;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class SharedGroundTest {

    private static final int SCALE = 10;
    /** A lane across the board, on the row 5. */
    private static final Path FIRST = new Path(List.of(new Vec2(5, 55), new Vec2(205, 55)));

    @Test
    void aLaterLaneIsUnmarkedOnlyWhereItRunsOnAnEarlierLanesGroundTheSameWay() {
        Path joining = new Path(List.of(new Vec2(105, 5), new Vec2(105, 55), new Vec2(205, 55)));

        List<List<ArcLengthPath.Span>> shared = SharedGround.of(List.of(FIRST, joining), SCALE);

        assertThat(shared.get(0)).isEmpty();
        assertThat(shared.get(1)).singleElement().satisfies(span -> {
            assertThat(span.from()).isCloseTo(50, within(0.5 * SCALE));
            assertThat(span.to()).isEqualTo(150);
        });
    }

    @Test
    void aLaneThatOnlyCrossesAnEarlierOneKeepsItsMarksAndSoDoesOneThatRunsAgainstIt() {
        Path crossing = new Path(List.of(new Vec2(105, 5), new Vec2(105, 105)));
        Path against = new Path(List.of(new Vec2(205, 55), new Vec2(5, 55)));

        List<List<ArcLengthPath.Span>> shared = SharedGround.of(List.of(FIRST, crossing, against), SCALE);

        assertThat(shared).allSatisfy(spans -> assertThat(spans).isEmpty());
    }

    @Test
    void aLaneBesideAnEarlierOneButOffItsGroundKeepsItsMarks() {
        Path beside = new Path(List.of(new Vec2(5, 65), new Vec2(205, 65)));

        List<List<ArcLengthPath.Span>> shared = SharedGround.of(List.of(FIRST, beside), SCALE);

        assertThat(shared.get(1)).isEmpty();
    }
}
