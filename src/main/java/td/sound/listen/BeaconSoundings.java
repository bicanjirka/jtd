package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.Sounding;
import td.tower.TowerPosition;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.ThrownLight;

import java.util.Optional;

/** The light a Beacon throws, as it lands; a Beacon never attacks. */
final class BeaconSoundings {

    private final SoundingList heard;

    BeaconSoundings(SoundingList heard) {
        this.heard = heard;
    }

    void list(TowerPosition at, BeaconTower beacon) {
        Optional<ThrownLight> thrown = beacon.lightfall().thrown();
        if (thrown.isPresent() && thrown.get().landedAt() <= this.heard.time()) {
            this.heard.add(Sounding.happened(Cue.SP_LIGHTFALL, this.heard.towerAt(at), thrown.get().landedAt())
                    .at(this.heard.across(thrown.get().at().x())));
        }
    }
}
