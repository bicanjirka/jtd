package td.ui.tower;

import java.awt.Color;

/**
 * A light on a work, painted over its kept pictures as a stamp: where it burns in cells ({@code x, y} in plan along
 * the head's aim when {@code onHead}, {@code z} up from the ground), how far its glow reaches and its colour.
 *
 * @param flame how it burns: breathing with the tower, or steady
 */
public record Lamp(double x, double y, double z, double radius, Color color, boolean onHead, Flame flame) {

    /** How a lamp burns. */
    public enum Flame {
        /** A soft glow that breathes while the tower stands, and lies painted in its pictures while it sleeps. */
        GLOW,
        /** A light that holds still at the strength of the tower's wake: a cue that is on, a flame, a lit rune. */
        STEADY
    }

    /** A soft glow on the body, at rest. */
    public static Lamp glow(double x, double y, double z, double radius, Color color) {
        return new Lamp(x, y, z, radius, color, false, Flame.GLOW);
    }

    /** This lamp carried on the head, its place along the head's aim. */
    public Lamp carried() {
        return new Lamp(this.x, this.y, this.z, this.radius, this.color, true, this.flame);
    }

    /** This lamp burning as {@code burning}. */
    public Lamp withFlame(Flame burning) {
        return new Lamp(this.x, this.y, this.z, this.radius, this.color, this.onHead, burning);
    }

    /** This lamp in {@code other} colour, its glow reaching {@code reach}. */
    public Lamp lit(Color other, double reach) {
        return new Lamp(this.x, this.y, this.z, reach, other, this.onHead, this.flame);
    }
}
