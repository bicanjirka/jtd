package td.enemy;

import td.board.BoardMood;

import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The phases a boss fights through, each with the mood it puts the board in. The first begins as the boss enters; each
 * later one at its {@link Mark}. The game stands still once, as the last one that is not quiet begins, and at each that
 * asks for a long pause. An enemy that is no boss has {@link #none()}.
 *
 * @param later    the phases after the first, in the order they begin: each at a lower share of health than the one before
 * @param end      what the game does as the fight ends with its last body killed
 * @param heldDown whether no heal takes it past the mark of a phase it has come to
 */
public record Phases(BoardMood first, List<Phase> later, End end, boolean heldDown) {

    private static final Phases NONE = startingIn(BoardMood.calm());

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

            public AfterTicks {
                requireOne(ticks, "ticks");
            }
        }

        /** Once it has called {@code bodies} others. */
        record AfterCalls(int bodies) implements Mark {

            public AfterCalls {
                requireOne(bodies, "bodies called");
            }
        }

        /** Once none of those it has called is left, and it has called some. */
        record OnceCalledGone() implements Mark {
        }

        /** The first time {@code moment} comes to it in the phase before, whatever comes after. */
        record AtMoment(MobMoments.Moment moment) implements Mark {
        }

        /** Once it is on the board on piece {@code piece} of its course, the first being 0. */
        record AtPiece(int piece) implements Mark {

            public AtPiece {
                requireOne(piece, "pieces walked");
            }
        }

        private static void requireOne(int count, String of) {
            if (count < 1) {
                throw new IllegalArgumentException("A later phase begins after some " + of + ", was " + count);
            }
        }
    }

    /** One phase after the first. */
    public record Phase(Mark mark, BoardMood mood, Pause pause) {
    }

    /** Whether the game stands still for a phase that begins. */
    public enum Pause {
        /** Only if no phase after it is anything but quiet. */
        IF_LAST,
        /** Never: it begins without a sign on the board but its mood, there at once. */
        NEVER,
        /** Always, and for somewhat longer than a last phase does. */
        DRAWN_OUT,
        /** Always, and for long. */
        LONG
    }

    /** What the game does as a fight ends with its last body killed. */
    public enum End {
        PLAYS_ON,
        /** It stands still while the boss gathers itself and breaks. */
        BREAKS,
        /** It stands still for long while what is left of the boss, broken at once, is taken off the board. */
        IS_TAKEN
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

    /** Whether there is any fight to them. */
    boolean isFight() {
        return !this.equals(NONE);
    }

    public static Phases startingIn(BoardMood mood) {
        return new Phases(mood, List.of(), End.PLAYS_ON, false);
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

    /** Once those it has called are gone, dead or through. */
    public Phases thenOnceCalledGone(BoardMood mood) {
        return this.then(new Mark.OnceCalledGone(), mood);
    }

    /** Once it is back on the board on piece {@code piece} of its course, the first being 0. */
    public Phases thenAtPiece(int piece, BoardMood mood) {
        return this.then(new Mark.AtPiece(piece), mood);
    }

    /** The first time {@code moment} comes to it in the phase before. */
    public Phases thenAtMoment(MobMoments.Moment moment, BoardMood mood) {
        return this.then(new Mark.AtMoment(moment), mood);
    }

    private Phases then(Mark mark, BoardMood mood) {
        return this.withLater(Stream.concat(this.later.stream(), Stream.of(new Phase(mark, mood, Pause.IF_LAST))));
    }

    /** The last phase so far begins quietly: no standstill, no wave, and the board in its mood at once. */
    public Phases withoutPause() {
        return this.withLastPausing(Pause.NEVER);
    }

    /** The game stands still somewhat longer than for a last phase as the last phase so far begins, whatever comes after it. */
    public Phases withDrawnOutPause() {
        return this.withLastPausing(Pause.DRAWN_OUT);
    }

    /** The game stands still for long as the last phase so far begins, whatever comes after it. */
    public Phases withLongPause() {
        return this.withLastPausing(Pause.LONG);
    }

    private Phases withLastPausing(Pause pause) {
        if (this.later.isEmpty()) {
            throw new IllegalStateException("The first phase begins with no pause");
        }
        int last = this.later.size() - 1;
        Phase phase = this.later.get(last);
        return this.withLater(Stream.concat(this.later.stream().limit(last), Stream.of(new Phase(phase.mark(), phase.mood(), pause))));
    }

    /** The game stands still as the last body of the fight is killed. */
    public Phases pausingAtEnd() {
        return this.withEnd(End.BREAKS);
    }

    /** The game stands still for long as the last body of the fight is killed, which breaks at once and is taken away. */
    public Phases takenAtEnd() {
        return this.withEnd(End.IS_TAKEN);
    }

    private Phases withEnd(End end) {
        return new Phases(this.first, this.later, end, this.heldDown);
    }

    /** No heal takes it past the mark of a phase it has come to: each stays won. */
    public Phases holdingItDown() {
        return new Phases(this.first, this.later, this.end, true);
    }

    private Phases withLater(Stream<Phase> later) {
        return new Phases(this.first, later.toList(), this.end, this.heldDown);
    }

    /**
     * The phase a fight that had reached {@code soFar} is in now that it stands at {@code standing}: healing undoes none,
     * a split is as far as it gets, and no mark is come to before the ones ahead of it.
     */
    int reached(int soFar, FightStanding standing) {
        int reached = soFar;
        FightStanding now = standing;
        while (reached < this.later.size() && beginsAt(this.later.get(reached).mark(), now)) {
            reached++;
            now = now.inPhaseBegunNow();
        }
        return reached;
    }

    private static boolean beginsAt(Mark mark, FightStanding standing) {
        return switch (mark) {
            case Mark.AtHealth(float share) -> standing.healthShare() <= share;
            case Mark.AtSplit _ -> false;
            case Mark.AfterTicks(int ticks) -> standing.ticksOnBoard() >= ticks;
            case Mark.AfterCalls(int bodies) -> standing.called().called() >= bodies;
            case Mark.OnceCalledGone _ -> standing.called().called() > 0 && standing.called().alive() == 0;
            case Mark.AtPiece(int piece) -> standing.piece() >= piece;
            case Mark.AtMoment(MobMoments.Moment moment) -> standing.came().test(moment);
        };
    }

    /** Whether the game stands still as phase {@code reached}, a later one, begins. */
    boolean isStill(int reached) {
        return switch (this.later.get(reached - 1).pause()) {
            case IF_LAST -> this.later.stream().skip(reached).allMatch(phase -> phase.pause() == Pause.NEVER);
            case NEVER -> false;
            case DRAWN_OUT, LONG -> true;
        };
    }

    /** What the game stands still for as phase {@code reached} begins, if it does. */
    PhaseTurn.Occasion occasionOf(int reached) {
        return switch (this.later.get(reached - 1).pause()) {
            case IF_LAST, NEVER -> PhaseTurn.Occasion.PHASE_BEGAN;
            case DRAWN_OUT -> PhaseTurn.Occasion.DRAWN_OUT_PHASE_BEGAN;
            case LONG -> PhaseTurn.Occasion.LONG_PHASE_BEGAN;
        };
    }

    /** Whether phase {@code reached}, a later one, begins without a sign. */
    boolean isQuiet(int reached) {
        return this.later.get(reached - 1).pause() == Pause.NEVER;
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
        return phases.stream().map(Phase::mark).filter(Mark.AtHealth.class::isInstance).map(Mark.AtHealth.class::cast)
                .map(Mark.AtHealth::share).toList();
    }

    /** The share of its health a body began phase {@code reached} with; one born into it began it whole. */
    float beganWith(int reached) {
        return reached == 0 ? 1f : switch (this.later.get(reached - 1).mark()) {
            case Mark.AtHealth(float share) -> share;
            case Mark.AtSplit _, Mark.AfterTicks _, Mark.AfterCalls _, Mark.OnceCalledGone _, Mark.AtPiece _, Mark.AtMoment _ -> 1f;
        };
    }

    /** The share of its health no heal takes a body past once it has reached phase {@code reached}. */
    float healsTo(int reached) {
        return this.heldDown ? this.beganWith(reached) : 1f;
    }

    /** The mark that phase {@code reached} holds its health under; none in the first, or where heals are free. */
    OptionalDouble sealedAt(int reached) {
        return this.heldDown && reached > 0 ? OptionalDouble.of(this.beganWith(reached)) : OptionalDouble.empty();
    }

    /** Whether phase {@code reached} is the last. */
    boolean isLast(int reached) {
        return reached == this.later.size();
    }
}
