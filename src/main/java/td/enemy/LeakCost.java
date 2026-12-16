package td.enemy;

/**
 * What letting an enemy through costs. A boss is the one thing a leak loses the level to: the boss itself and the bodies
 * it fights on in. Whatever company it brings, calls, sheds or leaves costs the lives of any other enemy, or none where
 * it has a price of its own for the player.
 */
public enum LeakCost {

    /** No lives: what a playtest sends, and company whose healing of its boss is price enough. */
    NOTHING(0),
    /** The lives any enemy takes. */
    LIVES(1),
    /**
     * The level, however many lives are left: more lives than any level starts with, yet finite, so a play given lives
     * that cannot run out plays on past it.
     */
    LEVEL(1000);

    private final int lives;

    LeakCost(int lives) {
        this.lives = lives;
    }

    /** The lives it takes, before the economy holds it to what is left. */
    public int lives() {
        return this.lives;
    }
}
