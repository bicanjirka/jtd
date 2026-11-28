package td.tower;

/** How far a tower reaches. */
public interface TowerReach {
    /** Range in cells, before upgrades and buffs. */
    float baseRange();

    /** Range in pixels, with buffs. */
    float getRangeReal();

    /** How close a target may stand, in pixels, for a tower with a dead zone; 0 for one with none. */
    float getMinimumRangeReal();
}
