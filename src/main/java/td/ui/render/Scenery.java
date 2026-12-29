package td.ui.render;

import td.path.Path;

import java.util.ArrayList;
import java.util.List;

/**
 * What stands on a level's place in one of its stages, as a frame takes it: every piece's draws with their places in
 * the paint order, and where the roads' walkers are under them. Made once for a stage and handed out to every frame of
 * it, so what stands costs a frame no new object.
 *
 * @param pieces the piece that each of {@code draws} is of
 */
public record Scenery(List<PlacedDraw> draws, List<SceneryPiece> pieces, Underpasses underpasses) {

    private static final Scenery NONE = new Scenery(List.of(), List.of(), Underpasses.none());
    /** How far ahead of its front, in cells, honey may touch a piece: its drips, and as much as that stands up over its cells. */
    private static final double TOUCHES = 2;

    public Scenery {
        draws = List.copyOf(draws);
        pieces = List.copyOf(pieces);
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
        List<SceneryPiece> drawn = new ArrayList<>();
        for (SceneryPiece piece : pieces) {
            float front = piece.frontRow(scale);
            if (piece.cover().isPresent()) {
                draws.add(PlacedDraw.of(new SceneryDraw(piece, SceneryDraw.Part.BACK), front - SceneryPiece.BACK));
                drawn.add(piece);
            }
            draws.add(PlacedDraw.of(new SceneryDraw(piece, SceneryDraw.Part.FRONT), front));
            drawn.add(piece);
        }
        return new Scenery(draws, drawn, Underpasses.of(roads, pieces, scale));
    }

    /**
     * The draws as {@code honey} runs over them: behind its lip from when that comes to a piece until it is past. What a road
     * runs over stays where it is, between those under it and those on it.
     */
    public List<PlacedDraw> under(HoneyDraw honey) {
        List<PlacedDraw> placed = new ArrayList<>(this.draws.size());
        for (int i = 0; i < this.draws.size(); i++) {
            PlacedDraw draw = this.draws.get(i);
            boolean covered = draw.foot() > honey.row() && isMet(this.pieces.get(i), honey);
            placed.add(covered ? PlacedDraw.of(draw.draw(), honey.row()) : draw);
        }
        return placed;
    }

    /** Whether {@code honey} has come down to {@code piece}, which nobody walks on. */
    private static boolean isMet(SceneryPiece piece, HoneyDraw honey) {
        boolean walkedOn = piece.cover().isPresent() && piece.cover().get().way() != SceneryPiece.Cover.Way.ANY;
        return !walkedOn && piece.landmark().x() * honey.cell() < honey.edge() && (piece.landmark().y() - TOUCHES) * honey.cell() < honey.front();
    }
}
