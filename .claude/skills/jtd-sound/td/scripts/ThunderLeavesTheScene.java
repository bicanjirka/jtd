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

import java.util.List;

/** A far thunder and nothing else, whose cue leaves the scene while it sounds, so that the file shows how it goes. */
public final class ThunderLeavesTheScene implements SceneScripts.Script {

    /** Its first thunder falls soon. */
    private static final int GAME = 141;
    private static final double LEAVES_AT = 3.05;
    private static final double OVER_AT = LEAVES_AT + 5;

    @Override
    public SoundScene sceneAt(long frame) {
        Situation situation = Situation.at(SoundPlace.STORM).withWave(WaveStage.RUNNING);
        boolean listed = frame < LEAVES_AT * Sample.FRAMES_PER_SECOND;
        return SoundScene.of(GAME, situation, listed ? List.of(Sounding.stands(Cue.AMB_THUNDER_FAR, SoundSource.game())) : List.of());
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= OVER_AT * Sample.FRAMES_PER_SECOND;
    }
}
