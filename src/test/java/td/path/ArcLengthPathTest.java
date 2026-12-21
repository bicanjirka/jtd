package td.path;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ArcLengthPathTest {

    @Test
    void onlyTheWalkedStretchCountsAsPassingNearAPoint() {
        ArcLengthPath path = ArcLengthPath.of(new Path(List.of(new Vec2(0, 0), new Vec2(100, 0), new Vec2(100, 100))))
                .orElseThrow();

        assertThat(path.passesWithin(30, 10, 15, 0, 100)).isTrue();
        assertThat(path.passesWithin(30, 10, 15, 60, 200)).isFalse();
        assertThat(path.passesWithin(110, 80, 15, 150, 200)).isTrue();
        assertThat(path.passesWithin(110, 80, 15, 0, 150)).isFalse();
    }

    @Test
    void aPathRoundACornerInsideACircleRunsInItAsOneStretch() {
        ArcLengthPath path = ArcLengthPath.of(new Path(List.of(new Vec2(0, 0), new Vec2(100, 0), new Vec2(100, 100))))
                .orElseThrow();

        List<ArcLengthPath.Span> spans = path.spansWithin(100, 0, 10);

        assertThat(spans).hasSize(1);
        assertThat(spans.getFirst().from()).isCloseTo(90, within(1e-9));
        assertThat(spans.getFirst().to()).isCloseTo(110, within(1e-9));
    }

    @Test
    void aPathThatCrossesACircleTwiceRunsInItTwiceInTheOrderItWalksAndOneThatPassesByNever() {
        ArcLengthPath path = ArcLengthPath.of(new Path(List.of(new Vec2(0, 0), new Vec2(100, 0), new Vec2(100, 40),
                new Vec2(0, 40)))).orElseThrow();

        List<ArcLengthPath.Span> spans = path.spansWithin(50, 20, 25);

        assertThat(spans).hasSize(2);
        assertThat(spans.get(0).from()).isCloseTo(35, within(1e-9));
        assertThat(spans.get(0).to()).isCloseTo(65, within(1e-9));
        assertThat(spans.get(1).from()).isCloseTo(175, within(1e-9));
        assertThat(spans.get(1).to()).isCloseTo(205, within(1e-9));
        assertThat(path.spansWithin(50, 80, 25)).isEmpty();
    }

    @Test
    void aPathWithFewerThanTwoPointsHasNoArcLength() {
        Path path = new Path(List.of(new Vec2(5, 5)));

        assertThat(ArcLengthPath.of(path)).isEmpty();
    }

    @Test
    void aPathWithZeroTotalLengthHasNoArcLength() {
        Path path = new Path(List.of(new Vec2(5, 5), new Vec2(5, 5)));

        assertThat(ArcLengthPath.of(path)).isEmpty();
    }

    @Test
    void totalLengthIsTheSumOfEuclideanSegmentLengths() {
        Path path = new Path(List.of(new Vec2(5, 5), new Vec2(8, 9)));

        ArcLengthPath arcLengthPath = ArcLengthPath.of(path).orElseThrow();

        assertThat(arcLengthPath.totalLength()).isEqualTo(5.0);
    }

    @Test
    void poseAtZeroIsTheFirstPointFacingTheFirstSegment() {
        Path path = new Path(List.of(new Vec2(5, 5), new Vec2(15, 5)));

        PathPose pose = ArcLengthPath.of(path).orElseThrow().poseAt(0);

        assertThat(pose.position()).isEqualTo(new Vec2(5, 5));
        assertThat(pose.facingRadians()).isEqualTo(0.0);
    }

    @Test
    void poseAtInterpolatesWithinTheContainingSegment() {
        Path path = new Path(List.of(new Vec2(5, 5), new Vec2(15, 5), new Vec2(15, 15)));

        ArcLengthPath arcLengthPath = ArcLengthPath.of(path).orElseThrow();

        assertThat(arcLengthPath.poseAt(5).position()).isEqualTo(new Vec2(10, 5));
        assertThat(arcLengthPath.poseAt(15).position()).isEqualTo(new Vec2(15, 10));
        assertThat(arcLengthPath.poseAt(15).facingRadians()).isCloseTo(Math.PI / 2, within(1e-9));
    }

    @Test
    void poseAtClampsPastTheEndToTheFinalSegment() {
        Path path = new Path(List.of(new Vec2(5, 5), new Vec2(15, 5)));

        PathPose pose = ArcLengthPath.of(path).orElseThrow().poseAt(1000);

        assertThat(pose.position()).isEqualTo(new Vec2(15, 5));
    }

    @Test
    void aSegmentOfNoLengthIsPassedOverBetweenTwoOthers() {
        ArcLengthPath path = line(new Vec2(0, 0), new Vec2(0, 0), new Vec2(10, 0), new Vec2(10, 0), new Vec2(10, 0),
                new Vec2(10, 20), new Vec2(40, 20));

        assertThat(path.poseAt(0)).isEqualTo(new PathPose(new Vec2(0, 0), 0));
        assertThat(path.poseAt(9.5)).isEqualTo(new PathPose(new Vec2(9.5, 0), 0));
        assertThat(path.poseAt(10)).isEqualTo(new PathPose(new Vec2(10, 0), Math.PI / 2));
        assertThat(path.poseAt(10.5)).isEqualTo(new PathPose(new Vec2(10, 0.5), Math.PI / 2));
        assertThat(path.poseAt(30)).isEqualTo(new PathPose(new Vec2(10, 20), 0));
        assertThat(path.poseAt(60)).isEqualTo(new PathPose(new Vec2(40, 20), 0));
    }

    @Test
    void theStepBetweenTwoStitchedStretchesIsNoPartOfThePath() {
        ArcLengthPath upper = ArcLengthPath.of(new Path(List.of(new Vec2(0, 0), new Vec2(100, 0)))).orElseThrow();
        ArcLengthPath lower = ArcLengthPath.of(new Path(List.of(new Vec2(0, 200), new Vec2(100, 200)))).orElseThrow();

        ArcLengthPath path = ArcLengthPath.stitched(List.of(new ArcLengthPath.Stretch(upper, 20, 60),
                ArcLengthPath.Stretch.whole(lower)));

        assertThat(path.totalLength()).isEqualTo(140);
        assertThat(path.poseAt(39.9).position().y()).isZero();
        assertThat(path.poseAt(40)).isEqualTo(lower.poseAt(0));
        assertThat(path.passesWithin(30, 100, 50, 0, 140)).isFalse();
        assertThat(path.nearest(30, 90).distance()).isEqualTo(90);
    }

    @Test
    void theStraightToAPlaceBeginsAtTheLastTurnBeforeIt() {
        ArcLengthPath path = ArcLengthPath.of(new Path(List.of(new Vec2(0, 0), new Vec2(10, 0), new Vec2(10, 20),
                new Vec2(10, 30), new Vec2(40, 30)))).orElseThrow();

        assertThat(path.straightTo(5)).isEqualTo(5);
        assertThat(path.straightTo(35)).isEqualTo(25);
        assertThat(path.straightTo(40)).isEqualTo(30);
    }

    @Test
    void crossingsAreHowFarAlongItTheOtherPathCrossesItNearestFirst() {
        ArcLengthPath path = line(new Vec2(1, 5), new Vec2(21, 5));
        ArcLengthPath zigzag = line(new Vec2(6, 10), new Vec2(4, 0), new Vec2(2, 10));

        assertThat(path.crossings(zigzag)).satisfiesExactly(
                along -> assertThat(along).isCloseTo(2, within(1e-9)),
                along -> assertThat(along).isCloseTo(4, within(1e-9)));
    }

    @Test
    void pathsThatNeverMeetDoNotCross() {
        ArcLengthPath path = line(new Vec2(0, 5), new Vec2(20, 5));

        assertThat(path.crossings(line(new Vec2(0, 6), new Vec2(20, 6)))).isEmpty();
        assertThat(path.crossings(line(new Vec2(21, 0), new Vec2(21, 10)))).isEmpty();
    }

    @Test
    void aCornerOrAnEndThatMeetsItMeetsItOnce() {
        ArcLengthPath path = line(new Vec2(0, 5), new Vec2(10, 5));

        assertThat(path.crossings(line(new Vec2(0, 0), new Vec2(5, 5), new Vec2(10, 0)))).containsExactly(5.0);
        assertThat(path.crossings(line(new Vec2(5, 0), new Vec2(5, 5), new Vec2(8, 10)))).containsExactly(5.0);
        assertThat(path.crossings(line(new Vec2(5, 0), new Vec2(5, 5)))).containsExactly(5.0);
        assertThat(line(new Vec2(5, 0), new Vec2(5, 5), new Vec2(8, 10)).crossings(path)).containsExactly(5.0);
    }

    @Test
    void aStretchTwoPathsShareMeetsOnceWhereItBegins() {
        ArcLengthPath path = line(new Vec2(0, 5), new Vec2(10, 5), new Vec2(20, 5));

        assertThat(path.crossings(line(new Vec2(3, 0), new Vec2(3, 5), new Vec2(12, 5), new Vec2(12, 10))))
                .containsExactly(3.0);
    }

    @Test
    void theStepBetweenTwoPiecesCrossesNothing() {
        ArcLengthPath stitched = ArcLengthPath.stitched(List.of(
                new ArcLengthPath.Stretch(line(new Vec2(0, 0), new Vec2(0, 10)), 0, 4),
                ArcLengthPath.Stretch.whole(line(new Vec2(5, 10), new Vec2(5, 20)))));

        assertThat(stitched.crossings(line(new Vec2(-10, 7), new Vec2(20, 7)))).isEmpty();
    }

    private static ArcLengthPath line(Vec2... points) {
        return ArcLengthPath.of(new Path(List.of(points))).orElseThrow();
    }
}
