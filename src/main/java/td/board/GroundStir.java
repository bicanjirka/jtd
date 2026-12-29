package td.board;

import java.util.OptionalDouble;
import java.util.OptionalLong;

/**
 * Something that stirs or changes on a finished level's ground between two waves, for what is seen of it and what is heard of it to
 * be one.
 *
 * @param number higher for the next of its kind, told as it begins; empty while it is under way
 * @param x      the board's pixel column it is at; empty where it is everywhere
 */
public record GroundStir(Kind kind, OptionalLong number, OptionalDouble x) {

    /** What stirs. */
    public enum Kind {
        /** Lightning strikes. */
        STRIKE,
        /** A worm crawls, for as long as it is told. */
        WORM,
        /** The hour runs back. */
        HOUR_BACK,
        /** The ground tears open. */
        TEAR,
        /** A house's door opens. */
        DOOR,
        /** A fish comes up in a pond. */
        FISH,
        /** A mill's sails have gone round. */
        MILL,
        /** A gust goes over a place that is left. */
        GUST,
        /** The place turns over, for as long as it is told: what was there is gone, and what comes is not there yet. */
        TURN,
        /** A city shuts its gate. */
        GATE_SHUTS,
        /** A barricade breaks. */
        BARS_BREAK,
        /** Amber breaks open round what slept in it. */
        AMBER_OPENS,
        /** What lay across a road is cleared. */
        ROAD_OPENS,
        /** The wax before a road breaks. */
        WAX_BREAKS,
        /** Something stirs in a hive of straw. */
        HIVE_STIRS,
        /** That hive is torn open. */
        HIVE_TEARS
    }

    /** One that is everywhere, and under way. */
    public static GroundStir goesOn(Kind kind) {
        return new GroundStir(kind, OptionalLong.empty(), OptionalDouble.empty());
    }

    /** One that is everywhere, as it begins. */
    public static GroundStir begins(Kind kind, long number) {
        return new GroundStir(kind, OptionalLong.of(number), OptionalDouble.empty());
    }

    /** One at the pixel column {@code x}, as it begins. */
    public static GroundStir beginsAt(Kind kind, long number, double x) {
        return new GroundStir(kind, OptionalLong.of(number), OptionalDouble.of(x));
    }
}
