package td.tower;

/** What a tower has done so far, as a play check reads it. */
public interface DamageReadout {
    /** Total damage that actually landed. */
    long getDamageDealt();

    int getKillCount();

    /** How many of its hits have landed since it was built, damage that ticks not counted. */
    int hitsLanded();
}
