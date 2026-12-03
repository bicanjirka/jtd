package td.ui.tower;

import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.util.List;

/** What every family's poses are built with: the cues gathered, a reload after a shot, a barrel's length. */
final class TowerPoses {

    private static final TowerPose LONG_BARREL = TowerPose.idle().with(TowerCue.LONG_BARREL);

    private TowerPoses() {
    }

    /**
     * Adds {@code cue} to {@code held} when the tower {@code holds} it. A pose's cues are gathered first and the pose
     * made once: a chain of copies per cue, per tower, per frame adds up.
     */
    static void hold(List<TowerCue> held, TowerCue cue, boolean holds) {
        if (holds) {
            held.add(cue);
        }
    }

    /** {@code pose} thrown back by the shot of a tower that fires on a reload, easing forward as the reload runs. */
    static TowerPose afterShot(TowerPose pose, float coolDownFraction) {
        return coolDownFraction <= 0f ? pose : pose.reloading(1f - coolDownFraction);
    }

    /** The pose its anchors are read in, which move only with the length of its barrel. */
    static TowerPose barrel(boolean reachesPastItsBase) {
        return reachesPastItsBase ? LONG_BARREL : TowerPose.idle();
    }
}
