package td.ui.render;

import java.util.List;

/**
 * Ground a fire has left, in crust plates {@code platePixels} a side that lie along {@code heading}, each as far cooled
 * as its {@code step} says; {@code alpha} is how much of it shows. {@code edged} says its sides are straight, as a flight's are.
 */
public record ScorchDraw(List<Plate> plates, float heading, float platePixels, boolean edged, float alpha)
        implements OnZoneDraw {

    /** The steps a plate burns through, the hottest first; the one after them is cold crust, about to be gone. */
    public static final int BURNING_STEPS = 8;
    /** The shapes a plate comes in, so many along and so many across, so that two that touch share an edge. */
    public static final int SHAPES_ALONG = 5;
    public static final int SHAPES_ACROSS = 10;
    /** How many plates wide ground with straight sides is. */
    public static final int EDGED_ROWS = 5;

    public ScorchDraw {
        plates = List.copyOf(plates);
    }

    /** One plate, its middle at ({@code x}, {@code y}), of the shape {@code column} along and {@code row} across. */
    public record Plate(float x, float y, int column, int row, int step) {
    }
}
