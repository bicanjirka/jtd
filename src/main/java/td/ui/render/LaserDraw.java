package td.ui.render;

/**
 * A scope's line from its lens at ({@code fromX}, {@code fromY}) to the enemy it is held on at ({@code toX},
 * {@code toY}), coloured by why it is held there; it shimmers on the wall clock's {@code seconds}, as a sight and not
 * an event.
 */
public record LaserDraw(float fromX, float fromY, float toX, float toY, float cellPixels, float seconds, Sight sight)
        implements TowerEffectDraw {

    /** Why the line is held on its enemy. */
    public enum Sight {
        /** A mechanic singles the enemy out. */
        HUNT,
        /** The enemy walked out of range and is shot at still. */
        PURSUIT,
        /** A spell takes aim at it, the rifle silent until it fires. */
        LONG_SHOT
    }
}
