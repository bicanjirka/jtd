package td.dev;

import java.util.List;

/**
 * What a player has beside what they could have had. It is a sum, no verdict: a cheat that is on is named, never judged.
 *
 * @param cash      the credits in hand
 * @param inTowers  what the standing towers and the upgrades they own cost
 * @param could     the starting credits and what every round so far pays with no leak
 * @param estimated whether {@code could} holds an estimate
 * @param cheats    what is on that makes the game other than a player's, in words
 */
public record MoneyCheck(int cash, int inTowers, int could, boolean estimated, List<String> cheats) {

    private static final MoneyCheck NONE = new MoneyCheck(0, 0, 0, false, List.of());

    public MoneyCheck {
        cheats = List.copyOf(cheats);
    }

    /** With no level in play. */
    public static MoneyCheck none() {
        return NONE;
    }

    public int have() {
        return this.cash + this.inTowers;
    }

    /** How much more than they could have had; below 0 for less. */
    public int difference() {
        return this.have() - this.could;
    }

    /**
     * The most a player can have before round {@code round}, counted from 1.
     *
     * @param pays what each round pays, in their order
     */
    public static int bank(int startingCredits, List<RoundMoney> pays, int round) {
        return startingCredits + pays.stream().limit(round - 1).mapToInt(RoundMoney::credits).sum();
    }

    /** The cash of a player who had {@code bank} in all and spent {@code inTowers} of it: none, where that is more. */
    public static int cashOf(int bank, int inTowers) {
        return Math.max(0, bank - inTowers);
    }

    /** Whether {@link #bank} holds an estimate. */
    public static boolean isBankEstimated(List<RoundMoney> pays, int round) {
        return pays.stream().limit(round - 1).anyMatch(RoundMoney::estimated);
    }
}
