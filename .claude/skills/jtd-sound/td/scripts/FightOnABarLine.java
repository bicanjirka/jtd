package td.scripts;

import td.SceneScripts;
import td.sound.mix.Sample;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;
import td.sound.scene.FightTheme;
import td.sound.scene.FightVoice;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;
import td.sound.scene.WaveStage;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Three fights over the level's music, whose clock starts with the script: one that begins between two bar lines, one that
 * is gone again before the next line comes, and one that begins exactly on a line. Nothing sounds but the music.
 */
public final class FightOnABarLine implements SceneScripts.Script {

    /** In seconds; a bar of the level's music is four of them. */
    private static final List<Span> WAVES = List.of(new Span(6, 14), new Span(20, 24), new Span(28, 32));
    private static final List<Span> FIGHTS = List.of(new Span(9.5, 14), new Span(21, 23), new Span(28, 32));
    private static final int OVER_AT = 32;

    private record Span(double start, double end) {
        boolean holds(long frame) {
            return frame >= this.start * Sample.FRAMES_PER_SECOND && frame < this.end * Sample.FRAMES_PER_SECOND;
        }
    }

    @Override
    public SoundScene sceneAt(long frame) {
        WaveStage stage = WAVES.stream().anyMatch(wave -> wave.holds(frame)) ? WaveStage.RUNNING : WaveStage.BUILDING;
        Optional<Fight> fight = FIGHTS.stream().filter(span -> span.holds(frame)).findFirst()
                .map(_ -> Fight.of(FightTheme.TWINS, FightStage.STANDS, 0).withVoices(Set.of(FightVoice.FIRST, FightVoice.SECOND)));
        return SoundScene.of(1, Situation.at(SoundPlace.STORM).withWave(stage).withFight(fight), List.of());
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= (long) OVER_AT * Sample.FRAMES_PER_SECOND;
    }
}
