package td;

import td.sound.mix.SampleSource;
import td.sound.mix.SoundRequest;
import td.sound.scene.SoundScene;
import td.ui.render.RenderFrame;

import java.util.List;
import java.util.Optional;

/**
 * Finds a script by its name: the class of that name in the package {@code td.scripts}, a file each in the folder
 * {@code scripts} beside this one. It needs a constructor without arguments and no entry anywhere.
 */
public final class SceneScripts {

    private static final String PACKAGE = "td.scripts.";

    private SceneScripts() {
    }

    /**
     * What is rendered: scenes over time, counted in frames of the finished sound from 0. Each method is asked in the order
     * of time, so it may keep what it has come to. Scenes may be asked for long before their moment; whatever
     * else is asked of a moment comes after every scene before it. So the other methods may lean on the scenes made so far,
     * and a scene never on them.
     */
    public interface Script {

        /**
         * What a render pulse at {@code frame} describes. A new object each time, as the game makes one at each pulse: the
         * same one given on and on is a game that has stopped.
         */
        SoundScene sceneAt(long frame);

        /** The board as the last scene's moment shows it; empty for scenes that are built by hand, with no game behind them. */
        default Optional<RenderFrame> seen() {
            return Optional.empty();
        }

        /** Whether the sound ends before {@code frame}. */
        boolean isOver(long frame);

        /** What is asked for as the block that begins at {@code frame} is made; asked for each block. */
        default List<SoundRequest> requestsAt(long frame) {
            return List.of();
        }

        /** Where the samples come from: {@code loader}, or what holds some of its samples back so that they come late. */
        default SampleSource samplesOf(SampleSource loader) {
            return loader;
        }
    }

    static Script named(String name) {
        try {
            return Class.forName(PACKAGE + name).asSubclass(Script.class).getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("No script is called " + name + ": it is the name of a file in scripts/, without .java", e);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("The script " + name + " could not be made", e);
        }
    }
}
