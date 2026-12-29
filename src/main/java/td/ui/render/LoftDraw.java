package td.ui.render;

import java.util.List;

/**
 * The bowmen's loft on the roof of a building whose cell ends at {@code y}, its middle {@code x}, in board pixels.
 *
 * @param up   how far the loft and its men have come up, 0 to 1
 * @param left how much of their time is left, 1 to 0
 */
public record LoftDraw(float x, float y, float up, float left, List<Bowman> bowmen, float seconds, float cell) implements LevelSpellDraw {

    /** In cells: how far a bowman stands from the loft's middle, and how high over the cell's near edge his bow is. */
    private static final float ASIDE = 0.23f;
    public static final float BOW_HIGH = 1.0f;

    public LoftDraw {
        bowmen = List.copyOf(bowmen);
    }

    /** How far east of the building's middle {@code archer} stands, in cells. */
    public static float aside(int archer) {
        return archer % 2 == 0 ? -ASIDE : ASIDE;
    }

    /**
     * One of them.
     *
     * @param aim    where his bow points on the screen, in radians
     * @param drawn  how far he has drawn it, 0 to 1
     * @param nocked whether an arrow is on it
     */
    public record Bowman(double aim, double drawn, boolean nocked) {
    }
}
