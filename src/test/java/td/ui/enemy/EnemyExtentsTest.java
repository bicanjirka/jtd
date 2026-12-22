package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.BodyExtent;
import td.ui.render.RankLook;

import java.awt.Color;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class EnemyExtentsTest {

    private static Being growingAHorn(BeingPose pose) {
        BeingSketch body = BeingSketch.smooth().ball(0, 0, 0.5, 0.5, Color.GRAY);
        return pose.atLeast(RankLook.CHAMPION) ? body.limb(0, 0, 1, 0.2, -1, 0, 3, 0.1, Color.GRAY).done() : body.done();
    }

    @Test
    void whatARankGrowsOutOfASmoothBodyMovesNothingThatIsPlacedByTheBody() {
        WalkingDesign design = new WalkingDesign(EnemyExtentsTest::growingAHorn, Gait.of(1, 0));

        assertThat(EnemyExtents.measured(design, RankLook.CHAMPION)).isEqualTo(EnemyExtents.measured(design, RankLook.GRUNT));
    }

    @Test
    void aHornWithoutATipOfItsOwnIsMeasuredLikeOneWithATip() {
        double[] root = {0, 0, 1};
        double[] point = {-1, 0, 3};
        BodyExtent tipped = BeingSketch.smooth().horn(root, 0.3, point, 0.1, 5, Color.GRAY, 0.3, Color.YELLOW).done().extent();

        assertThat(BeingSketch.smooth().horn(root, 0.3, point, 0.1, 5, Color.GRAY, 0, Color.YELLOW).done().extent()).isEqualTo(tipped);
    }

    @Test
    void whatHangsRoundASmoothFlierRisesAndFallsClearOfItsFlight() {
        BodyExtent walking = BeingSketch.smooth().ball(0, 0, 1, 1.2, Color.GRAY).shadow(0.3).done().extent();
        BodyExtent flying = BeingSketch.smooth().hover(1).ball(0, 0, 1, 1.2, Color.GRAY).shadow(0.3).done().extent();

        assertThat(flying.signs() - walking.signs()).isCloseTo(flying.above() - walking.above(), within(0.001f));
        assertThat(flying.beneath()).isGreaterThan(walking.beneath() - (flying.above() - walking.above()));
    }
}
