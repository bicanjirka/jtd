package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Noise;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.ImmaculateBossDraw;
import td.ui.render.ImmaculateDraw;
import td.ui.render.ImmaculateLotusDraw;
import td.ui.render.ImmaculateLotusDraw.Petal;
import td.ui.render.ImmaculatePetalsDraw;
import td.ui.render.ImmaculatePetalsDraw.Loose;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Paints the lotus of the Immaculate, the petals it sheds, and its lights. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ImmaculateArt {

    private static final Color WHITE = BossLooks.of(EnemyLook.IMMACULATE).material().lit();
    private static final Color SHADE = BossLooks.of(EnemyLook.IMMACULATE).material().dark();
    private static final Color EDGE = new Color(0x6E7A9C);
    private static final Color GOLD = ImmaculateBeing.GOLD;
    private static final Color STAMEN = new Color(0xE9B94A);
    private static final Color UNDER = BossLooks.of(EnemyLook.IMMACULATE).dark();
    /** A petal no debuff stained shines white, whatever its boss's light. */
    private static final Color UNSTAINED = Color.WHITE;
    /** The stations along a petal, and its width at each beside its widest, in cells. */
    private static final double[] ALONG = {0, 0.28, 0.58, 0.84, 1};
    private static final double[] WIDE = {0.3, 0.82, 1, 0.6, 0};
    private static final double WIDEST = 0.2;
    /** Where a petal leaves the heart, in cells. */
    private static final double HEART = 0.24;
    private static final double HEART_DROP = 0.06;
    private static final double TILT = 0.84;
    private static final double LIFT = 0.66;
    /** Which way the light comes from, round the ground. */
    private static final double LIGHT_FROM = -2.2;
    private static final int STAMENS = 14;
    private static final int CHIPS = 14;
    private static final int DRAWN_RINGS = 3;

    private ImmaculateArt() {
    }

    static void paintOf(Graphics2D g2, ImmaculateBossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case ImmaculateLotusDraw lotus -> lotus(g2, lotus, scale);
            case ImmaculatePetalsDraw petals -> petals.petals().forEach(petal -> loose(g2, petal, scale));
            case ImmaculateDraw moment -> light(g2, moment);
        }
    }

    private static void lotus(Graphics2D g2, ImmaculateLotusDraw lotus, int scale) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(scale * 0.022f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (lotus.behind()) {
            double r = scale * HEART * 2;
            g2.setColor(EnemyEffects.faded(UNDER, 0.45 * lotus.alpha()));
            g2.fill(new Ellipse2D.Double(lotus.x() - r, lotus.y() - r * TILT, r * 2, r * 2 * TILT));
        }
        for (Petal petal : lotus.petals()) {
            if (petal.isBehind() == lotus.behind()) {
                petal(g2, lotus, petal, scale);
            }
        }
        if (lotus.behind()) {
            heart(g2, lotus, scale);
        }
        g2.setStroke(stroke);
    }

    /** The gold in the middle of it. */
    private static void heart(Graphics2D g2, ImmaculateLotusDraw lotus, int cell) {
        for (int i = 0; i < STAMENS; i++) {
            double a = i * EnemyEffects.TAU / STAMENS + lotus.petals().getFirst().angle();
            double out = cell * (HEART + 0.2);
            g2.setColor(EnemyEffects.faded(i % 2 == 0 ? GOLD : STAMEN, lotus.alpha()));
            g2.fill(FlatShapes.sliver(lotus.x() + Math.cos(a) * cell * 0.1, lotus.y() + Math.sin(a) * cell * 0.1 * TILT,
                    lotus.x() + Math.cos(a) * out, lotus.y() + Math.sin(a) * out * TILT - cell * 0.1, cell * 0.07));
        }
    }

    /** Where the stations of one petal are on the screen: along its midrib and both its edges. */
    private record Outline(double[][] mid, double[][] left, double[][] right) {

        static Outline of(ImmaculateLotusDraw lotus, Petal petal, int scale) {
            double cos = Math.cos(petal.angle());
            double sin = Math.sin(petal.angle());
            double widest = WIDEST * Math.min(1, petal.reach()) * (1 + 0.35 * Math.max(0, petal.reach() - 1));
            Outline line = new Outline(new double[ALONG.length][], new double[ALONG.length][], new double[ALONG.length][]);
            double out = HEART;
            double up = 0;
            for (int i = 0; i < ALONG.length; i++) {
                if (i > 0) {
                    double step = (ALONG[i] - ALONG[i - 1]) * petal.reach();
                    double rise = petal.raised() * (0.8 + 0.2 * (ALONG[i] + ALONG[i - 1]));
                    out += step * Math.cos(rise);
                    up += step * Math.sin(rise);
                }
                double w = widest * WIDE[i];
                line.mid[i] = placed(lotus, out * cos, out * sin, up, scale);
                line.left[i] = placed(lotus, out * cos + w * sin, out * sin - w * cos, up + w * 0.2, scale);
                line.right[i] = placed(lotus, out * cos - w * sin, out * sin + w * cos, up + w * 0.2, scale);
            }
            return line;
        }

        private static double[] placed(ImmaculateLotusDraw lotus, double x, double y, double z, int scale) {
            return new double[] {lotus.x() + x * scale, lotus.y() + (y * TILT + HEART_DROP - z * LIFT) * scale};
        }
    }

    /** Two flat halves along a midrib, curving up to a point. */
    private static void petal(Graphics2D g2, ImmaculateLotusDraw lotus, Petal petal, int scale) {
        Outline line = Outline.of(lotus, petal, scale);
        g2.setColor(EnemyEffects.faded(tone(petal, petal.angle() - 0.8), lotus.alpha()));
        g2.fill(between(line.mid(), line.left()));
        g2.setColor(EnemyEffects.faded(tone(petal, petal.angle() + 0.8), lotus.alpha()));
        g2.fill(between(line.mid(), line.right()));
        g2.setColor(EnemyEffects.faded(EDGE, 0.55 * lotus.alpha()));
        g2.draw(between(line.left(), line.right()));
        if (petal.mended()) {
            mend(g2, lotus, line, scale);
        }
    }

    /** A crack filled with gold. */
    private static void mend(Graphics2D g2, ImmaculateLotusDraw lotus, Outline line, int scale) {
        Path2D.Double crack = new Path2D.Double();
        crack.moveTo(line.mid()[4][0], line.mid()[4][1]);
        crack.lineTo((line.mid()[3][0] + line.left()[3][0]) / 2, (line.mid()[3][1] + line.left()[3][1]) / 2);
        crack.lineTo((line.mid()[2][0] + line.right()[2][0]) / 2, (line.mid()[2][1] + line.right()[2][1]) / 2);
        crack.lineTo((line.mid()[1][0] + line.left()[1][0]) / 2, (line.mid()[1][1] + line.left()[1][1]) / 2);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(scale * 0.05f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(GOLD, lotus.alpha()));
        g2.draw(crack);
        g2.setStroke(stroke);
    }

    /** From the start of {@code one} to its end, and back along {@code other}. */
    private static Path2D.Double between(double[][] one, double[][] other) {
        double[][] corners = new double[one.length + other.length][];
        for (int i = 0; i < one.length; i++) {
            corners[i] = one[i];
            corners[corners.length - 1 - i] = other[i];
        }
        return FlatShapes.polygon(corners);
    }

    private static Color tone(Petal petal, double faces) {
        double lit = 0.5 + 0.5 * Math.cos(faces - LIGHT_FROM);
        Color clean = BeingPainter.mix(BeingPainter.mix(SHADE, WHITE, 0.25 + 0.75 * lit), Color.WHITE, petal.lit());
        return petal.stain().isEmpty() ? clean : BeingPainter.mix(clean, shaded(MarkerLooks.dye(petal.stain().get()), lit), petal.stained());
    }

    private static Color shaded(Color color, double lit) {
        return lit > 0.5 ? BeingPainter.mix(color, Color.WHITE, (lit - 0.5) * 0.4) : BeingPainter.mix(color, Color.BLACK, (0.5 - lit) * 0.6);
    }

    /** A petal come off it, flat. */
    private static void loose(Graphics2D g2, Loose loose, int cell) {
        double l = loose.reach() * cell / 2;
        double w = l * 0.42;
        Color color = loose.stain().map(MarkerLooks::dye).orElse(WHITE);
        AffineTransform board = g2.getTransform();
        g2.translate(loose.x(), loose.y() - loose.high());
        g2.scale(1, TILT);
        g2.rotate(loose.turn());
        double[] tail = {-l, 0};
        double[] tip = {l, 0};
        g2.setColor(EnemyEffects.faded(shaded(color, 0.85), loose.alpha()));
        g2.fill(FlatShapes.polygon(tail, new double[] {-l * 0.3, -w * 0.8}, new double[] {l * 0.35, -w}, tip));
        g2.setColor(EnemyEffects.faded(shaded(color, 0.1), loose.alpha()));
        g2.fill(FlatShapes.polygon(tail, new double[] {-l * 0.3, w * 0.8}, new double[] {l * 0.35, w}, tip));
        g2.setTransform(board);
    }

    private static void light(Graphics2D g2, ImmaculateDraw draw) {
        Color color = draw.stain().map(MarkerLooks::dye).orElse(UNSTAINED);
        switch (draw.piece()) {
            case RIPPLE -> ring(g2, draw, 0.4 + 0.6 * Easing.out(draw.share()), color, 0.95 * (1 - draw.share()));
            case DRAWN_IN -> {
                for (int i = 0; i < DRAWN_RINGS; i++) {
                    double in = EnemyEffects.frac(draw.share() * 1.5 + i / (double) DRAWN_RINGS);
                    ring(g2, draw, 1 - 0.75 * in, color, 0.7 * Math.sin(Math.PI * in));
                }
            }
            case SHINE -> Glows.paint(g2, draw.x(), draw.y(), draw.reach() * (0.6 + 0.4 * draw.share()), color,
                    0.65 * draw.share() * draw.alpha());
            case CHIPS -> chips(g2, draw);
        }
    }

    private static void ring(Graphics2D g2, ImmaculateDraw draw, double share, Color color, double alpha) {
        double r = draw.reach() * share;
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(draw.reach() * 0.045f));
        g2.setColor(EnemyEffects.faded(color, alpha * draw.alpha()));
        g2.draw(new Ellipse2D.Double(draw.x() - r, draw.y() - r * TILT, r * 2, r * 2 * TILT));
        g2.setStroke(stroke);
    }

    /** White shards flying off it, and gold among them. */
    private static void chips(Graphics2D g2, ImmaculateDraw draw) {
        double t = draw.share();
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * 0.7, GOLD, 0.6 * (1 - t) * draw.alpha());
        for (int i = 0; i < CHIPS; i++) {
            double a = (i + Noise.of(i)) * EnemyEffects.TAU / CHIPS;
            double near = draw.reach() * (0.2 + 0.6 * Easing.out(t)) * (0.6 + 0.4 * Noise.of(i + 9));
            double far = near + draw.reach() * 0.24 * (1 - t);
            g2.setColor(EnemyEffects.faded(i % 3 == 0 ? GOLD : WHITE, (1 - t * t) * draw.alpha()));
            g2.fill(FlatShapes.sliver(draw.x() + Math.cos(a) * near, draw.y() + Math.sin(a) * near * TILT,
                    draw.x() + Math.cos(a) * far, draw.y() + Math.sin(a) * far * TILT, draw.reach() * 0.07));
        }
    }
}
