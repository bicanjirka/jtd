package td.level;

import td.wave.RoundDefinition;

import java.util.List;

/**
 * What a level's wave file holds: the credits a game of it starts with and its rounds. A level without rounds is one whose
 * file has not been read yet.
 */
public record LevelWaves(int startingCredits, List<RoundDefinition> rounds) {

    /** What a level may start with at most, for the reason a round's pay ends there. */
    static final int MOST_CREDITS = RoundDefinition.MOST_PAY;

    public LevelWaves {
        rounds = List.copyOf(rounds);
        if (startingCredits < 0 || startingCredits > MOST_CREDITS) {
            throw new IllegalArgumentException("A level must start with between 0 and " + MOST_CREDITS + " credits, had " + startingCredits);
        }
    }

    /** The waves of a level whose file has not been read: no credits and no rounds. */
    static LevelWaves none() {
        return new LevelWaves(0, List.of());
    }
}
