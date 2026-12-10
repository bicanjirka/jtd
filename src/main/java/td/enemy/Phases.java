package td.enemy;

import td.board.BoardMood;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The phases a boss fights through, each with the mood it puts the board in. The first begins as the boss enters; each
 * later one at a share of its health. An enemy that is no boss has {@link #none()}.
 *
 * @param later the phases after the first, in the order they begin: each at a lower share than the one before
 */
public record Phases(BoardMood first, List<Phase> later) {

    private static final Phases NONE = startingIn(BoardMood.calm());
    private static final int MANY_TURNS = 3;

    /** One phase after the first: it begins once health is down to {@code healthShare}. */
    public record Phase(float healthShare, BoardMood mood) {
    }

    public Phases {
        later = List.copyOf(later);
        float before = 1f;
        for (Phase phase : later) {
            if (phase.healthShare() >= before || phase.healthShare() <= 0f) {
                throw new IllegalArgumentException("Each phase begins at a lower share of health than the last: " + later);
            }
            before = phase.healthShare();
        }
    }

    public static Phases none() {
        return NONE;
    }

    public static Phases startingIn(BoardMood mood) {
        return new Phases(mood, List.of());
    }

    public Phases thenAtHealth(float share, BoardMood mood) {
        return new Phases(this.first, Stream.concat(this.later.stream(), Stream.of(new Phase(share, mood))).toList());
    }

    /** The phase a fight that had reached {@code soFar} is in at {@code healthShare}: healing undoes none. */
    int reached(int soFar, float healthShare) {
        int reached = soFar;
        while (reached < this.later.size() && healthShare <= this.later.get(reached).healthShare()) {
            reached++;
        }
        return reached;
    }

    /**
     * How many seconds the turn into phase {@code reached} holds the game still: a fight that stops often stops only
     * briefly before its last phase.
     */
    double turnSeconds(int reached) {
        return this.later.size() >= MANY_TURNS && reached < this.later.size() ? PhaseTurn.SHORT_SECONDS : PhaseTurn.SECONDS;
    }

    /** The mood of phase {@code reached}, the first being 0. */
    BoardMood moodIn(int reached) {
        return reached == 0 ? this.first : this.later.get(reached - 1).mood();
    }

    /** The shares of health at which the phases still ahead begin, by the phase reached. */
    List<List<Float>> marksAhead() {
        List<Float> marks = this.later.stream().map(Phase::healthShare).toList();
        return IntStream.rangeClosed(0, marks.size()).mapToObj(reached -> marks.subList(reached, marks.size())).toList();
    }
}
