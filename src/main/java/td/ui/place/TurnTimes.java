package td.ui.place;

import td.board.GroundMotif;
import td.ui.paint.Easing;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceScene;
import td.ui.render.PlaceStage;

/**
 * The scene in which the hive's place turns over, in seconds from the end of the round before it. Life leaves by the city's
 * gate and runs from there to the hive: the gate shuts, the village goes dark house by house, the comb fills with
 * light, the barricade gives way and the queen's amber opens last. A level won brings the village's light back the same way.
 */
public final class TurnTimes {

    private static final double GATE_SHUTS = 0.55;
    private static final double GATE_IS_SHUT = 1.1;
    private static final double SETS_OUT = 0.75;
    /** How long the ground takes to turn from the gate to the board's farthest corner. */
    private static final double RUNS = 4.5;
    private static final double CITY_IS_LIT = 3;
    static final double BARS_BREAK = 4;
    private static final double AMBER_WAKES = 3.5;
    private static final double AMBER_OPENS = 4.4;
    private static final double AMBER_IS_OPEN = 5;
    /** How long the light round the amber takes to swell as it opens, and then to be what it stays. */
    private static final double SWELLS = 0.2;
    private static final double SETTLES = 0.8;
    /** The marks of the roads left go as the scene begins; the new ones run out of the amber, so many cells a second. */
    private static final double MARKS_GO = 0.9;
    private static final double MARKS_COME = 4.9;
    private static final double MARKS_RUN = 14;
    private static final double MARKS_EDGE = 3;
    /** From when on what lies there for good calms down, until the ground has turned: a fall that won the level is seen to its end first. */
    private static final double CALMS = 1.5;
    private static final int CALMS_IN = 32;
    private static final double ENDS = 6.6;
    private static final double LIFE_COMES = 5.4;
    private static final double LIFE_IS_WHOLE = 7.4;

    private TurnTimes() {
    }

    /** Whether {@code stage} is one that turns the place over: the first of an act after the first, and the one of a level won. */
    static boolean isTurned(PlaceStage stage) {
        return stage.motif() == GroundMotif.COMB && (stage.act() > 0 && stage.past() == stage.began() || isWon(stage));
    }

    private static boolean isWon(PlaceStage stage) {
        return stage.past() == stage.rounds();
    }

    /** Whether nothing of a scene {@code seconds} old still moves. */
    static boolean isOver(double seconds) {
        return seconds >= ENDS;
    }

    /** How far the new ground has spread, for {@code SweepReach}: so that its edge runs evenly. */
    static double spread(double seconds) {
        return 1 - Math.sqrt(1 - Easing.clamp01((seconds - SETS_OUT) / RUNS));
    }

    /** How far the gate's leaves have come together. */
    static double gateShut(double seconds) {
        double way = Easing.clamp01((seconds - GATE_SHUTS) / (GATE_IS_SHUT - GATE_SHUTS));
        return way * way;
    }

    /** How brightly the city's windows are lit: they come on as the village's go out. */
    static double cityLit(double seconds) {
        return Easing.inOut(GATE_IS_SHUT, CITY_IS_LIT, seconds);
    }

    /** How far the dull amber has begun to glow. */
    static double amberWoken(double seconds) {
        return Easing.inOut(AMBER_WAKES, AMBER_OPENS, seconds);
    }

    /** How long ago the plug of wax burst out of it; negative before that. */
    static double sinceAmberOpened(double seconds) {
        return seconds - AMBER_OPENS;
    }

    /** How wide its hole is, of all it will be. */
    static double amberOpen(double seconds) {
        return Easing.out((seconds - AMBER_OPENS) / (AMBER_IS_OPEN - AMBER_OPENS));
    }

    /** How far the light round it has swelled over what it stays at. */
    static double amberSwell(double seconds) {
        double since = sinceAmberOpened(seconds);
        return Math.min(Easing.inOut(since / SWELLS), 1 - Easing.inOut((since - SWELLS) / SETTLES));
    }

    /** How much of the new stage's life stirs yet. */
    static double life(double seconds) {
        return Easing.inOut(LIFE_COMES, LIFE_IS_WHOLE, seconds);
    }

    /** Whether the marks of the roads in {@code place} still change. */
    public static boolean turnsRoads(PlaceDraw place) {
        return place.scene().isPresent() && !isOver(place.scene().get().seconds()) && place.scene().get().turnsRoads(place.stage());
    }

    /** Whether {@code place} is one whose level is won for good, so that nobody walks its roads any more. */
    public static boolean endsRoads(PlaceDraw place) {
        return isTurned(place.stage()) && isWon(place.stage());
    }

    /**
     * How far {@code place} has gone quiet, 0 to 1, for what a fight left lying there: not at all until its level is won, then
     * as the ground turns, and for good. It goes in few steps, so what is kept of such a thing is seldom drawn again.
     */
    public static double quieted(PlaceDraw place) {
        if (!endsRoads(place)) {
            return 0;
        }
        return place.scene().isEmpty() ? 1 : Math.rint(CALMS_IN * Easing.inOut(CALMS, SETS_OUT + RUNS, place.scene().get().seconds())) / CALMS_IN;
    }

    /** How strongly the arrows of the roads of a level won still show in {@code place}. */
    public static double arrowsLeft(PlaceDraw place) {
        return place.scene().isPresent() ? marksLeft(place.scene().get()) : 0;
    }

    /** How strongly the marks of the roads the turn leaves still show. */
    public static double marksLeft(PlaceScene scene) {
        return 1 - Easing.inOut(scene.seconds() / MARKS_GO);
    }

    /** How strongly a mark of the new roads shows {@code out} cells from where they set out. */
    public static double marksCome(PlaceScene scene, double out) {
        return Easing.inOut(((scene.seconds() - MARKS_COME) * MARKS_RUN - out) / MARKS_EDGE);
    }
}
