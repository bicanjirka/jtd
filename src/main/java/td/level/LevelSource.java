package td.level;

import java.util.function.Function;
import java.util.function.IntUnaryOperator;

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

    /** How many lanes are open in each round, counted from 1: as many lines as its file holds for that round. */
    IntUnaryOperator lanes() {
        LevelDefinition unread = this.unread();
        return round -> unread.lanesIn(round).size();
    }

    private LevelDefinition unread() {
        return this.level.apply(LevelWaves.none());
    }
}
