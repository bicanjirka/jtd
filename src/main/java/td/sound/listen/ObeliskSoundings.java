package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.Sounding;
import td.tower.TowerPosition;
import td.tower.obelisk.ObeliskTower;

/** An Obelisk's field, while anyone stands in it. */
final class ObeliskSoundings {

    private final SoundingList heard;

    ObeliskSoundings(SoundingList heard) {
        this.heard = heard;
    }

    void list(TowerPosition at, ObeliskTower obelisk) {
        if (obelisk.holdsAnyone()) {
            this.heard.add(Sounding.stands(Cue.TW_OBELISK_FIELD, this.heard.towerAt(at))
                    .at(this.heard.across(at.getX())));
        }
    }
}
