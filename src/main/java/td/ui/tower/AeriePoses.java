package td.ui.tower;

import td.tower.aerie.AerieTower;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

/** What an Aerie's spire shows of it: its pose. */
final class AeriePoses {

    private AeriePoses() {
    }

    /** The pose an Aerie is in: its tip lit while the next freeze sets off a Release, its window while its Alarm rings. */
    static TowerPose poseOf(AerieTower tower) {
        return TowerPose.idle().with(TowerCue.RELEASE_READY, tower.releaseReady())
                .with(TowerCue.ALARM_RINGING, tower.alarmSounds());
    }
}
