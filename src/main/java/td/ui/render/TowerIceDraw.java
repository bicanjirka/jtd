package td.ui.render;

/**
 * The ice round a tower that stands at ({@code x}, {@code y}).
 *
 * @param seed  the tower's own number, which shapes its ice
 * @param grown how far up the tower the ice is, 0 to 1
 * @param left  the share of its time still to run, which an arc round it tells; 0 for none
 * @param fallen how far the ice has fallen off it again, 0 to 1
 */
public record TowerIceDraw(float x, float y, int seed, float grown, float left, float fallen) implements FrostDraw {

    /** Ice that holds the tower. */
    public static TowerIceDraw holding(float x, float y, int seed, float grown, float left) {
        return new TowerIceDraw(x, y, seed, grown, left, 0f);
    }

    /** Ice that lets the tower go. */
    public static TowerIceDraw falling(float x, float y, int seed, float fallen) {
        return new TowerIceDraw(x, y, seed, 1f, 0f, fallen);
    }
}
