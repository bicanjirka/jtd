package td.stat;

/**
 * One hold an enemy laid on towers, from where it stood: on every tower within reach of there, or on towers it picked.
 *
 * @param reach how far round ({@code x}, {@code y}) it reaches, in pixels; 0 for one laid on picked towers
 * @param from  the first tick it holds them
 * @param until the tick they are free again
 * @param make  what it is made of, which changes only how it looks
 */
public record TowerFreeze(double x, double y, float reach, int from, int until, Make make) {

    /** What holds the towers. */
    public enum Make {
        ICE,
        /** A cut that severs them. */
        CUT
    }

    /** One of ice on every tower within {@code reach} of ({@code x}, {@code y}). */
    public static TowerFreeze around(double x, double y, float reach, int from, int until) {
        return new TowerFreeze(x, y, reach, from, until, Make.ICE);
    }

    /** One of ice laid on picked towers, from ({@code x}, {@code y}). */
    public static TowerFreeze onPicked(double x, double y, int from, int until) {
        return new TowerFreeze(x, y, 0f, from, until, Make.ICE);
    }

    /** One that cuts picked towers off, from ({@code x}, {@code y}). */
    public static TowerFreeze cutting(double x, double y, int from, int until) {
        return new TowerFreeze(x, y, 0f, from, until, Make.CUT);
    }

    /** Whether a tower at ({@code towerX}, {@code towerY}) stands in its reach. */
    boolean covers(double towerX, double towerY) {
        double dx = towerX - this.x;
        double dy = towerY - this.y;
        return dx * dx + dy * dy <= this.reach * this.reach;
    }

    /** Whether it still holds at {@code tick}. */
    boolean holds(int tick) {
        return tick >= this.from && tick < this.until;
    }

    /** The one of two that holds longer; this one if both hold as long. */
    TowerFreeze longer(TowerFreeze other) {
        return other.until > this.until ? other : this;
    }
}
