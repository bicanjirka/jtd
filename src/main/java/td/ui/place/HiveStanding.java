package td.ui.place;

import td.board.Landmark;
import td.ui.render.SceneryPiece;

import java.util.List;
import java.util.Optional;

/**
 * What stands on the hive's place: which landmarks, the row each sorts at and the ground of a road it covers. The same all
 * level long: what bars a road is a piece that shows nothing once its road is open, so it goes when the ground of the
 * round that opens it has reached it, as all else changes.
 */
final class HiveStanding {

    /**
     * In cells: how far before the bridge's far edge whoever comes under it is under it, so that what it wears below its
     * feet is not painted on the deck, and how far before its near one it is out.
     */
    private static final double COMES = 0.5;
    private static final double GOES = 0.3;

    private HiveStanding() {
    }

    static List<SceneryPiece> of(List<Landmark> landmarks) {
        return landmarks.stream().map(HiveStanding::standing).flatMap(Optional::stream).toList();
    }

    private static Optional<SceneryPiece> standing(Landmark at) {
        SceneryPiece piece = SceneryPiece.of(at);
        return switch (at.kind()) {
            case POND, RIVER, WAX -> Optional.empty();
            case HOUSE, MILL, PEAK, TREE, BARRICADE, HURDLE, CART, RUBBLE -> Optional.of(piece);
            // Whoever has come out through one of these stands before it, however large: so each sorts where its mouth begins.
            case CITY -> Optional.of(mouth(piece, SceneryPiece.Cover.of(at.x(), at.y() + 1, 1, 1)));
            case CHAMBER -> Optional.of(mouth(piece, SceneryPiece.Cover.of(at.x() + 1, at.y() + 1, 1, 1)));
            case VILLAGE_HIVE -> Optional.of(mouth(piece, SceneryPiece.Cover.of(at.x() + 0.2, at.y() + 1, 0.8, 1)));
            case BRIDGE -> Optional.of(piece.sortedAt(at.y()).over(SceneryPiece.Cover.of(at.x(), at.y() - COMES, at.wide(), at.tall() + COMES - GOES)
                    .of(SceneryPiece.Cover.Way.DOWN)));
        };
    }

    private static SceneryPiece mouth(SceneryPiece piece, SceneryPiece.Cover ground) {
        return piece.sortedAt(ground.y()).over(ground);
    }
}
