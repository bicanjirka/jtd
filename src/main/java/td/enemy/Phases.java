package td.enemy;

import td.board.BoardMood;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The phases a boss fights through, each with the mood it puts the board in. The first begins as the boss enters; each
 * later one at its {@link Mark}. An enemy that is no boss has {@link #none()}.
 *
 * @param later the phases after the first, in the order they begin: each at a lower share of health than the one before
 */
public record Phases(BoardMood first, List<Phase> later) {

    private static final Phases NONE = startingIn(BoardMood.calm());
    private static final int MANY_TURNS = 3;

    /** Where a phase after the first begins. */
    public sealed interface Mark {

        /** Once its health is down to {@code share} of full. */
        record AtHealth(float share) implements Mark {
        }

        /**
         * With the first bodies born into it, as the one before breaks apart: however little health a body has left, it
         * does not come to this mark.
         */
        record AtSplit() implements Mark {
        }

        /** Once it has been on the board for {@code ticks}. */
        record AfterTicks(int ticks) implements Mark {
        }

        /** Once it has called {@code bodies} others. */
        record AfterCalls(int bodies) implements Mark {
        }
    }

    /** One phase after the first. */
    public record Phase(Mark mark, BoardMood mood) {
    }

    public Phases {
        later = List.copyOf(later);
        float before = 1f;
        for (float share : healthMarks(later)) {
            if (share >= before || share <= 0f) {
                throw new IllegalArgumentException("Each phase begins at a lower share of health than the last: " + later);
            }
            before = share;
        }
    }

    public static Phases none() {
        return NONE;
    }

    public static Phases startingIn(BoardMood mood) {
        return new Phases(mood, List.of());
    }

    public Phases thenAtHealth(float share, BoardMood mood) {
        return this.then(new Mark.AtHealth(share), mood);
    }

    public Phases thenAtSplit(BoardMood mood) {
        return this.then(new Mark.AtSplit(), mood);
    }

    public Phases thenAfterTicks(int ticks, BoardMood mood) {
        return this.then(new Mark.AfterTicks(ticks), mood);
    }

    public Phases thenAfterCalls(int bodies, BoardMood mood) {
        return this.then(new Mark.AfterCalls(bodies), mood);
    }

    private Phases then(Mark mark, BoardMood mood) {
        return new Phases(this.first, Stream.concat(this.later.stream(), Stream.of(new Phase(mark, mood))).toList());
    }

    /**
     * The phase a fight that had reached {@code soFar} is in now that it stands at {@code standing}: healing undoes none,
     * a split is as far as it gets, and no mark is come to before the ones ahead of it.
     */
    int reached(int soFar, FightStanding standing) {
        int reached = soFar;
        while (reached < this.later.size() && beginsAt(this.later.get(reached).mark(), standing)) {
            reached++;
        }
        return reached;
    }

    private static boolean beginsAt(Mark mark, FightStanding standing) {
        return switch (mark) {
            case Mark.AtHealth(float share) -> standing.healthShare() <= share;
            case Mark.AtSplit _ -> false;
            case Mark.AfterTicks(int ticks) -> standing.ticksOnBoard() >= ticks;
            case Mark.AfterCalls(int bodies) -> standing.called() >= bodies;
        };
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
        return IntStream.rangeClosed(0, this.later.size())
                .mapToObj(reached -> healthMarks(this.later.subList(reached, this.later.size()))).toList();
    }

    private static List<Float> healthMarks(List<Phase> phases) {
        return phases.stream().flatMap(phase -> switch (phase.mark()) {
            case Mark.AtHealth(float share) -> Stream.of(share);
            case Mark.AtSplit _, Mark.AfterTicks _, Mark.AfterCalls _ -> Stream.<Float>empty();
        }).toList();
    }

    /** The share of its health a body began phase {@code reached} with; one born into it began it whole. */
    float beganWith(int reached) {
        return reached == 0 ? 1f : switch (this.later.get(reached - 1).mark()) {
            case Mark.AtHealth(float share) -> share;
            case Mark.AtSplit _, Mark.AfterTicks _, Mark.AfterCalls _ -> 1f;
        };
    }

    /** Whether phase {@code reached} is the last. */
    boolean isLast(int reached) {
        return reached == this.later.size();
    }
}
