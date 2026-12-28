package td.ui.render;

import td.path.Path;

import java.util.ArrayList;
import java.util.List;

/**
 * What stands on a level's place in one of its stages, as a frame takes it: every piece's draws with their places in
 * the paint order, and where the roads' walkers are under them. Made once for a stage and handed out to every frame of
 * it, so what stands costs a frame no new object.
 */
public record Scenery(List<PlacedDraw> draws, Underpasses underpasses) {

    private static final Scenery NONE = new Scenery(List.of(), Underpasses.none());

    public Scenery {
        draws = List.copyOf(draws);
    }

    /** Nothing stands: a level with no place, and a place that is all ground. */
    public static Scenery none() {
        return NONE;
    }

    /**
     * {@code pieces} on a board of {@code scale} pixels a cell whose roads, every one of every act, are {@code roads} as
     * authored. A piece that covers a road comes as its back and its front.
     */
    public static Scenery of(List<SceneryPiece> pieces, List<Path> roads, int scale) {
        if (pieces.isEmpty()) {
            return NONE;
        }
        List<PlacedDraw> draws = new ArrayList<>();
        for (SceneryPiece piece : pieces) {
            float front = piece.frontRow(scale);
            if (piece.cover().isPresent()) {
                draws.add(PlacedDraw.of(new SceneryDraw(piece, SceneryDraw.Part.BACK), front - SceneryPiece.BACK));
            }
            draws.add(PlacedDraw.of(new SceneryDraw(piece, SceneryDraw.Part.FRONT), front));
        }
        return new Scenery(draws, Underpasses.of(roads, pieces, scale));
    }
}
