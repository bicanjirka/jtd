package td.level;

import java.util.function.Function;

/**
 * A level as it is authored in two places: all but its waves in code, and those in a file.
 *
 * @param id    what its wave file is called, without the ending
 * @param level the level with the waves its file holds
 */
record LevelSource(String id, Function<LevelWaves, LevelDefinition> level) {

    /** The name of its wave file. */
    String file() {
        return this.id + ".waves";
    }

    String name() {
        return this.unread().name();
    }

    int lanes() {
        return this.unread().paths().size();
    }

    private LevelDefinition unread() {
        return this.level.apply(LevelWaves.none());
    }
}
