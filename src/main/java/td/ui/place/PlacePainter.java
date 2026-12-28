package td.ui.place;

import td.board.Landmark;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.KeptPictures;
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

    /** In cells: over how much of its way the front of a ground that spreads turns what stands there. */
    private static final double TURNS_WITHIN = 1.8;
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

        void take(CutPlace cut) {
            this.kept.put(cut.site, cut.place);
        }
    }

    /** A place worked out by one painter for another to keep, which owns it from then on. */
    public static final class CutPlace {

        private final Place.Site site;
        private final Place place;

        private CutPlace(Place.Site site, Place place) {
            this.site = site;
            this.place = place;
        }
    }

    /** A board in pixels: {@code width} by {@code height}, {@code scale} a cell, its ground's marks {@code turned} over or not. */
    public record Board(int scale, int width, int height, boolean turned) {
    }

    /**
     * A ground that is still coming: the place's stage {@code before} the one the frame asks for shows wherever the new
     * ground has not spread yet, which it has {@code far} of the way out from where it begins to (as
     * {@code SweepReach} measures it), 0 while it is still laid.
     */
    public record Coming(PlaceStage before, double far) {
    }

    /** A ground that has swept {@code swept} of the way {@code from} a place in cells over a board whose farthest corner is {@code farthest} cells from there. */
    public record Reach(Vec2 from, double farthest, double swept) {

        private static Reach over(Place.Site site, Vec2 from, double swept) {
            return new Reach(from, Math.hypot(Math.max(from.x(), site.wide() - from.x()), Math.max(from.y(), site.tall() - from.y())), swept);
        }

        /** How far past {@code x, y}, in cells, the middle of its edge is. */
        private double past(double x, double y) {
            return SweepReach.front(this.swept, this.farthest) - this.away(x, y);
        }

        /** How much of it lies over the ground at {@code x, y}, in cells. */
        public double share(double x, double y) {
            return SweepReach.share(this.swept, this.farthest, this.away(x, y));
        }

        private double away(double x, double y) {
            return Math.hypot(x - this.from.x(), y - this.from.y());
        }
    }

    /**
     * How what stands on a place is seen in one paint of the board: at the moment {@code place} describes, on a ground
     * painted in {@code dark}, and with the ground of its stage still {@code coming}, if it is.
     */
    public record Seen(PlaceDraw place, BoardDark dark, Optional<Coming> coming) {
    }

    /** What stands on one place, for one paint of the board: found once, then painted piece by piece. */
    public static final class Standing {

        private final SceneryPlace place;
        /** The place in the stage before, which a piece shows until the spreading ground has come to its foot. */
        private final Optional<SceneryPlace> before;
        private final Board board;
        private final Seen seen;
        private final Reach ground;
        private final Reach dark;

        private Standing(Place place, Optional<Place> before, Board board, Seen seen, double far) {
            this.place = sceneryOf(place);
            this.before = before.map(Standing::sceneryOf);
            this.board = board;
            this.seen = seen;
            Place.Site site = new Place.Site(seen.place().stage(), board);
            this.ground = Reach.over(site, place.spreadsFrom(site), far);
            this.dark = Reach.over(site, site.inCells(new Vec2(seen.dark().x(), seen.dark().y())), seen.dark().swept());
        }

        private static SceneryPlace sceneryOf(Place place) {
            return place.scenery().orElseThrow(() -> new IllegalStateException("The motif says its place draws landmarks, but it does not: " + place.getClass().getSimpleName()));
        }

        /** Paints {@code piece} where it stands. */
        public void paint(Graphics2D g2, SceneryDraw piece) {
            Landmark at = piece.piece().landmark();
            SceneryPlace.Moment moment = new SceneryPlace.Moment(this.seen.place(), this::cover);
            inCells(g2, this.board, () -> this.before.ifPresentOrElse(
                    last -> this.place.paintTurning(g2, piece, last, this.turned(at), moment),
                    () -> this.place.paintStanding(g2, piece, moment)));
        }

        /** Paints the light that changes in play of what stands, on the ground before anything else lies there. */
        public void paintLight(Graphics2D g2) {
            inCells(g2, this.board, () -> this.place.paintLight(g2, this.seen.place(),
                    at -> (this.before.isPresent() ? this.turned(at) : 1) * (1 - this.cover(HiveMap.middle(at)))));
        }

        /** How far the front of the ground that is still coming has passed the foot of {@code at}. */
        private double turned(Landmark at) {
            return Easing.inOut(this.ground.past(at.x() + at.wide() / 2.0, at.y() + at.tall()) / TURNS_WITHIN + 0.5);
        }

        /** How much the dark covers of the ground at {@code at}, in cells. */
        private double cover(Vec2 at) {
            BoardDark dark = this.seen.dark();
            return dark.coverUnder(dark.isSettled() ? 1 : this.dark.share(at.x(), at.y()));
        }
    }

    /** What stands on the place of {@code seen} on {@code board}, to paint through the paint of the board that is open; empty for a place that draws nothing that stands. */
    public static Optional<Standing> standing(Seen seen, Board board) {
        if (!seen.place().stage().motif().drawsLandmarks()) {
            return Optional.empty();
        }
        Place now = kept(seen.place().stage(), board);
        // A scene turns what stands by its own time: under a boss's last dark the ground beneath may be all turned already.
        Optional<Coming> scene = seen.place().scene().filter(told -> !TurnTimes.isOver(told.seconds()))
                .map(told -> new Coming(told.before(), seen.place().spread()));
        Optional<Coming> coming = seen.place().scene().isPresent() ? scene : seen.coming();
        return Optional.of(new Standing(now, coming.map(last -> kept(last.before(), board)), board, seen, coming.map(Coming::far).orElse(1.0)));
    }

    /** Where on {@code board}, in cells, the ground of {@code stage} begins to spread over the one before it. */
    public static Vec2 spreadsFrom(PlaceStage stage, Board board) {
        return kept(stage, board).spreadsFrom(new Place.Site(stage, board));
    }

    /** How far the ground of {@code stage} has come on {@code board} over the one before it, {@code coming} as it is. */
    public static Reach reach(PlaceStage stage, Coming coming, Board board) {
        return Reach.over(new Place.Site(stage, board), spreadsFrom(stage, board), coming.far());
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

    /** The place of {@code stage} on {@code board}, to hand to another painter. The one that worked it out paints it no more. */
    public static CutPlace cutPlace(PlaceStage stage, Board board) {
        return new CutPlace(new Place.Site(stage, board), kept(stage, board));
    }

    /** Has the painter whose paint is open keep {@code cut}. */
    public static void take(CutPlace cut) {
        KeptPictures.current().part(KEPT).take(cut);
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
