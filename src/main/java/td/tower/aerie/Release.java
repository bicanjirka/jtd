package td.tower.aerie;

/** What every so many freezes set off, the Aerie's Tier I pick: nothing, a Volley or a Hatching. */
public enum Release {
    NONE,
    /** Missiles at once, one at each enemy in reach, soonest out first, round them again while missiles are left. */
    VOLLEY,
    /** Missiles that hatch into the nest one after another, past its size. */
    HATCHING
}
