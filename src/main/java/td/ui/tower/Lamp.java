package td.ui.tower;

import java.awt.Color;

/**
 * A light on a work, painted over its kept pictures as a stamp: where it burns in cells ({@code x, y} in plan along
 * the head's aim when {@code onHead}, {@code z} up from the ground), how far its glow reaches and its colour.
 *
 * @param flame how it burns: breathing with the tower, steady, or only to call the player
 */
public record Lamp(double x, double y, double z, double radius, Color color, boolean onHead, Flame flame) {

    /** The widest an idle glow reaches, in cells: wider, a board of towers out-shines its enemies. */
    static final double IDLE_REACH = 0.3;

    /** How a lamp burns. */
    public enum Flame {
        /** A soft glow that breathes while the tower stands, and lies painted in its pictures while it sleeps. */
        GLOW,
        /** A light that holds still at the strength of the tower's wake: a cue that is on, a flame, a lit rune. */
        STEADY,
        /** Dark but for the beat of a tier that stands open and unbought. */
        CALL
    }

    /** {@code colour} at {@code alpha} of 255, no more: how strong a lamp burns at full wake. */
    static Color strength(Color colour, int alpha) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), Math.clamp(alpha, 0, 255));
    }

    /** A soft glow on the body, at rest. */
    public static Lamp glow(double x, double y, double z, double radius, Color color) {
        return new Lamp(x, y, z, radius, color, false, Flame.GLOW);
    }

    /** A lamp that is dark until it calls the player. */
    public static Lamp call(double x, double y, double z, double radius, Color color) {
        return new Lamp(x, y, z, radius, color, false, Flame.CALL);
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
