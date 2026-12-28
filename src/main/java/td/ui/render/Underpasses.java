package td.ui.render;

import td.path.Path;
import td.path.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the walkers of each road are under a standing piece or inside it, and the row that puts them there. A foot tells
 * before from behind and nothing else: on a bridge and under it are the same cells, so who is under comes from the road
 * walked. A road is under a piece where it runs, as authored, over the piece's covered ground that cover's way; its
 * walker is then under the piece wherever it stands on that ground, however it got there: on foot, carried back, or as
 * a fight turned its lane. So a road that ran both under a piece and over it could not be told apart there, and no level
 * has one.
 * <p>
 * A road is told by the path it was authored as, the very object: an enemy keeps its own through all a fight does to
 * the level's lanes, and through a change of act. No ground beyond the board's top edge is covered, and nothing that
 * stands there covers any: what comes over the edge shows by how far it has come.
 */
public final class Underpasses {

    private static final Underpasses NONE = new Underpasses(List.of(), List.of());
    /** Where, between a piece's back and its front, those inside it are painted: the further down the screen the later. */
    private static final float INSIDE = SceneryPiece.BACK / 2;
    private static final float INSIDE_SPAN = SceneryPiece.BACK / 4;
    /** How far before a piece's front a body that is never hidden is painted. */
    private static final float BEFORE = SceneryPiece.BACK / 2;

    /** The roads that pass under anything. */
    private final List<Path> roads;
    /** What each of them passes under. */
    private final List<List<Under>> unders;

    private Underpasses(List<Path> roads, List<List<Under>> unders) {
        this.roads = roads;
        this.unders = unders;
    }

    /** One covered ground in board pixels, the row its piece's front is painted at, and how far up or down from that row it reaches. */
    private record Under(float left, float top, float right, float bottom, float front, float deep) {

        boolean holds(float x, float y) {
            return x >= this.left && x <= this.right && y >= this.top && y <= this.bottom;
        }
    }

    /** Nothing stands over any road. */
    public static Underpasses none() {
        return NONE;
    }

    /** Those of {@code roads}, each as authored, under {@code pieces} on a board of {@code scale} pixels a cell. */
    public static Underpasses of(List<Path> roads, List<SceneryPiece> pieces, int scale) {
        List<Path> under = new ArrayList<>();
        List<List<Under>> unders = new ArrayList<>();
        for (Path road : roads) {
            List<Under> own = new ArrayList<>();
            for (SceneryPiece piece : pieces) {
                if (piece.cover().isPresent() && piece.row() >= 0 && runsUnder(road.points(), piece.cover().get(), scale)) {
                    own.add(under(piece, piece.cover().get(), scale));
                }
            }
            if (!own.isEmpty()) {
                under.add(road);
                unders.add(List.copyOf(own));
            }
        }
        return under.isEmpty() ? NONE : new Underpasses(List.copyOf(under), List.copyOf(unders));
    }

    /** Whether no road passes under anything. */
    public boolean isNone() {
        return this.roads.isEmpty();
    }

    /**
     * The row a walker of {@code road} that stands at {@code x, y} is painted at: {@code own}, its own, unless it is under
     * a piece there, which puts it between that piece's back and its front, with all it wears.
     */
    public BodyRow inside(Path road, float x, float y, float own) {
        List<Under> unders = this.under(road);
        for (int i = 0; i < unders.size(); i++) {
            Under under = unders.get(i);
            if (under.holds(x, y)) {
                return BodyRow.under(under.front() - INSIDE + INSIDE_SPAN * Math.clamp((own - under.front()) / under.deep(), -1f, 1f));
            }
        }
        return BodyRow.open(own);
    }

    /**
     * The row of a body of {@code road} that is never hidden, a boss or one in the air: {@code own} unless it is over a
     * piece's covered ground at {@code x, y}, which puts it just before that piece's front, so it is seen whole.
     */
    public BodyRow before(Path road, float x, float y, float own) {
        List<Under> unders = this.under(road);
        for (int i = 0; i < unders.size(); i++) {
            Under under = unders.get(i);
            if (under.holds(x, y)) {
                return BodyRow.open(Math.max(own, under.front() + BEFORE));
            }
        }
        return BodyRow.open(own);
    }

    private List<Under> under(Path road) {
        for (int i = 0; i < this.roads.size(); i++) {
            if (this.roads.get(i) == road) {
                return this.unders.get(i);
            }
        }
        return List.of();
    }

    /**
     * Whether a lane through {@code points} runs over {@code cover}'s ground its way anywhere: from where it comes onto
     * it, or begins on it, to where it leaves it, or ends.
     */
    private static boolean runsUnder(List<Vec2> points, SceneryPiece.Cover cover, int scale) {
        boolean on = false;
        double fromX = 0;
        double fromY = 0;
        double lastX = 0;
        double lastY = 0;
        for (int i = 0; i + 1 < points.size(); i++) {
            double x = points.get(i).x() / scale;
            double y = points.get(i).y() / scale;
            double dx = points.get(i + 1).x() / scale - x;
            double dy = points.get(i + 1).y() / scale - y;
            double enters = cover.crossedFrom(x, y, dx, dy, false);
            double leaves = cover.crossedFrom(x, y, dx, dy, true);
            if (Double.isNaN(enters) || enters > 0) {
                if (on && cover.takes(fromX, fromY, lastX, lastY)) {
                    return true;
                }
                on = false;
            }
            if (Double.isNaN(enters)) {
                continue;
            }
            if (!on) {
                fromX = x + enters * dx;
                fromY = y + enters * dy;
                on = true;
            }
            lastX = x + leaves * dx;
            lastY = y + leaves * dy;
        }
        return on && cover.takes(fromX, fromY, lastX, lastY);
    }

    private static Under under(SceneryPiece piece, SceneryPiece.Cover cover, int scale) {
        float front = piece.frontRow(scale);
        float top = (float) (Math.max(0, cover.y()) * scale);
        float bottom = (float) ((cover.y() + cover.tall()) * scale);
        return new Under((float) (cover.x() * scale), top, (float) ((cover.x() + cover.wide()) * scale), bottom, front,
                Math.max(Math.abs(top - front), Math.abs(bottom - front)) + scale);
    }
}
