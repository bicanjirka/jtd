package td.ui.tower;

import td.tower.obelisk.ObeliskTower;
import td.ui.paint.MomentLength;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

/** What an Obelisk's stone shows of it: its pose. */
final class ObeliskPoses {

    /** How long a knell throws the stone about. */
    private static final int KNELL_TICKS = MomentLength.SHORT.ticks();

    private ObeliskPoses() {
    }

    /**
     * The pose an Obelisk is in: its rune bright while it holds an enemy at full Toll, hotter past a plain field's; its
     * beat while its shadow turns; as it rings, thrown about and settling over the knell's moment.
     */
    static TowerPose poseOf(ObeliskTower tower, int gameTime) {
        TowerPose pose = TowerPose.idle().with(TowerCue.CHARGED, tower.holdsFullToll())
                .with(TowerCue.DEEP_TOLL, tower.holdsPastPlainToll());
        if (tower.isCastingShadow()) {
            pose = pose.withBeat(ObeliskWorks.SHADOW_BEAT);
        }
        int since = tower.ticksSinceKnell(gameTime);
        return since < KNELL_TICKS ? pose.reloading(since / (float) KNELL_TICKS) : pose;
    }
}
