package td.ui.hud;

import java.util.List;
import java.util.function.BiFunction;

/** A sound asked for a moment ago, and in words whether it played or why not. */
public record HeardSound(String name, String outcome) {

    /** Whoever knows what was heard. It tells it in values of the asker's making, and so learns none of the asker's types. */
    @FunctionalInterface
    public interface Source {

        /**
         * The last sounds, the newest first.
         *
         * @param most how many at most
         * @param as   makes a value of a sound's name and of what came of it
         */
        <T> List<T> last(int most, BiFunction<String, String, T> as);
    }
}
