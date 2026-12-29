package td.scripts;

import td.SceneScripts;
import td.sound.mix.Sample;
import td.sound.scene.Approach;
import td.sound.scene.Cue;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.sound.scene.WaveStage;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The silence before a Nuke, in a wave in the rain with a tower's flame: an own act at the same moment, a leak, another act
 * and a shot within the silence, and a second Nuke while the first sounds. Both are seen coming. What plays by the situation
 * alone, as music does, is in it with no change here.
 */
public final class NukeInTheRain implements SceneScripts.Script {

    private static final double WAVE_AT = 1;
    private static final double NUKE_AT = 6;
    private static final double INTO_THE_SILENCE = NUKE_AT + 0.06;
    private static final double SECOND_NUKE_AT = NUKE_AT + 1;
    private static final double FLIGHT_SECONDS = 1.5;
    private static final double OVER_AT = 12;
    private static final SoundSource MORTAR = new SoundSource.TowerCell(3, 4);
    private static final SoundSource OTHER_MORTAR = new SoundSource.TowerCell(8, 4);

    @Override
    public SoundScene sceneAt(long frame) {
        double seconds = frame / (double) Sample.FRAMES_PER_SECOND;
        List<Sounding> heard = new ArrayList<>();
        heard.add(Sounding.stands(Cue.AMB_RAIN, SoundSource.game()));
        if (seconds >= WAVE_AT) {
            heard.add(Sounding.stands(Cue.TW_SCORCHER_FLAME, new SoundSource.TowerCell(1, 1)).at(0.2));
        }
        if (seconds >= NUKE_AT) {
            heard.add(Sounding.stands(Cue.UI_SELL, SoundSource.game()));
            heard.add(Sounding.happened(Cue.TW_MORTAR_NUKE, MORTAR, 1).at(0.4));
        }
        if (seconds >= INTO_THE_SILENCE) {
            heard.add(Sounding.happened(Cue.SIG_LIFE_LOST, SoundSource.game(), 1));
            heard.add(Sounding.happened(Cue.UI_BUILD, new SoundSource.TowerCell(5, 5), 1).at(0.6));
            heard.add(Sounding.happened(Cue.TW_SNIPER_SHOT, new SoundSource.TowerCell(6, 5), 1).at(0.7));
        }
        if (seconds >= SECOND_NUKE_AT) {
            heard.add(Sounding.happened(Cue.TW_MORTAR_NUKE, OTHER_MORTAR, 1).at(0.8));
        }
        Situation situation = Situation.at(SoundPlace.STORM);
        return SoundScene.of(1, (seconds >= WAVE_AT ? situation.withWave(WaveStage.RUNNING) : situation).withApproach(approachAt(seconds)), heard);
    }

    private static Optional<Approach> approachAt(double seconds) {
        double lands = seconds < NUKE_AT ? NUKE_AT : SECOND_NUKE_AT;
        boolean flies = seconds >= lands - FLIGHT_SECONDS && seconds < lands;
        return flies ? Optional.of(new Approach(Cue.TW_MORTAR_NUKE, (int) Math.ceil((lands - seconds) * TickRate.TICKS_PER_SECOND))) : Optional.empty();
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= OVER_AT * Sample.FRAMES_PER_SECOND;
    }
}
