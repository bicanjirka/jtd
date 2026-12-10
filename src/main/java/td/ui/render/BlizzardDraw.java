package td.ui.render;

/**
 * One layer of a blizzard round ({@code x}, {@code y}) that freezes every tower within {@code radius}.
 *
 * @param front    how far out it has swept, 0 to 1; at 0 it only threatens, {@code strength} of the way to breaking out
 * @param strength how strongly it shows, 0 to 1
 * @param seconds  the clock its wind turns on
 */
public record BlizzardDraw(float x, float y, float radius, float front, float strength, float seconds, Layer layer)
        implements FrostDraw {

    /** What lies on the ground, and what blows over the towers. */
    public enum Layer { SNOW, WIND }

    /** The ground it will take, {@code strength} of the way to breaking out. */
    public static BlizzardDraw threatening(float x, float y, float radius, float strength) {
        return new BlizzardDraw(x, y, radius, 0f, strength, 0f, Layer.SNOW);
    }

    public BlizzardDraw as(Layer other) {
        return new BlizzardDraw(this.x, this.y, this.radius, this.front, this.strength, this.seconds, other);
    }
}
