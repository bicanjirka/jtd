package td.sound.scene;

import td.board.GroundMotif;

/** Where the game is, as far as music and ambience tell places apart: most levels are one, one of two halves is two. */
public enum SoundPlace {
    MENU,
    STORM,
    HOUR,
    RIFT,
    /** A village that lives before a hive that is dead. */
    SIEGE,
    /** The same ground as it turns over: nothing is asked of either half. */
    TURNING,
    /** The hive lives, and the village is left. */
    SWARM,
    /** A level that has neither music nor ambience yet. */
    ELSEWHERE;

    /** The place of a level on a ground of {@code motif}, in its act {@code act}, the first being 0. */
    public static SoundPlace of(GroundMotif motif, int act) {
        return switch (motif) {
            case NONE -> MENU;
            case RAIN -> STORM;
            case DUNES -> HOUR;
            case FISSURES -> RIFT;
            case COMB -> act == 0 ? SIEGE : SWARM;
            case PLATES, FLAGSTONES -> ELSEWHERE;
        };
    }
}
