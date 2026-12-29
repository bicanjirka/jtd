package td.scripts;

import td.SceneScripts;
import td.sound.mix.Sample;
import td.sound.scene.Cue;
import td.sound.scene.Ending;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;

import java.util.ArrayList;
import java.util.List;

/**
 * How a level ends, both ways: a bonus, the last life and a victory, then in another game a defeat. The other game begins
 * with the silent scene the game publishes first. The bonus and the last life stand in it from its start, as after a save
 * was loaded, so they are not heard again.
 */
public final class TwoEndings implements SceneScripts.Script {

    private static final double BONUS_AT = 1;
    private static final double LAST_LIFE_AT = 3;
    private static final double VICTORY_AT = 6;
    private static final double OTHER_GAME_AT = 12;
    /** One pulse later. */
    private static final double FIRST_SCENE_AT = OTHER_GAME_AT + 1.0 / 60;
    private static final double DEFEAT_AT = 15;
    private static final double OVER_AT = 20;

    @Override
    public SoundScene sceneAt(long frame) {
        double seconds = frame / (double) Sample.FRAMES_PER_SECOND;
        if (seconds >= OTHER_GAME_AT && seconds < FIRST_SCENE_AT) {
            return SoundScene.silent(2);
        }
        return seconds < OTHER_GAME_AT ? won(seconds) : lost(seconds);
    }

    private static SoundScene won(double seconds) {
        List<Sounding> heard = new ArrayList<>();
        if (seconds >= BONUS_AT) {
            heard.add(Sounding.happened(Cue.SIG_BONUS, SoundSource.game(), 1));
        }
        if (seconds >= LAST_LIFE_AT) {
            heard.add(Sounding.stands(Cue.SIG_LIFE_LAST, SoundSource.game()));
        }
        if (seconds >= VICTORY_AT) {
            heard.add(Sounding.stands(Cue.SIG_VICTORY, SoundSource.game()));
        }
        return SoundScene.of(1, Situation.at(SoundPlace.STORM).withEnding(seconds >= VICTORY_AT ? Ending.WON : Ending.NONE), heard);
    }

    private static SoundScene lost(double seconds) {
        List<Sounding> heard = new ArrayList<>();
        heard.add(Sounding.happened(Cue.SIG_BONUS, SoundSource.game(), 1));
        if (seconds >= DEFEAT_AT) {
            heard.add(Sounding.stands(Cue.SIG_DEFEAT, SoundSource.game()));
        } else {
            heard.add(Sounding.stands(Cue.SIG_LIFE_LAST, SoundSource.game()));
        }
        return SoundScene.of(2, Situation.at(SoundPlace.STORM).withEnding(seconds >= DEFEAT_AT ? Ending.LOST : Ending.NONE), heard);
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= OVER_AT * Sample.FRAMES_PER_SECOND;
    }
}
