package td.wave;

import java.util.List;
import java.util.Optional;

/**
 * One authored round: the wave script each lane sends, in the order of the level's paths, and what clearing it pays.
 * Health and bounty come from each enemy's definition at its rank.
 *
 * @param lanes one wave script per lane, e.g. {@code "soldier (3 knight e 4 walker)"}; {@code "e"} sends nothing
 * @param pays  the credits it pays in all once cleared with no enemy leaked, shared out as {@link PayShares} says; empty
 *              for a round whose every kill pays its price, what the fight brings too, and nothing more
 */
public record RoundDefinition(List<String> lanes, Optional<Integer> pays) {

    /** What a round may be set to pay at most, so that no level's rounds add up past what the economy counts to. */
    public static final int MOST_PAY = 1_000_000;

    public RoundDefinition {
        lanes = List.copyOf(lanes);
        if (lanes.isEmpty()) {
            throw new IllegalArgumentException("A round needs a wave script for at least 1 lane");
        }
        if (pays.filter(credits -> credits < 0 || credits > MOST_PAY).isPresent()) {
            throw new IllegalArgumentException("A round must pay between 0 and " + MOST_PAY + ", was " + pays.get());
        }
    }

    /** One script per lane, every kill paying its price. */
    public static RoundDefinition of(String... lanes) {
        return new RoundDefinition(List.of(lanes), Optional.empty());
    }

    /** The script lane {@code lane} sends. */
    public String lane(int lane) {
        return this.lanes.get(lane);
    }

    /** This round paying {@code credits} in all once cleared with no enemy leaked. */
    public RoundDefinition paying(int credits) {
        return new RoundDefinition(this.lanes, Optional.of(credits));
    }

    /** How it shares what it pays among its scripts' enemies, worth {@code worth}; empty where each kill pays its price. */
    public Optional<PayShares> shares(int worth) {
        return this.pays.map(target -> PayShares.of(target, worth));
    }
}
