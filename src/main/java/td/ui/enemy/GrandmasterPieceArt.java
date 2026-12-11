package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.render.GrandmasterPieceDraw;
import td.ui.render.GrandmasterPlatesDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/** Paints the Grandmaster's chess pieces, the cut it comes and goes in and the squares of its shield. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GrandmasterPieceArt {

    private static final int SIDES = 10;
    private static final int ROWS = 3;
    private static final double TILT = 0.72;
    /** A knight and a king standing on their foot, a unit tall, the knight facing right. */
    private static final double[][] KNIGHT = {{-0.34, 0}, {0.36, 0}, {0.36, -0.1}, {0.25, -0.17}, {0.2, -0.36}, {0.1, -0.5}, {0.38, -0.46},
        {0.47, -0.58}, {0.3, -0.8}, {0.2, -1}, {0.08, -0.88}, {-0.12, -0.82}, {-0.28, -0.6}, {-0.3, -0.3}, {-0.25, -0.17}, {-0.34, -0.1}};
    private static final double[][] KNIGHT_MANE = {{0.2, -1}, {0.08, -0.88}, {-0.12, -0.82}, {-0.28, -0.6}, {-0.3, -0.3}, {-0.25, -0.17},
        {-0.34, -0.1}, {-0.34, 0}, {-0.02, 0}, {-0.08, -0.4}, {0.02, -0.7}};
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
        double t = draw.share();
        switch (draw.piece()) {
            case RISING_KNIGHT -> knight(g2, draw, 0, 0.75 * t, Easing.out(t));
            case TAKEN_KNIGHT -> knight(g2, draw, toppled(t * 2.2), 1 - Easing.inOut(0.6, 1, t), 1);
            case KING -> king(g2, draw);
            case CUT -> cut(g2, draw);
        }
    }

    /** How far over a piece has fallen, in radians: faster and faster, then one small bounce. */
    private static double toppled(double t) {
        double over = t < 1 ? t * t : 1 - 0.12 * Math.max(0, Math.sin(Math.min(1, (t - 1) * 2) * Math.PI));
        return over * Math.PI / 2;
    }

    private static void knight(Graphics2D g2, GrandmasterPieceDraw draw, double over, double alpha, double grown) {
        stand(g2, draw, over, grown, () -> {
            part(g2, KNIGHT, GrandmasterArt.IVORY, alpha);
            part(g2, KNIGHT_MANE, BeingPainter.mix(GrandmasterArt.IVORY, GrandmasterArt.PLUM, 0.45), alpha);
        });
    }

    private static void king(Graphics2D g2, GrandmasterPieceDraw draw) {
        double alpha = 1 - Easing.inOut(4.2, 4.9, draw.share());
        stand(g2, draw, toppled(draw.share()), 1, () -> {
            part(g2, ROBE, GrandmasterArt.PLUM, alpha);
            part(g2, FOOT, GrandmasterArt.IVORY, alpha);
            part(g2, COLLAR, GrandmasterArt.IVORY, alpha);
            part(g2, HELM, GrandmasterArt.IVORY, alpha);
            part(g2, VISOR, GrandmasterArt.PLUM, alpha);
            part(g2, CROWN, GrandmasterArt.light(false), alpha);
            part(g2, SHADE, GrandmasterArt.PLUM, 0.4 * alpha);
        });
    }

    private static void part(Graphics2D g2, double[][] corners, Color color, double alpha) {
        g2.setColor(EnemyEffects.faded(color, alpha));
        g2.fill(BossShapes.polygon(corners));
    }

    /** Paints a piece a unit tall at its foot, {@code over} fallen the way it faces. */
    private static void stand(Graphics2D g2, GrandmasterPieceDraw draw, double over, double grown, Runnable piece) {
        AffineTransform board = g2.getTransform();
        g2.translate(draw.x(), draw.y());
        g2.scale(draw.side(), 1);
        g2.rotate(over);
        g2.scale(draw.tall() * grown, draw.tall() * grown);
        piece.run();
        g2.setTransform(board);
    }

    private static void cut(Graphics2D g2, GrandmasterPieceDraw draw) {
        double left = 1 - draw.share();
        double foot = draw.y() + draw.tall() * 0.15;
        double top = foot - draw.tall();
        g2.setColor(EnemyEffects.faded(GrandmasterArt.light(false), 0.7 * left));
        g2.fill(BossShapes.sliver(draw.x(), top, draw.x(), foot, draw.tall() * 0.3 * left));
        g2.setColor(EnemyEffects.faded(Color.WHITE, Math.min(1, left * 1.5)));
        g2.fill(BossShapes.sliver(draw.x(), top, draw.x(), foot, draw.tall() * 0.11 * left));
    }

    static void paint(Graphics2D g2, GrandmasterPlatesDraw plates) {
        Color color = switch (plates.against()) {
            case PHYSICAL -> GrandmasterArt.tincture(true);
            case MAGIC -> GrandmasterArt.tincture(false);
            case ALL -> GrandmasterArt.IVORY;
        };
        // One that keeps out either kind stands lower: it is no answer to what hurt the order.
        int rows = plates.against() == GrandmasterPlatesDraw.Against.ALL ? 1 : ROWS;
        double step = EnemyEffects.TAU / SIDES;
        double turn = plates.seconds() * 0.25;
        double high = plates.height() / ROWS;
        double gone = Easing.out(plates.fallen());
        for (int i = 0; i < SIDES; i++) {
            double a0 = turn + i * step;
            double a1 = a0 + step;
            if (Math.sin((a0 + a1) / 2) < 0 != plates.behind()) {
                continue;
            }
            for (int r = 0; r < rows; r++) {
                boolean isPale = (i + r) % 2 == 0;
                double risen = Easing.clamp01(plates.risen() * 1.9 - 0.6 * r / ROWS - 0.3 * BossShapes.noise(i * 3 + r));
                // It runs in over the ground, then folds up to stand.
                double in = Easing.out(risen / 0.6);
                double up = Easing.inOut(0.45, 1, risen) * Math.PI / 2;
                double alpha = (isPale ? 0.85 : 0.28) * Math.min(1, risen * 3) * (1 - plates.fallen()) * plates.alpha();
                if (isPale && BossShapes.noise(i * 5 + r * 23) > plates.left() + 0.12) {
                    alpha *= 0.25;
                }
                double out = plates.ring() * (1 + 1.6 * gone + 2.2 * (1 - in));
                double low = plates.y() - r * high * (1 - gone) * Math.sin(up);
                double tall = high * (1 - 0.7 * gone) * 0.94;
                double far = out + tall * Math.cos(up);
                double top = low - tall * Math.sin(up);
                double[][] plate = {{plates.x() + Math.cos(a0) * out, low + Math.sin(a0) * out * TILT},
                    {plates.x() + Math.cos(a1) * out, low + Math.sin(a1) * out * TILT},
                    {plates.x() + Math.cos(a1) * far, top + Math.sin(a1) * far * TILT},
                    {plates.x() + Math.cos(a0) * far, top + Math.sin(a0) * far * TILT}};
                double lit = 0.1 * (1 - Math.cos((a0 + a1) / 2)) + 0.6 * plates.flash();
                g2.setColor(EnemyEffects.faded(BeingPainter.mix(color, Color.WHITE, Math.min(1, lit)), alpha));
                g2.fill(BossShapes.polygon(plate));
            }
        }
    }
}
