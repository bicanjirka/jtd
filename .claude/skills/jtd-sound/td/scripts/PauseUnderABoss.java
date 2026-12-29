package td.scripts;

import td.SceneScripts;
import td.sound.mix.Sample;
import td.sound.scene.Cue;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.sound.scene.WaveStage;
import td.util.TickSpeed;

import java.util.ArrayList;
import java.util.List;

/**
 * A pause that falls into a boss's arrival, with a flame that stays listed through it and own acts in it. Afterwards the
 * same arrival and an act once more with no pause, to compare with.
 */
public final class PauseUnderABoss implements SceneScripts.Script {

    private static final double FLAME_AT = 1;
    private static final double ARRIVES_AT = 5;
    private static final double PAUSED_AT = 6;
    private static final double GOES_ON_AT = 12;
    private static final double ARRIVES_AGAIN_AT = 16;
    private static final double OVER_AT = 24;
    /** Two in the pause and one after it, by when a cue of two takes is at its first again. */
    private static final List<Double> ACTS = List.of(9.5, 10.5, 21.5);

    @Override
    public SoundScene sceneAt(long frame) {
        double seconds = frame / (double) Sample.FRAMES_PER_SECOND;
        List<Sounding> heard = new ArrayList<>();
        heard.add(Sounding.stands(Cue.AMB_RAIN, SoundSource.game()));
        if (seconds >= FLAME_AT) {
            heard.add(Sounding.stands(Cue.TW_SCORCHER_FLAME, new SoundSource.TowerCell(1, 1)));
        }
        if (seconds >= ARRIVES_AT) {
            heard.add(Sounding.happened(Cue.BOSS_ARRIVE, SoundSource.game(), seconds >= ARRIVES_AGAIN_AT ? 2 : 1));
        }
        long acts = ACTS.stream().filter(at -> at <= seconds).count();
        if (acts > 0) {
            heard.add(Sounding.happened(Cue.UI_SELL, SoundSource.game(), acts));
        }
        boolean paused = seconds >= PAUSED_AT && seconds < GOES_ON_AT;
        return SoundScene.of(1, Situation.at(SoundPlace.STORM).withWave(WaveStage.RUNNING)
                .withSpeed((paused ? TickSpeed.PAUSED : TickSpeed.NORMAL).multiplier()), heard);
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= OVER_AT * Sample.FRAMES_PER_SECOND;
    }
}
