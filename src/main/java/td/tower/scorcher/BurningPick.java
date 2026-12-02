package td.tower.scorcher;

/** Which of the Burning picks a Scorcher owns: what its heat does to what it burns, or none yet. */
public enum BurningPick {
    NONE,
    /** A hot burn dazes. */
    HEATSTROKE,
    /** Armor and plating feed the fire. */
    MELTDOWN,
    /** A held enemy takes more. */
    THERMAL_SHOCK
}
