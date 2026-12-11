package td.path;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class LaneTest {

    /** Out and back along two lines ten apart: whatever is skipped, the step through the wall is ten long. */
    private final Lane lane = Lane.of(new Path(List.of(new Vec2(0, 0), new Vec2(100, 0), new Vec2(100, 10), new Vec2(0, 10))));

    @Test
    void aWallIsAsFarAlongAsTheWallsDownBeforeItLeaveIt() {
        Lane twice = Lane.of(new Path(List.of(new Vec2(0, 0), new Vec2(50, 0), new Vec2(50, 10), new Vec2(0, 10),
                new Vec2(0, 20), new Vec2(50, 20), new Vec2(50, 30), new Vec2(0, 30)))).withShortcut(30, 80).withShortcut(140, 210);

        Lane opened = twice.opened(fallen(0));

        assertThat(opened.distanceTo(opened.shortcuts().get(1))).hasValue(30 + 10 + (140 - 80));
        assertThat(lengthOf(opened.opened(fallen(1)))).isEqualTo(30 + 10 + (140 - 80) + 10 + (230 - 210));
    }

    @Test
    void ofTwoWallsThatCrossTheFirstDownIsTheOneTaken() {
        Lane crossed = this.lane.withShortcut(20, 150).withShortcut(60, 190);

        Lane firstOpen = crossed.opened(fallen(0));
        Lane secondOpen = crossed.opened(fallen(1));

        assertThat(firstOpen.distanceTo(crossed.shortcuts().get(1))).isEmpty();
        assertThat(firstOpen.opened(fallen(1)).path()).isEqualTo(firstOpen.path());
        assertThat(secondOpen.opened(fallen(0)).path()).isEqualTo(secondOpen.path());
        assertThat(firstOpen.path()).isNotEqualTo(secondOpen.path());
    }

    @Test
    void aWallOnGroundAShortcutTakenSkipsIsNotAmongThoseStanding() {
        Lane crossed = this.lane.withShortcut(20, 150).withShortcut(60, 190).withShortcut(160, 195);

        Lane firstOpen = crossed.opened(fallen(0));

        assertThat(firstOpen.standing()).containsExactly(crossed.shortcuts().get(2));
    }

    @Test
    void aWallThatSkipsAllAnotherDidIsTakenInItsPlace() {
        Lane nested = this.lane.withShortcut(60, 150).withShortcut(20, 190);

        Lane both = nested.opened(fallen(0)).opened(fallen(1));

        assertThat(both.path()).isEqualTo(nested.opened(fallen(1)).path());
    }

    @Test
    void turnedOverEachPlaceIsWhereItWasAtTheLengthLessThatFacingBackAndTurningTwiceIsOnce() {
        Lane cut = this.lane.withShortcut(20, 150).opened(fallen(0));
        ArcLengthPath forward = cut.course().orElseThrow();

        Lane turned = cut.turned();

        ArcLengthPath back = turned.course().orElseThrow();
        assertThat(back.totalLength()).isCloseTo(forward.totalLength(), within(1e-9));
        for (double d : new double[] {0, 7, 20, 25, 33}) {
            PathPose there = back.poseAt(d);
            PathPose then = forward.poseAt(forward.totalLength() - d);
            assertThat(there.position().x()).isCloseTo(then.position().x(), within(1e-9));
            assertThat(there.position().y()).isCloseTo(then.position().y(), within(1e-9));
            assertThat(Math.cos(there.facingRadians() - then.facingRadians())).isCloseTo(-1, within(1e-9));
        }
        assertThat(turned.turned().path()).isEqualTo(turned.path());
        assertThat(turned.forward().path()).isEqualTo(cut.path());
    }

    @Test
    void aLaneTurnedOverHasNoWallStandingUntilItRunsForwardAgain() {
        Lane walled = this.lane.withShortcut(20, 150);

        Lane turned = walled.turned();

        assertThat(turned.standing()).isEmpty();
        assertThat(turned.distanceTo(walled.shortcuts().getFirst())).isEmpty();
        assertThat(turned.forward().standing()).containsExactly(walled.shortcuts().getFirst());
    }

    private static Breach fallen(int wall) {
        return new Breach(wall, "breaker", new Vec2(0, 0), 0);
    }

    private static double lengthOf(Lane lane) {
        return lane.course().orElseThrow().totalLength();
    }
}
