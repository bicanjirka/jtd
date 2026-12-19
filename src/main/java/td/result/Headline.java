package td.result;

import td.economy.EconomyState;

/**
 * The figures a level is summed up by.
 *
 * @param left        credits, score and lives as it ended
 * @param wavesHeld   waves cleared, whether or not an enemy got through
 * @param waves       waves the level has
 * @param cleanRounds those held of which no enemy got through
 */
public record Headline(EconomyState left, int startingLives, int wavesHeld, int waves, int cleanRounds) {

    /** With no wave held. */
    public static Headline of(EconomyState left, int startingLives, int waves) {
        return new Headline(left, startingLives, 0, waves, 0);
    }

    public Headline withHeld(int held, int clean) {
        return new Headline(this.left, this.startingLives, held, this.waves, clean);
    }
}
