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
     * The pose an Obelisk is in: its rune lit while it holds an enemy at all the Toll it can give; as it rings, thrown
     * about and settling over the knell's moment; between waves, once {@code calm} settles, its beat the hour its shadow
     * tells at {@code sunSeconds}, one sun for every stone.
     */
    static TowerPose poseOf(ObeliskTower tower, int gameTime, double sunSeconds, float calm) {
        TowerPose pose = TowerPose.idle().with(TowerCue.CHARGED, tower.holdsFullToll())
                .withBeat(ObeliskWorks.hourBeat(sunSeconds, calm));
        int since = tower.ticksSinceKnell(gameTime);
        return since < KNELL_TICKS ? pose.reloading(since / (float) KNELL_TICKS) : pose;
    }
}
