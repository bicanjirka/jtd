package td.dev;

import td.save.RoundLog.Played;
import td.wave.RoundDefinition;

import java.util.Optional;

/**
 * Credits a player could have had of a round, or of every round so far.
 *
 * @param estimated whether they are worked out from what the scripts are worth, since no clean play says what the kills pay
 */
public record RoundMoney(int credits, boolean estimated) {

    private static final RoundMoney NONE = new RoundMoney(0, false);

    /** What the last round pays. */
    public static RoundMoney none() {
        return NONE;
    }

    /**
     * What {@code round}, not the last, pays with no leak: its number where it has one. Else what its kills paid as it is
     * written now, enemies the fight brought too; an enemy that leaked paid nothing, so a leaky play tells only the least.
     *
     * @param worth    what its scripts' enemies are worth
     * @param lastPlay how it went when it was last played
     */
    public static RoundMoney of(RoundDefinition round, int worth, Optional<Played> lastPlay) {
        return round.pays().map(credits -> new RoundMoney(credits, false))
                .or(() -> lastPlay.filter(play -> play.round().equals(RoundBasis.of(round)))
                        .map(play -> play.leaks() == 0 ? new RoundMoney(play.killsPaid(), false)
                                : new RoundMoney(Math.max(worth, play.killsPaid()), true)))
                .orElseGet(() -> new RoundMoney(worth, true));
    }
}
