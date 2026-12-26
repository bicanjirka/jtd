package td.dev;

import td.wave.PayShares;

import java.util.Optional;

/**
 * How what a round pays splits up.
 *
 * @param worth what its scripts' enemies are worth
 * @param kills what killing them all pays
 * @param bonus what clearing it with no leak adds
 */
public record RoundSplit(int worth, int kills, int bonus) {

    /** Of a round, not the last, whose scripts are worth {@code worth}; {@code pays} is its number, where it has one. */
    public static RoundSplit of(Optional<Integer> pays, int worth) {
        return pays.map(credits -> PayShares.of(credits, worth))
                .map(shares -> new RoundSplit(worth, shares.share(worth), shares.clearBonus()))
                .orElseGet(() -> new RoundSplit(worth, worth, 0));
    }

    /** Of the last round, which pays nothing. */
    public static RoundSplit ofLast(int worth) {
        return new RoundSplit(worth, 0, 0);
    }
}
