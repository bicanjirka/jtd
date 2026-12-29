package td.scripts;

import td.SceneScripts;
import td.sound.mix.Sample;
import td.sound.mix.SampleSource;
import td.sound.mix.SoundBank;
import td.sound.scene.Cue;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.sound.scene.WaveStage;

import java.util.Collection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What gives way to an announcement: first the rain alone, then a crowd alone, last both. The announcement is given a
 * silent sample in all but the last, so that the file holds only what is beside it. The crowd is one shot whose takes
 * go round, at the same moments and with the same takes before the announcement over it alone and under that, so its
 * samples can be compared one by one.
 */
public final class AnnouncementOverTheCrowd implements SceneScripts.Script {

    private static final Cue SILENT_ONE = Cue.SIG_BONUS;
    private static final int SILENT_SECONDS = 2;
    private static final Cue AUDIBLE_ONE = Cue.UI_TIER;
    private static final Cue SHOT = Cue.TW_SNIPER_SHOT;

    private static final double OVER_RAIN_AT = 5;
    private static final double RAIN_ENDS_AT = 10;
    private static final double CROWD_FROM = 14;
    /** A whole round of the shot's takes after the crowd begins, so both parts have the same ones. */
    private static final double OVER_CROWD_AT = 18;
    private static final double RAIN_AGAIN_AT = 22;
    private static final double OVER_BOTH_AT = 26;
    private static final double OVER_AT = 30;
    private static final double SECONDS_A_SHOT = 1;

    @Override
    public SoundScene sceneAt(long frame) {
        double seconds = frame / (double) Sample.FRAMES_PER_SECOND;
        List<Sounding> heard = new ArrayList<>();
        if (seconds < RAIN_ENDS_AT || seconds >= RAIN_AGAIN_AT) {
            heard.add(Sounding.stands(Cue.AMB_RAIN, SoundSource.game()));
        }
        // Listed half of the time, it begins anew each time, varied alike since it is the same one, but as another take: two
        // shots are the same that are as many shots apart as its takes need to come round.
        if (seconds >= CROWD_FROM && seconds % SECONDS_A_SHOT < SECONDS_A_SHOT / 2) {
            heard.add(Sounding.happened(SHOT, new SoundSource.Enemy(1), 1));
        }
        if (seconds >= OVER_RAIN_AT) {
            heard.add(Sounding.happened(SILENT_ONE, SoundSource.game(), seconds >= OVER_CROWD_AT ? 2 : 1));
        }
        if (seconds >= OVER_BOTH_AT) {
            heard.add(Sounding.happened(AUDIBLE_ONE, new SoundSource.TowerCell(1, 1), 1));
        }
        return SoundScene.of(1, Situation.at(SoundPlace.STORM).withWave(WaveStage.RUNNING), heard);
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= OVER_AT * Sample.FRAMES_PER_SECOND;
    }

    @Override
    public SampleSource samplesOf(SampleSource loader) {
        return new OneSilenced(loader);
    }

    /** The loader's samples, but for the one that is to be silent. */
    private static final class OneSilenced implements SampleSource {

        private static final Map<String, List<Sample>> SILENCE = Map.of(SILENT_ONE.id(),
                List.of(new Sample(new short[SILENT_SECONDS * Sample.FRAMES_PER_SECOND], 1)));

        private final SampleSource loader;
        private SoundBank loaded = SoundBank.empty();
        private SoundBank silenced = SoundBank.empty().with(SILENCE);

        private OneSilenced(SampleSource loader) {
            this.loader = loader;
        }

        @Override
        public SoundBank bank() {
            if (this.loader.bank() != this.loaded) {
                this.loaded = this.loader.bank();
                this.silenced = this.loaded.with(SILENCE);
            }
            return this.silenced;
        }

        @Override
        public void want(String name) {
            this.loader.want(name);
        }

        @Override
        public void forget(Collection<String> names) {
            this.loader.forget(names);
        }

        @Override
        public void reload() {
            this.loader.reload();
        }
    }
}
