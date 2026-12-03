package td.ui.tower;

import td.tower.aerie.AerieTower;
import td.ui.paint.MomentLength;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.util.OptionalInt;

/** What an Aerie's tip shows of it: its pose. */
final class AeriePoses {

    /** A missile leaving throws an Aerie's tip back for this long. */
    private static final int LAUNCH_TICKS = MomentLength.BEAT.ticks();

    private AeriePoses() {
    }

    /**
     * The pose an Aerie is in: thrown back for a moment as a missile leaves, bright while the next freeze sets off a
     * Release; its tally the freezes a Release needs (none without one), its stacks those it counted toward it.
     */
    static TowerPose poseOf(AerieTower tower, int gameTime) {
        OptionalInt launch = tower.ticksSinceLaunch(gameTime, LAUNCH_TICKS);
        TowerPose moment = launch.isPresent() ? TowerPose.idle().reloading(launch.getAsInt() / (float) LAUNCH_TICKS)
                : TowerPose.idle();
        return moment.with(TowerCue.RELEASE_READY, tower.releaseReady()).withStacks(tower.freezesTowardRelease())
                .withTally(tower.releaseNeeds());
    }
}
