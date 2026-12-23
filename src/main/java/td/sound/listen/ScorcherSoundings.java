package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.Sounding;
import td.tower.TowerPosition;
import td.tower.scorcher.ScorcherTower;

/** A Scorcher's flame, while it streams. */
final class ScorcherSoundings {

    private final SoundingList heard;

    ScorcherSoundings(SoundingList heard) {
        this.heard = heard;
    }

    void list(TowerPosition at, ScorcherTower scorcher) {
        if (scorcher.isStreaming()) {
            this.heard.add(Sounding.stands(Cue.TW_SCORCHER_FLAME, this.heard.towerAt(at))
                    .at(this.heard.across(at.getX())));
        }
    }
}
