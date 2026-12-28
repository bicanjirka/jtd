package td.ui.place;

import td.board.Landmark;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.paint.SweepReach;
import td.ui.render.BoardDark;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceStage;
import td.ui.render.SceneryDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Paints the place a finished level lies in: its still relief into the ground's kept picture, its life over that ground,
 * and what stands on it piece by piece, as the scene comes to each.
 */
public final class PlacePainter {

    private static final KeptPictures.Part<KeptPlaces> KEPT = KeptPictures.Part.of(_ -> new KeptPlaces());

    private PlacePainter() {
    }

    /** The places cut lately: working one out costs more than painting it, and a ground is laid in several paints. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class KeptPlaces {

        /** The ground shown, the one that comes and either of them turned over. */
        private static final int MOST_KEPT = 4;

        private final Map<Place.Site, Place> kept = new LinkedHashMap<>(MOST_KEPT * 2, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Place.Site, Place> eldest) {
                return this.size() > MOST_KEPT;
            }
        };

        Place of(Place.Site site) {
            return this.kept.computeIfAbsent(site, Place.Site::place);
        }
    }

    /** A board in pixels: {@code width} by {@code height}, {@code scale} a cell, its ground's marks {@code turned} over or not. */
    public record Board(int scale, int width, int height, boolean turned) {
    }

    /**
     * A ground that is still coming: the place's stage {@code before} the one the frame asks for shows wherever the new
     * ground has not spread yet, which it has {@code far} of the way out from the middle of the board (as
     * {@code SweepReach} measures it), 0 while it is still laid.
     */
    public record Coming(PlaceStage before, double far) {
    }

    /**
     * How what stands on a place is seen in one paint of the board: at the moment {@code place} describes, on a ground in
     * {@code dark}, under {@code light}, and with the ground of its stage still {@code coming}, if it is.
     */
    public record Seen(PlaceDraw place, BoardDark dark, SceneLight light, Optional<Coming> coming) {
    }

    /** What stands on one place, for one paint of the board: found once, then painted piece by piece. */
    public static final class Standing {

        private final Place place;
        /** The place in the stage before, which a piece shows until the spreading ground has come to its foot. */
        private final Optional<Place> before;
        private final Board board;
        private final Seen seen;

        private Standing(Place place, Optional<Place> before, Board board, Seen seen) {
            this.place = place;
            this.before = before;
            this.board = board;
            this.seen = seen;
        }

        /** Paints {@code piece} where it stands. */
        public void paint(Graphics2D g2, SceneryDraw piece) {
            Place shown = this.before.filter(_ -> !this.isReached(piece.piece().landmark())).orElse(this.place);
            inCells(g2, this.board, () -> shown.paintStanding(g2, piece, this.seen));
        }

        /** Whether the ground that is still coming has come to the foot of {@code at}. */
        private boolean isReached(Landmark at) {
            double middleX = (double) this.board.width() / this.board.scale() / 2;
            double middleY = (double) this.board.height() / this.board.scale() / 2;
            double away = Math.hypot(at.x() + at.wide() / 2.0 - middleX, at.y() + at.tall() - middleY);
            double far = this.seen.coming().map(Coming::far).orElse(1.0);
            return away < SweepReach.front(far, Math.hypot(middleX, middleY));
        }
    }

    /** What stands on the place of {@code seen} on {@code board}, to paint through the paint of the board that is open. */
    public static Standing standing(Seen seen, Board board) {
        return new Standing(kept(seen.place().stage(), board), seen.coming().map(coming -> kept(coming.before(), board)), board, seen);
    }

    /** The relief of {@code stage} over the whole of {@code board}. */
    public static void paintRelief(Graphics2D g2, PlaceStage stage, Board board) {
        inCells(g2, board, () -> kept(stage, board).paintRelief(g2));
    }

    /** What stirs of {@code place} on {@code board}, whose ground is in {@code dark}. */
    public static void paintLife(Graphics2D g2, PlaceDraw place, Board board, BoardDark dark) {
        if (place.life() > 0 || place.torn() > 0 || place.spread() < 1) {
            inCells(g2, board, () -> kept(place.stage(), board).paintLife(g2, place, dark));
        }
    }

    private static Place kept(PlaceStage stage, Board board) {
        return KeptPictures.current().part(KEPT).of(new Place.Site(stage, board));
    }

    private static void inCells(Graphics2D g2, Board board, Runnable painting) {
        AffineTransform before = g2.getTransform();
        Stroke stroke = g2.getStroke();
        Object control = g2.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.scale(board.scale(), board.scale());
        painting.run();
        g2.setTransform(before);
        g2.setStroke(stroke);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, control == null ? RenderingHints.VALUE_STROKE_DEFAULT : control);
    }
}
