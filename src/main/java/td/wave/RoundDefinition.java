package td.wave;

import java.util.List;

/**
 * One authored round: the wave script each lane sends, in the order of the level's paths, and what clearing it pays.
 * Health and bounty come from each enemy's definition at its rank.
 *
 * @param lanes      one wave script per lane, e.g. {@code "soldier (3 knight e 4 walker)"}; {@code "e"} sends nothing
 * @param clearBonus credits paid when the round clears with no enemy leaked; none by default
 */
public record RoundDefinition(List<String> lanes, int clearBonus) {

    public RoundDefinition {
        lanes = List.copyOf(lanes);
        if (lanes.isEmpty()) {
            throw new IllegalArgumentException("A round needs a wave script for at least 1 lane");
        }
        if (clearBonus < 0) {
            throw new IllegalArgumentException("A round's clear bonus must not be negative, was " + clearBonus);
        }
    }

    /** One script per lane, with no clear bonus. */
    public static RoundDefinition of(String... lanes) {
        return new RoundDefinition(List.of(lanes), 0);
    }

    /** The script lane {@code lane} sends. */
    public String lane(int lane) {
        return this.lanes.get(lane);
    }

    public RoundDefinition withClearBonus(int clearBonus) {
        return new RoundDefinition(this.lanes, clearBonus);
    }
}
