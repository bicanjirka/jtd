package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.PilgrimageTrainDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints the train of the Pilgrimage's cloak: three folds of cloth along the road, a trim of gold, its lamps sewn on. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class PilgrimageTrainArt {

    /** The folds, each tone from one seam to the next, the seams across the train from -1 to 1. */
    private static final double[] SEAMS = {-1, -0.42, 0.38, 1};
    private static final Color[] FOLDS = {PilgrimageArt.HOOD_DARK, PilgrimageArt.HOOD_SHADE, new Color(0x1E5F7C)};
    private static final Color[] OLD_FOLDS = {new Color(0x15394F), new Color(0x1F5A70), new Color(0x184758)};
    private static final Color TRIM = PilgrimageBeing.BELL;
    private static final Color LAMP = new Color(0xFFE9AE);
    private static final Color DEAD_LAMP = new Color(0x0C2233);
    private static final int STEPS_A_BAND = 4;
    private static final int COLUMNS = 3;
    private static final int ROWS = PilgrimagePoses.LAMPS_A_BAND / COLUMNS;
    private static final double HEM_WIDER = 1.45;
    /** How large a lamp is, as a share of the train's width: at the cloak, and what is left of that at the hem. */
    private static final double LAMP_SIZE = 0.106;
    private static final double LEFT_AT_HEM = 0.66;
    /** How large the lamps down its middle and those by its edges are, beside that. */
    private static final double LEADS = 1.2;
    private static final double FOLLOWS = 0.84;

    private PilgrimageTrainArt() {
    }

    /** A point of the train: its middle, and the way across it. */
    private record Rib(double x, double y, double acrossX, double acrossY) {

        double[] at(double across) {
            return new double[] {this.x + this.acrossX * across, this.y + this.acrossY * across};
        }
    }

    static void paint(Graphics2D g2, PilgrimageTrainDraw train, int scale) {
        if (train.course().size() < 2) {
            return;
        }
        Rib[] ribs = ribs(train);
        int bands = (train.lamps() + PilgrimagePoses.LAMPS_A_BAND - 1) / PilgrimagePoses.LAMPS_A_BAND;
        int last = Math.min(ribs.length - 1, bands * STEPS_A_BAND);
        if (train.lost() < 1f && train.lamps() % PilgrimagePoses.LAMPS_A_BAND == 0 && last < ribs.length - 1) {
            tear(g2, train, ribs, last, scale);
        }
        for (int band = 0; band * STEPS_A_BAND < last; band++) {
            int from = band * STEPS_A_BAND;
            int to = Math.min(last, from + STEPS_A_BAND);
            cloth(g2, ribs, from, to, band % 2 == 0 ? FOLDS : OLD_FOLDS, train.alpha());
        }
        if (last > 0) {
            trim(g2, train, ribs, last, scale);
            lamps(g2, train, ribs);
        }
    }

    private static Rib[] ribs(PilgrimageTrainDraw train) {
        List<Vec2> course = train.course();
        Rib[] ribs = new Rib[course.size()];
        for (int i = 0; i < ribs.length; i++) {
            Vec2 ahead = course.get(Math.max(0, i - 2));
            Vec2 behind = course.get(Math.min(ribs.length - 1, i + 2));
            double length = Math.max(1e-6, Math.hypot(behind.x() - ahead.x(), behind.y() - ahead.y()));
            double far = i / (double) (PilgrimagePoses.BANDS * STEPS_A_BAND);
            double half = train.width() / 2 * (0.55 + (HEM_WIDER - 0.55) * Math.min(1, far * 1.3));
            double nx = -(behind.y() - ahead.y()) / length;
            double ny = (behind.x() - ahead.x()) / length;
            double sway = Math.sin(i * 0.55 - train.seconds() * (2 + 4 * train.wind())) * train.width() * 0.22 * train.wind() * far;
            ribs[i] = new Rib(course.get(i).x() + nx * sway, course.get(i).y() + ny * sway, nx * half, ny * half);
        }
        return ribs;
    }

    private static void cloth(Graphics2D g2, Rib[] ribs, int from, int to, Color[] tones, double alpha) {
        for (int fold = 0; fold < tones.length; fold++) {
            g2.setColor(EnemyEffects.faded(tones[fold], alpha));
            g2.fill(strip(ribs, from, to, SEAMS[fold], SEAMS[fold + 1]));
        }
    }

    private static Path2D.Double strip(Rib[] ribs, int from, int to, double left, double right) {
        Path2D.Double strip = new Path2D.Double();
        for (int i = from; i <= to; i++) {
            double[] p = ribs[i].at(left);
            if (i == from) {
                strip.moveTo(p[0], p[1]);
            } else {
                strip.lineTo(p[0], p[1]);
            }
        }
        for (int i = to; i >= from; i--) {
            double[] p = ribs[i].at(right);
            strip.lineTo(p[0], p[1]);
        }
        strip.closePath();
        return strip;
    }

    private static void trim(Graphics2D g2, PilgrimageTrainDraw train, Rib[] ribs, int last, int scale) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(Math.max(0.03125f * scale, train.width() * 0.05f), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(TRIM, (0.35 + 0.6 * train.lit()) * train.alpha()));
        Path2D.Double edge = new Path2D.Double();
        for (int i = 0; i <= last; i++) {
            double[] at = ribs[i].at(-0.94);
            FlatShapes.to(edge, at[0], at[1]);
        }
        for (int i = last; i >= 0; i--) {
            double[] at = ribs[i].at(0.94);
            FlatShapes.to(edge, at[0], at[1]);
        }
        g2.draw(edge);
        g2.setStroke(stroke);
    }

    /** Its lamps: all of one state are one fill. */
    private static void lamps(Graphics2D g2, PilgrimageTrainDraw train, Rib[] ribs) {
        Path2D.Double dead = new Path2D.Double();
        Path2D.Double burning = new Path2D.Double();
        int bands = (train.lamps() + PilgrimagePoses.LAMPS_A_BAND - 1) / PilgrimagePoses.LAMPS_A_BAND;
        for (int lamp = 0; lamp < bands * PilgrimagePoses.LAMPS_A_BAND; lamp++) {
            boolean leads = lamp % COLUMNS == COLUMNS / 2;
            double along = (lamp / COLUMNS + (leads ? 0.35 : 0.85)) / ROWS * STEPS_A_BAND;
            int rib = (int) along;
            if (rib + 1 >= ribs.length) {
                break;
            }
            double[] a = ribs[rib].at((lamp % COLUMNS - 1) * 0.62);
            double[] b = ribs[rib + 1].at((lamp % COLUMNS - 1) * 0.62);
            double x = a[0] + (b[0] - a[0]) * (along - rib);
            double y = a[1] + (b[1] - a[1]) * (along - rib);
            double far = lamp / (double) PilgrimagePoses.LAMPS;
            boolean lit = lamp < train.lamps() && far < train.lit();
            double size = train.width() * LAMP_SIZE * (1 - (1 - LEFT_AT_HEM) * far) * (leads ? LEADS : FOLLOWS);
            double swell = 1 + Math.max(0, 1 - Math.abs(far - train.toll()) * 7) + (train.lit() < 1 ? Math.max(0, 1 - Math.abs(far - train.lit()) * 5) : 0);
            diamond(lit ? burning : dead, x, y, size * (lit ? swell : 0.9));
            if (lamp == train.lamps() && train.lost() < 1f) {
                pop(g2, x, y, train);
            }
        }
        g2.setColor(EnemyEffects.faded(DEAD_LAMP, train.alpha()));
        g2.fill(dead);
        g2.setColor(EnemyEffects.faded(LAMP, train.alpha()));
        g2.fill(burning);
    }

    /** The lamp that has just gone out bursts. */
    private static void pop(Graphics2D g2, double x, double y, PilgrimageTrainDraw train) {
        double t = train.lost();
        g2.setColor(EnemyEffects.faded(Color.WHITE, (1 - t) * train.alpha()));
        double reach = train.width() * (0.2 + 0.75 * Easing.out(t));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 * (2 * i + 1) + t;
            g2.fill(FlatShapes.sliver(x + Math.cos(a) * reach * t, y + Math.sin(a) * reach * t, x + Math.cos(a) * reach, y + Math.sin(a) * reach,
                    train.width() * 0.09));
        }
    }

    /** The band whose lamps are all out is torn off: it blows away in strips. */
    private static void tear(Graphics2D g2, PilgrimageTrainDraw train, Rib[] ribs, int from, int scale) {
        double t = train.lost();
        double alpha = (1 - t) * train.alpha();
        int to = Math.min(ribs.length - 1, from + STEPS_A_BAND);
        for (int fold = 0; fold < FOLDS.length; fold++) {
            double up = Easing.out(t) * train.width() * (0.7 + 0.5 * fold);
            double aside = (fold - 1) * Easing.out(t) * train.width() * 0.8;
            g2.translate(aside, -up);
            g2.setColor(EnemyEffects.faded(FOLDS[fold].brighter(), alpha));
            g2.fill(strip(ribs, from, to, SEAMS[fold], SEAMS[fold + 1]));
            g2.translate(-aside, up);
        }
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (train.width() * 0.16 * (1 - t)) + 0.015625f * scale));
        g2.setColor(EnemyEffects.faded(Color.WHITE, alpha));
        Path2D.Double rip = new Path2D.Double();
        for (int i = 0; i <= 6; i++) {
            double[] p = ribs[from].at(-1.2 + 2.4 * i / 6);
            FlatShapes.to(rip, p[0] + (i % 2 == 0 ? 0.09375 : -0.09375) * scale, p[1]);
        }
        g2.draw(rip);
        g2.setStroke(stroke);
    }

    /** Adds a flame to {@code path}. */
    static void diamond(Path2D.Double path, double x, double y, double r) {
        path.append(FlatShapes.diamond(x, y, r * 0.8, r), false);
    }
}
