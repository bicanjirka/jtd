package td.ui.place;

import td.ui.paint.Easing;
import td.ui.paint.Noise;

/**
 * When what lives on the hive's place between waves stirs. What is loud, a door, a fish, a gust, comes one at a time: at
 * most one in each stretch of the clock. What is quiet goes on by itself.
 */
final class HiveTimes {

    private static final double STRETCH = 5.5;
    /** In seconds: how long a door stands open, and how long it takes to open or shut. */
    static final double DOOR = 3.6;
    private static final double DOOR_MOVES = 0.45;
    static final double RIPPLE = 2.2;
    static final double GUST = 4.2;
    /** In how many stretches a fish comes up once, and how many a gust leaves still after it. */
    private static final int FISH_EVERY = 3;
    private static final int GUST_EVERY = 2;
    /** In seconds: how long the fire behind a window takes to burn up and down, and how much longer the slowest does. */
    private static final double WINDOW_LEAST = 5;
    private static final double WINDOW_MORE = 4;
    /** How much of its light a window keeps with its fire low. */
    private static final double WINDOW_LOW = 0.45;
    /** In seconds: the round of a cell of the comb, and how long it takes to fill or to run dry. */
    private static final double CELL_LEAST = 70;
    private static final double CELL_MORE = 50;
    private static final double CELL_FILLS = 5;
    private static final double CELL_STAYS = 9;
    /** In seconds: how long after one of the cells that take turns the next one changes. */
    private static final double CELL_TURN = 10;

    private HiveTimes() {
    }

    static int stretch(double seconds) {
        return (int) Math.floor(seconds / STRETCH);
    }

    /** How far {@code seconds} is into its stretch. */
    static double into(double seconds) {
        return seconds - stretch(seconds) * STRETCH;
    }

    /** How long ago the event of the stretch {@code seconds} lies in began; negative before it. */
    static double since(double seconds) {
        return into(seconds) - (STRETCH - GUST) * 0.8 * Noise.of(stretch(seconds), 831);
    }

    /** Whether a fish comes up in {@code stretch}; in the others a door opens. */
    static boolean isFish(int stretch) {
        return Math.floorMod(stretch, FISH_EVERY) == 1;
    }

    /** Whether the wind goes over the empty village in {@code stretch}. */
    static boolean isGust(int stretch) {
        return Math.floorMod(stretch, GUST_EVERY) == 0;
    }

    /** Which of {@code many} the event of {@code stretch} is of. */
    static int chosen(int stretch, int many) {
        return (int) (Noise.of(stretch, 832) * many) % many;
    }

    /** How far a door that began to open {@code since} seconds ago stands open. */
    static double door(double since) {
        return Math.min(Easing.inOut(since / DOOR_MOVES), Easing.inOut((DOOR - since) / DOOR_MOVES));
    }

    /** How brightly the window of house {@code seed} throws the light of its fire out. */
    static double window(int seed, double seconds) {
        double round = WINDOW_LEAST + WINDOW_MORE * Noise.of(seed, 833);
        return WINDOW_LOW + (1 - WINDOW_LOW) * breath(seconds + round * Noise.of(seed, 834), round);
    }

    /** How far the cell {@code seed} of the comb is from what it was: run full where it was empty, or dry where it was full. */
    static double changed(int seed, double seconds) {
        double round = CELL_LEAST + CELL_MORE * Noise.of(seed, 835);
        return changedFor(wrapped(seconds / round + Noise.of(seed, 836)) * round);
    }

    /** The same of cell {@code turn} of {@code many} that take turns, so that at any time one of them has changed only just now. */
    static double changedInTurn(int turn, int many, double seconds) {
        double round = Math.max(CELL_TURN * many, 2 * CELL_FILLS + CELL_STAYS);
        return changedFor(wrapped(seconds / round - (double) turn / many) * round);
    }

    private static double changedFor(double at) {
        return Math.min(Easing.inOut(at / CELL_FILLS), Easing.inOut((2 * CELL_FILLS + CELL_STAYS - at) / CELL_FILLS));
    }

    /** A slow breath of {@code round} seconds, from 0 to 1. */
    static double breath(double seconds, double round) {
        return 0.5 - 0.5 * Math.cos(2 * Math.PI * seconds / round);
    }

    /** How a flame burns: a slow and a quick unrest, from 0 to 1. */
    static double flicker(double seconds) {
        return 0.5 + 0.3 * Math.sin(seconds * 1.7) + 0.2 * Math.sin(seconds * 4.3 + 1);
    }

    static double wrapped(double value) {
        return value - Math.floor(value);
    }
}
