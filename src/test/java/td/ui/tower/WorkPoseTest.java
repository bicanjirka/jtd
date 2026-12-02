package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.ui.being.BeingSketch;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import static org.assertj.core.api.Assertions.assertThat;

/** A work's pictures are kept per pose: what moves every frame must never make a pose of its own. */
class WorkPoseTest {

    private static final WorkDesign DESIGN = _ -> Work.of(new BeingSketch().done(), WorkAnchors.topped(0.5), 0.3);

    @Test
    void twoPosesThatDifferOnlyInRecoilShareTheirPictures() {
        WorkPose justFired = WorkPose.of(TowerLook.SNIPER, 1, TowerPose.idle().reloading(0.05f), WorkPose.Stance.AWAKE,
                DESIGN);
        WorkPose settling = WorkPose.of(TowerLook.SNIPER, 1, TowerPose.idle().reloading(0.7f), WorkPose.Stance.AWAKE,
                DESIGN);

        assertThat(justFired).isEqualTo(settling);
    }
}
