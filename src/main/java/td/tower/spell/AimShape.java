package td.tower.spell;

/** How the player aims a spell, from no aim at all to a spot on a path. */
public enum AimShape {
    /** No aim: any press casts. */
    GLOBAL,
    /** A circle placed anywhere on the board. */
    CIRCLE,
    /** A line from the casting tower toward the cursor. */
    LINE_FROM_CASTER,
    /** A line anywhere on the board: a point, and the way the pointer was moving there or was dragged from it. */
    LINE_FREE,
    /** One enemy. */
    ENEMY,
    /** One enemy or one tower. */
    UNIT,
    /** A spot on a path. */
    PATH,
    /** One building of the level's. */
    BUILDING;

    /** Whether the spell takes one unit, so a tap may cast it on the selection. */
    public boolean takesOneUnit() {
        return this == ENEMY || this == UNIT;
    }
}
