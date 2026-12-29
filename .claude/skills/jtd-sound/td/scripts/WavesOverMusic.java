package td.scripts;

import td.SceneScripts;
import td.sound.mix.Sample;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;
import td.sound.scene.WaveStage;

import java.util.List;

/**
 * Two waves with a long calm before and after each, and a third sent so soon after the second that the music is still coming near.
 * Nothing sounds but the music, so the file can be laid beside the stem's own.
 */
public final class WavesOverMusic implements SceneScripts.Script {

    /** When each wave starts and ends, in seconds. */
    private static final List<Wave> WAVES = List.of(new Wave(15, 35), new Wave(50, 65), new Wave(67, 75));
    private static final int OVER_AT = 90;

    private record Wave(int start, int end) {
        boolean isOutAt(long frame) {
            return frame >= (long) this.start * Sample.FRAMES_PER_SECOND && frame < (long) this.end * Sample.FRAMES_PER_SECOND;
        }
    }

    @Override
    public SoundScene sceneAt(long frame) {
        WaveStage stage = WAVES.stream().anyMatch(wave -> wave.isOutAt(frame)) ? WaveStage.RUNNING : WaveStage.BUILDING;
        return SoundScene.of(1, Situation.at(SoundPlace.STORM).withWave(stage), List.of());
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= (long) OVER_AT * Sample.FRAMES_PER_SECOND;
    }
}
