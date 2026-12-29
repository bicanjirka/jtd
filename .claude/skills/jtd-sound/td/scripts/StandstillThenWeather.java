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

import java.util.ArrayList;
import java.util.List;

/**
 * Two standstills, one with the loops of the fight and nothing else, one with the rain and nothing else, and then weather
 * for as long as five thunders may take, from the beginning of the stretch of time for the first of them on.
 */
public final class StandstillThenWeather implements SceneScripts.Script {

    private static final double LOOPS_FROM = 1;
    private static final double LOOPS_STAND_AT = 5;
    private static final double LOOPS_GO_ON_AT = 8;
    private static final double LOOPS_TO = 11;
    private static final double RAIN_FROM = 12;
    private static final double RAIN_STANDS_AT = 20;
    private static final double RAIN_GOES_ON_AT = 25;
    private static final double WEATHER_FROM = 40;
    private static final double OVER_AT = WEATHER_FROM + 200;

    @Override
    public SoundScene sceneAt(long frame) {
        double seconds = frame / (double) Sample.FRAMES_PER_SECOND;
        List<Sounding> heard = new ArrayList<>();
        if (isWithin(seconds, LOOPS_FROM, LOOPS_TO)) {
            heard.add(Sounding.stands(Cue.TW_SCORCHER_FLAME, new SoundSource.TowerCell(1, 1)));
            heard.add(Sounding.stands(Cue.TW_OBELISK_FIELD, new SoundSource.TowerCell(5, 1)));
            heard.add(Sounding.stands(Cue.BOSS_THUNDER_RUMBLE, new SoundSource.Enemy(1)));
        }
        if (seconds >= RAIN_FROM) {
            heard.add(Sounding.stands(Cue.AMB_RAIN, SoundSource.game()));
        }
        if (seconds >= WEATHER_FROM) {
            heard.add(Sounding.stands(Cue.AMB_THUNDER_FAR, SoundSource.game()));
        }
        boolean stands = isWithin(seconds, LOOPS_STAND_AT, LOOPS_GO_ON_AT) || isWithin(seconds, RAIN_STANDS_AT, RAIN_GOES_ON_AT);
        return SoundScene.of(1, Situation.at(SoundPlace.STORM).withWave(WaveStage.RUNNING).withStandstill(stands), heard);
    }

    private static boolean isWithin(double seconds, double from, double to) {
        return seconds >= from && seconds < to;
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= OVER_AT * Sample.FRAMES_PER_SECOND;
    }
}
