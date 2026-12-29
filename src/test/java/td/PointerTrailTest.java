package td;

import org.junit.jupiter.api.Test;
import td.path.Vec2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class PointerTrailTest {

    private static final double LENGTH = PointerTrail.LENGTH;

    private static PointerTrail movedRight() {
        return PointerTrail.from(new Vec2(0, 0)).moved(new Vec2(10 * LENGTH, 0));
    }

    private static double degrees(PointerTrail trail) {
        return Math.toDegrees(Math.atan2(trail.way().y(), trail.way().x()));
    }

    @Test
    void aPointerThatHasHardlyMovedHasNoWay() {
        PointerTrail trail = PointerTrail.from(new Vec2(50, 50)).moved(new Vec2(50 + LENGTH / 2, 50));

        assertThat(trail.way()).isEqualTo(new Vec2(0, 0));
    }

    @Test
    void aShortMoveBackKeepsTheWayAndALongOneTurnsItRound() {
        PointerTrail corrected = movedRight().moved(new Vec2(9.5 * LENGTH, 0));
        PointerTrail turned = corrected.moved(new Vec2(7 * LENGTH, 0));

        assertThat(degrees(corrected)).isCloseTo(0, within(1e-6));
        assertThat(Math.abs(degrees(turned))).isCloseTo(180, within(1e-6));
    }

    @Test
    void aTurnOfTheHandBendsTheWayOverWithoutAJump() {
        PointerTrail trail = movedRight();
        double before = degrees(trail);

        for (int y = 1; y <= 5 * LENGTH; y++) {
            trail = trail.moved(new Vec2(10 * LENGTH, y));
            assertThat(degrees(trail) - before).isBetween(0d, 3d);
            before = degrees(trail);
        }

        assertThat(before).isCloseTo(90, within(2d));
    }
}
