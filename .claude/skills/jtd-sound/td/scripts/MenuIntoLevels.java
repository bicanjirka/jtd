package td.scripts;

import td.SceneScripts;
import td.board.GroundMotif;
import td.sound.mix.Sample;
import td.sound.scene.Situation;
import td.sound.scene.SoundScene;

import java.util.List;

/**
 * From the menu into a level and back, again and again: into each level that has music by the theme's way out, and into one
 * that has none, where the theme only fades. Each level begins with the silent scene the game publishes first.
 */
public final class MenuIntoLevels implements SceneScripts.Script {

    private static final double IN_MENU = 12;
    private static final double VISIT = 32;
    private static final double PULSE = 1.0 / 60;
    private static final List<GroundMotif> LEVELS = List.of(GroundMotif.DUNES, GroundMotif.RAIN, GroundMotif.FISSURES, GroundMotif.COMB);

    @Override
    public SoundScene sceneAt(long frame) {
        double seconds = frame / (double) Sample.FRAMES_PER_SECOND;
        int visit = Math.min((int) (seconds / VISIT), LEVELS.size() - 1);
        double into = seconds - visit * VISIT - IN_MENU;
        if (into < 0) {
            return SoundScene.ofMenu(Situation.menu(), List.of());
        }
        return into < PULSE ? SoundScene.silent(visit) : SoundScene.of(visit, Situation.at(LEVELS.get(visit)), List.of());
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= LEVELS.size() * VISIT * Sample.FRAMES_PER_SECOND;
    }
}
