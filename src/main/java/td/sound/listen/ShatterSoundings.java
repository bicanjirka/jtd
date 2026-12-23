package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.ShatterMark;

import java.util.List;

/** The ice a tower made as it bursts, alike for every kind of tower whose ice does. */
final class ShatterSoundings {

    private final SoundingList heard;

    ShatterSoundings(SoundingList heard) {
        this.heard = heard;
    }

    /** Lists {@code bursts} as the sounds of {@code source}, the tower whose ice it was. */
    void list(SoundSource source, List<ShatterMark> bursts) {
        for (ShatterMark burst : bursts) {
            this.heard.addRecent(Cue.TW_SHATTER, source, burst.startedAtTick(), burst.at().x());
        }
    }
}
