package td.sound.scene;

/** Whose part of a fight's music sounds: that of one of those who fight, or of the one they fight for. */
public enum FightVoice {
    FIRST,
    SECOND,
    THIRD,
    FOURTH,
    FIFTH,
    /** The one the others fight for, as it began. */
    LEADER,
    /** The same one, once the fight has changed it. */
    LEADER_CHANGED
}
