package td.sound.scene;

/** Where a boss's fight stands. */
public enum FightStage {
    /** It is fought. */
    STANDS,
    /** One of it has fallen, and the game stands still for that. */
    HELD,
    /** The time runs in which the fallen one can still be kept down. */
    COUNTS,
    /** The boss has shut itself in for a while, and comes out again of itself. */
    WITHDRAWN,
    OVER
}
