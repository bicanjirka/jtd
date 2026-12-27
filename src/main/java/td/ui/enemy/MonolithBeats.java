package td.ui.enemy;

import td.enemy.PhaseTurn;
import td.ui.paint.Easing;

/**
 * What of the Monolith's turn into a phase falls on the notes of the melody that leads over to it. The melody sets in on
 * the beat after the turn began, so on average half a beat late, and so does all of this.
 */
final class MonolithBeats {

    private static final double BEAT = 0.4;
    private static final double SETS_IN = 0.5 * BEAT;
    /** The notes it gathers itself on, in beats, and those a new stone rises on, the first of them its break's. */
    private static final double[] GATHERS_ON = {0, 2, 4, 7};
    private static final double[] JOINS_ON = {8, 10, 12};
    /** In seconds: how long a stone or a pull takes from its note, and how long the light flares on it. */
    private static final double MOVES = 0.55;
    private static final double FLARES = 0.7;

    private MonolithBeats() {
    }

    /** How far it has gathered itself {@code share} of the way to its break, 0 to 1: a pull with each note. */
    static float gathered(float share) {
        return moved(GATHERS_ON, share * PhaseTurn.BREAK_SHARE);
    }

    /** How far the new stones have risen {@code share} of the way from its break to the end of the turn, 0 to 1: one with each note. */
    static float joined(float share) {
        return share >= 1f ? 1f : moved(JOINS_ON, PhaseTurn.BREAK_SHARE + share * (1f - PhaseTurn.BREAK_SHARE));
    }

    /** How bright its light flares {@code share} of the way through the whole turn, 1 on a note to 0. */
    static float flare(float share) {
        return Math.max(flare(GATHERS_ON, share), flare(JOINS_ON, share));
    }

    private static float moved(double[] notes, float share) {
        double moved = 0;
        for (double note : notes) {
            moved += Easing.out(since(note, share) / MOVES);
        }
        return (float) (moved / notes.length);
    }

    private static float flare(double[] notes, float share) {
        double flare = 0;
        for (double note : notes) {
            double since = since(note, share);
            if (since >= 0) {
                flare = 1 - Easing.clamp01(since / FLARES);
            }
        }
        return (float) (flare * flare);
    }

    private static double since(double note, float share) {
        return share * TurnLengths.seconds(PhaseTurn.Occasion.LONG_PHASE_BEGAN) - SETS_IN - note * BEAT;
    }
}
