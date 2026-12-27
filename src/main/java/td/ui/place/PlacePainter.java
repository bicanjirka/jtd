package td.ui.place;

import td.ui.paint.KeptPictures;
import td.ui.render.BoardDark;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceStage;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.util.LinkedHashMap;
import java.util.Map;

/** Paints the place a finished level lies in: its still relief into the ground's kept picture, and its life over that ground. */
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
