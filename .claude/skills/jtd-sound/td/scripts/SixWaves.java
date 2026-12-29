package td.scripts;

import td.SceneScripts;
import td.sound.mix.Sample;
import td.sound.scene.Cue;
import td.sound.scene.CueKind;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.sound.scene.WaveStage;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Waves in the rain, and one cue after the other: each that sounds once in turn, from left to right over the board, and
 * towards the end of each wave a loop with a start and an end. What two renders must agree on.
 */
public final class SixWaves implements SceneScripts.Script {

    private static final int WAVES = 6;
    private static final int SECONDS_A_WAVE = 20;
    private static final int SECONDS_OUT = 15;
    private static final int FLAME_FROM = 10;
    private static final int FLAME_TO = 13;
    private static final List<Cue> CUES = Arrays.stream(Cue.values())
            .filter(cue -> cue.kind() == CueKind.ONCE && cue != Cue.SIG_WAVE_START && cue != Cue.SIG_WAVE_CLEAR).toList();

    @Override
    public SoundScene sceneAt(long frame) {
        int second = (int) (frame / Sample.FRAMES_PER_SECOND);
        int wave = second / SECONDS_A_WAVE;
        int into = second % SECONDS_A_WAVE;
        boolean out = into > 0 && into <= SECONDS_OUT;
        List<Sounding> heard = new ArrayList<>();
        heard.add(Sounding.stands(Cue.AMB_RAIN, SoundSource.game()));
        if (out) {
            heard.add(Sounding.happened(Cue.SIG_WAVE_START, SoundSource.game(), wave + 1));
        } else if (second > 0) {
            heard.add(Sounding.happened(Cue.SIG_WAVE_CLEAR, SoundSource.game(), into == 0 ? wave : wave + 1));
        }
        if (into >= FLAME_FROM && into < FLAME_TO) {
            heard.add(Sounding.stands(Cue.TW_SCORCHER_FLAME, new SoundSource.TowerCell(wave, 1)).at(wave / (double) WAVES));
        }
        if (second > 0) {
            heard.add(Sounding.happened(CUES.get(second % CUES.size()), new SoundSource.Enemy(second), second)
                    .at(into / (double) SECONDS_A_WAVE));
        }
        return SoundScene.of(1, Situation.at(SoundPlace.STORM).withWave(out ? WaveStage.RUNNING : WaveStage.BUILDING), heard);
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= (long) WAVES * SECONDS_A_WAVE * Sample.FRAMES_PER_SECOND;
    }
}
