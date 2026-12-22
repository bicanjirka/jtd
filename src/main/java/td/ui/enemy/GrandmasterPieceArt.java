package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.GrandmasterPieceDraw;
import td.ui.render.GrandmasterPlatesDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** Paints the Grandmaster's chess pieces, the cut it comes and goes in and the squares of its shield. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GrandmasterPieceArt {

    private static final int SIDES = 10;
    private static final int ROWS = 3;
    private static final double TILT = 0.72;
    /** How far in from a pane's sides its face lies, as a share of them. */
    private static final double PANE_EDGE = 0.09;
    /** A knight on its foot, a unit tall, facing right: its foot, its neck and head, the cut mane down its back, its mouth and its eye. */
    private static final double[][] PLINTH = {{-0.38, 0}, {0.38, 0}, {0.38, -0.1}, {0.28, -0.18}, {-0.3, -0.18}, {-0.38, -0.1}};
    private static final double[][] KNIGHT = {{0.24, -0.16}, {0.27, -0.32}, {0.12, -0.47}, {0.14, -0.53}, {0.32, -0.47}, {0.44, -0.48}, {0.51, -0.58},
        {0.47, -0.67}, {0.28, -0.83}, {0.2, -0.88}, {0.18, -1.04}, {0.05, -0.9}, {-0.12, -0.83}, {-0.26, -0.66}, {-0.31, -0.42}, {-0.26, -0.16}};
    private static final double[][] KNIGHT_MANE = {{0.05, -0.9}, {-0.12, -0.83}, {-0.26, -0.66}, {-0.31, -0.42}, {-0.26, -0.16}, {-0.12, -0.16},
        {-0.18, -0.3}, {-0.06, -0.38}, {-0.15, -0.5}, {-0.02, -0.58}, {-0.08, -0.7}, {0.06, -0.76}};
    private static final double[][] MOUTH = {{0.5, -0.555}, {0.31, -0.6}, {0.45, -0.52}};
    private static final double[][] EYE = {{0.3, -0.72}, {0.22, -0.69}, {0.17, -0.75}, {0.25, -0.77}};
    /** The round underside of its foot, seen once it has tipped. */
    private static final double UNDERSIDE = 0.15;
    /** The corner of its foot it tips back over, so that its muzzle ends up; how far over it lies, one more than another. */
    private static final double TIPS_AT = -0.38;
    private static final double LIES = Math.toRadians(90);
    private static final double LIES_APART = Math.toRadians(16);
    /** How much smaller it lies, and where its middle then is from where it stood, as shares of its height: on the lane's middle. */
    private static final double LIES_SMALLER = 0.22;
    private static final double LIES_ASIDE = 0.86;
    private static final double LIES_LOW = 0.34;
    /** The hole it comes up through. */
    private static final double[][] HOLE = {{-0.5, 0}, {-0.34, -0.15}, {0.34, -0.15}, {0.5, 0}, {0.34, 0.12}, {-0.34, 0.12}};
    private static final float EDGE = 0.07f;
    /** A tone under the body it plays for, so that that stays the brightest. */
    private static final Color COAT = BeingPainter.mix(GrandmasterBeing.IVORY, GrandmasterBeing.PLUM, 0.14);
    private static final Color MANE = BeingPainter.mix(GrandmasterBeing.IVORY, GrandmasterBeing.PLUM, 0.55);
    /** A king from its foot up: its foot, robe, collar, helm, visor and crown, and the side of it that is in the shade. */
    private static final double[][] FOOT = {{-0.3, 0}, {0.3, 0}, {0.3, -0.07}, {0.22, -0.12}, {-0.22, -0.12}, {-0.3, -0.07}};
    private static final double[][] ROBE = {{-0.21, -0.12}, {0.21, -0.12}, {0.1, -0.55}, {-0.1, -0.55}};
    private static final double[][] COLLAR = {{-0.24, -0.55}, {0.24, -0.55}, {0.16, -0.62}, {-0.16, -0.62}};
    private static final double[][] HELM = {{-0.11, -0.62}, {0.11, -0.62}, {0.15, -0.84}, {-0.15, -0.84}};
    private static final double[][] VISOR = {{-0.13, -0.77}, {0.13, -0.77}, {0.12, -0.71}, {-0.12, -0.71}};
    private static final double[][] CROWN = {{-0.17, -0.84}, {0.17, -0.84}, {0.25, -1.04}, {0.1, -0.92}, {0, -1.08}, {-0.1, -0.92}, {-0.25, -1.04}};
    private static final double[][] SHADE = {{0, 0}, {0.3, 0}, {0.3, -0.07}, {0.21, -0.12}, {0.1, -0.55}, {0.24, -0.55}, {0.16, -0.62}, {0.11, -0.62},
        {0.15, -0.84}, {0.17, -0.84}, {0.25, -1.04}, {0.1, -0.92}, {0, -1.08}};

    private GrandmasterPieceArt() {
    }

    static void paint(Graphics2D g2, GrandmasterPieceDraw draw) {
        switch (draw.piece()) {
            case RISING_KNIGHT -> rising(g2, draw);
            case TAKEN_KNIGHT -> taken(g2, draw);
            case KING -> king(g2, draw);
            case CUT -> cut(g2, draw);
        }
    }

    /** How far over a piece has fallen, in radians: faster and faster, then one small bounce. */
    private static double toppled(double t) {
        double over = t < 1 ? t * t : 1 - 0.12 * Math.max(0, Math.sin(Math.min(1, (t - 1) * 2) * Math.PI));
        return over * Math.PI / 2;
    }

    /** A knight taken, tipping over the back corner of its foot until it lies along the lane, its foot at one end and its head at the other. */
    private static void taken(Graphics2D g2, GrandmasterPieceDraw draw) {
        AffineTransform board = g2.getTransform();
        double over = toppled(draw.share() / GrandmasterPieceDraw.TOPPLED) / (Math.PI / 2);
        double tall = draw.tall() * (1 - LIES_SMALLER * over);
        double alpha = 1 - Easing.inOut(0.65, 1, draw.share());
        g2.translate(draw.x(), draw.y());
        g2.scale(draw.side() * tall, tall);
        g2.translate(LIES_ASIDE * over, LIES_LOW * over);
        g2.rotate(-over * (LIES + LIES_APART * (Noise.of(Math.round(draw.x())) - 0.5)), TIPS_AT, 0);
        knight(g2, alpha);
        Ellipse2D.Double underside = new Ellipse2D.Double(TIPS_AT, -UNDERSIDE * over, -2 * TIPS_AT, 2 * UNDERSIDE * over);
        g2.setColor(EnemyEffects.faded(MANE, alpha));
        g2.fill(underside);
        g2.setTransform(board);
    }

    /** One coming up whole through a hole in the ground, which shuts again under it. */
    private static void rising(Graphics2D g2, GrandmasterPieceDraw draw) {
        double up = Easing.out(draw.share());
        AffineTransform board = g2.getTransform();
        Shape clip = g2.getClip();
        g2.translate(draw.x(), draw.y());
        g2.scale(draw.side() * draw.tall(), draw.tall());
        g2.setColor(GrandmasterBeing.PLUM_DARK);
        g2.fill(FlatShapes.polygonAt(HOLE, 0, 0, Math.min(1, draw.share() * 5), 1));
        g2.clip(new Rectangle2D.Double(-1, -2, 2, 2.05));
        g2.translate(0, 1.1 * (1 - up));
        knight(g2, 1);
        g2.setTransform(board);
        g2.setClip(clip);
    }

    /** A knight a unit tall on its foot: pale, in a dark edge that parts it from pale ground. */
    private static void knight(Graphics2D g2, double alpha) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(EDGE, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(GrandmasterBeing.PLUM_DARK, alpha));
        g2.draw(FlatShapes.polygon(KNIGHT));
        g2.draw(FlatShapes.polygon(PLINTH));
        g2.setStroke(stroke);
        part(g2, KNIGHT, COAT, alpha);
        part(g2, KNIGHT_MANE, MANE, alpha);
        part(g2, PLINTH, GrandmasterBeing.SHADE, alpha);
        part(g2, MOUTH, GrandmasterBeing.PLUM_DARK, alpha);
        part(g2, EYE, GrandmasterBeing.PLUM_DARK, alpha);
    }

    private static void king(Graphics2D g2, GrandmasterPieceDraw draw) {
        double alpha = 1 - Easing.inOut(4.2, 4.9, draw.share());
        stand(g2, draw, toppled(draw.share()), () -> {
            part(g2, ROBE, GrandmasterBeing.PLUM, alpha);
            part(g2, FOOT, GrandmasterBeing.IVORY, alpha);
            part(g2, COLLAR, GrandmasterBeing.IVORY, alpha);
            part(g2, HELM, GrandmasterBeing.IVORY, alpha);
            part(g2, VISOR, GrandmasterBeing.PLUM, alpha);
            part(g2, CROWN, GrandmasterArt.light(false), alpha);
            part(g2, SHADE, GrandmasterBeing.PLUM, 0.4 * alpha);
        });
    }

    private static void part(Graphics2D g2, double[][] corners, Color color, double alpha) {
        g2.setColor(EnemyEffects.faded(color, alpha));
        g2.fill(FlatShapes.polygon(corners));
    }

    /** Paints a piece a unit tall at its foot, {@code over} fallen the way it faces. */
    private static void stand(Graphics2D g2, GrandmasterPieceDraw draw, double over, Runnable piece) {
        AffineTransform board = g2.getTransform();
        g2.translate(draw.x(), draw.y());
        g2.scale(draw.side(), 1);
        g2.rotate(over);
        g2.scale(draw.tall(), draw.tall());
        piece.run();
        g2.setTransform(board);
    }

    private static void cut(Graphics2D g2, GrandmasterPieceDraw draw) {
        double left = 1 - draw.share();
        double foot = draw.y() + draw.tall() * 0.15;
        double top = foot - draw.tall();
        g2.setColor(EnemyEffects.faded(GrandmasterArt.light(false), 0.7 * left));
        g2.fill(FlatShapes.sliver(draw.x(), top, draw.x(), foot, draw.tall() * 0.3 * left));
        g2.setColor(EnemyEffects.faded(Color.WHITE, Math.min(1, left * 1.5)));
        g2.fill(FlatShapes.sliver(draw.x(), top, draw.x(), foot, draw.tall() * 0.11 * left));
    }

    static void paint(Graphics2D g2, GrandmasterPlatesDraw plates) {
        Color color = switch (plates.against()) {
            case PHYSICAL -> GrandmasterArt.tincture(true);
            case MAGIC -> GrandmasterArt.tincture(false);
            case ALL -> GrandmasterBeing.IVORY;
        };
        // One that keeps out either kind stands lower: it is no answer to what hurt the order.
        int rows = plates.against() == GrandmasterPlatesDraw.Against.ALL ? 1 : ROWS;
        PaneRing ring = new PaneRing(new PaneRing.Ground(plates.x(), plates.y(), plates.ring(), TILT), plates.seconds() * 0.25, SIDES);
        double high = plates.height() / ROWS;
        double gone = Easing.out(plates.fallen());
        for (int i = 0; i < SIDES; i++) {
            if (ring.isBehind(i) != plates.behind()) {
                continue;
            }
            PaneRing.Pane pane = ring.pane(i);
            for (int r = 0; r < rows; r++) {
                boolean isPale = (i + r) % 2 == 0;
                double risen = Easing.clamp01(plates.risen() * 1.9 - 0.6 * r / ROWS - 0.3 * Noise.of(i * 3 + r));
                // It runs in over the ground, then folds up to stand.
                double in = Easing.out(risen / 0.6);
                double up = Easing.inOut(0.45, 1, risen) * Math.PI / 2;
                double alpha = (isPale ? 0.92 : 0.4) * Math.min(1, risen * 3) * (1 - plates.fallen()) * plates.alpha();
                if (isPale && Noise.of(i * 5 + r * 23) > plates.left() + 0.12) {
                    alpha *= 0.25;
                }
                double out = 1 + 1.6 * gone + 2.2 * (1 - in);
                double low = r * high * (1 - gone) * Math.sin(up);
                double tall = high * (1 - 0.7 * gone) * 0.94;
                double far = out + tall * Math.cos(up) / plates.ring();
                double top = low + tall * Math.sin(up);
                double lit = 0.2 * ring.lit(i) + 0.6 * plates.flash();
                if (isPale) {
                    // Its edge is under it, whole, so that what of it is seen is a line all round.
                    g2.setColor(EnemyEffects.faded(BeingPainter.mix(color, Color.WHITE, 0.78), alpha));
                    g2.fill(quad(pane, out, far, low, top, 0));
                    g2.setColor(EnemyEffects.faded(BeingPainter.mix(color, Color.WHITE, Math.min(1, 0.08 + lit)), alpha));
                    g2.fill(quad(pane, out, far, low, top, PANE_EDGE));
                } else {
                    g2.setColor(EnemyEffects.faded(BeingPainter.mix(BeingPainter.mix(color, GrandmasterBeing.PLUM_DARK, 0.35), Color.WHITE, Math.min(1, lit)), alpha));
                    g2.fill(quad(pane, out, far, low, top, 0));
                }
            }
        }
    }

    /** A pane from {@code out} to {@code far} rings out and from {@code low} to {@code top}, {@code in} of its size in from its sides. */
    private static Path2D.Double quad(PaneRing.Pane pane, double out, double far, double low, double top, double in) {
        double near = out + (far - out) * in;
        double end = far - (far - out) * in;
        double foot = low + (top - low) * in;
        double head = top - (top - low) * in;
        return FlatShapes.polygon(pane.at(near, in, foot), pane.at(near, 1 - in, foot), pane.at(end, 1 - in, head), pane.at(end, in, head));
    }
}
