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
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * A crowd far beyond what may be heard, at one speed after the other, and leaks in it: now one alone, now more than can
 * wait. What is left of the crowd, and that each leak is answered.
 */
public final class CrowdAtThreeSpeeds implements SceneScripts.Script {

    private static final List<TickSpeed> SPEEDS = List.of(TickSpeed.NORMAL, TickSpeed.FAST, TickSpeed.SUPER_FAST);
    private static final double SECONDS_A_SPEED = 10;
    /** The first scene of a game counts as heard. */
    private static final double FROM = 0.5;
    private static final int STARTS_A_SECOND = 40;
    /** How many of the last starts a scene lists, as the marks of the game stand for a while. */
    private static final int LISTED = 20;
    /** In this order over and over: a cue comes several times in a row, far closer than its gap, and then the next. */
    private static final List<Cue> CROWD = Stream.of(Collections.nCopies(7, Cue.TW_BURST_SPLASH), Collections.nCopies(12, Cue.TW_SNIPER_SHOT),
            Collections.nCopies(11, Cue.EN_DEATH_SMALL), Collections.nCopies(23, Cue.TW_MORTAR_BLAST), Collections.nCopies(16, Cue.TW_AERIE_HIT))
            .flatMap(List::stream).toList();
    /** When in the time of each speed one leaks. */
    private static final List<Double> LEAKS = List.of(1.0, 2.0, 2.1, 4.0, 4.05, 4.1, 4.15, 4.2, 4.25, 6.0, 6.24, 6.48, 8.0);

    @Override
    public SoundScene sceneAt(long frame) {
        double seconds = frame / (double) Sample.FRAMES_PER_SECOND;
        int part = Math.min((int) (seconds / SECONDS_A_SPEED), SPEEDS.size() - 1);
        double into = seconds - part * SECONDS_A_SPEED;
        List<Sounding> heard = new ArrayList<>();
        long leaks = (long) part * LEAKS.size() + LEAKS.stream().filter(at -> at <= into).count();
        if (leaks > 0) {
            heard.add(Sounding.happened(Cue.SIG_LIFE_LOST, SoundSource.game(), leaks));
        }
        int begun = (int) ((seconds - FROM) * STARTS_A_SECOND);
        for (int i = Math.max(0, begun - LISTED); i < begun; i++) {
            heard.add(Sounding.happened(CROWD.get(i % CROWD.size()), new SoundSource.Enemy(i), i).at((i % 10) / 10.0));
        }
        return SoundScene.of(1, Situation.at(SoundPlace.STORM).withWave(WaveStage.RUNNING).withSpeed(SPEEDS.get(part).multiplier()), heard);
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= SPEEDS.size() * SECONDS_A_SPEED * Sample.FRAMES_PER_SECOND;
    }
}
