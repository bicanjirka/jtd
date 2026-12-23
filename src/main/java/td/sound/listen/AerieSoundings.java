package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.TowerPosition;
import td.tower.aerie.AerieTower;
import td.tower.aerie.MissileHit;

import java.util.OptionalInt;

/** An Aerie's missiles as they leave, those of one tick as one, and as they hit. */
final class AerieSoundings {

    private final SoundingList heard;

    AerieSoundings(SoundingList heard) {
        this.heard = heard;
    }

    void list(TowerPosition at, AerieTower aerie) {
        SoundSource source = this.heard.towerAt(at);
        OptionalInt sinceLaunched = aerie.ticksSinceLaunched(this.heard.time(), SoundingList.CROWD_TICKS);
        if (sinceLaunched.isPresent()) {
            this.heard.addRecent(Cue.TW_AERIE_LAUNCH, source, this.heard.tickOf(sinceLaunched.getAsInt()), at.getX());
        }
        for (MissileHit hit : aerie.recentHits()) {
            this.heard.addRecent(Cue.TW_AERIE_HIT, source, hit.tick(), hit.at().x());
        }
    }
}
