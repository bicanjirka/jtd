package td.level;

import td.wave.PathDefinition;

/**
 * One lane of an act and the round it opens with: from that round on the act's rounds send a wave down it.
 *
 * @param round counted from 1; one before that is the round of a lane open before the level's first
 */
public record LaneOpening(int round, PathDefinition lane) {

    /** {@code lane} opens with round {@code round}, counted from 1. */
    public static LaneOpening in(int round, PathDefinition lane) {
        return new LaneOpening(round, lane);
    }

    /** This opening {@code rounds} rounds sooner. */
    LaneOpening sooner(int rounds) {
        return new LaneOpening(this.round - rounds, this.lane);
    }
}
