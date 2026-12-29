package td.sound.scene;

/** Which parts of a fight's music sound beside what always does: those of who fights, or of how a boss stands. */
public enum FightVoice {
    FIRST,
    SECOND,
    THIRD,
    FOURTH,
    FIFTH,
    /** The one the others fight for, as it began. */
    LEADER,
    /** The same one, once the fight has changed it. */
    LEADER_CHANGED,
    /** What is heard from within a boss that is shut. */
    SHUT,
    /** The same, heard freely, as that boss stands open. */
    OPEN
}
