package td.ui.render;

/**
 * One piece of what stands on a level's place, or the back of one that covers a road. It stands in the scene with the
 * towers and enemies, so each of them is before or behind it as it stands; its place paints it.
 */
public record SceneryDraw(SceneryPiece piece, Part part) implements BoardDraw {

    /** What of a piece a draw is. */
    public enum Part {
        /** The dark inside of an arch or a mouth, behind whoever is in it. Only a piece that covers a road has one. */
        BACK,
        /** The piece itself, an opening cut out of it where it has a back. */
        FRONT
    }
}
