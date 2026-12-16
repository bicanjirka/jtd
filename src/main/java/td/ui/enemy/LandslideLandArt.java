package td.ui.enemy;

import td.ui.paint.Easing;
import td.ui.paint.HeightField;
import td.ui.paint.KeptPictures;
import td.ui.paint.Noise;
import td.ui.paint.StillPicture;
import td.ui.render.LandslideLandDraw;
import td.ui.render.LandslideLandDraw.Rise;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints the land the Landslide raises as a map shows land: a flat step of it for each height it passes. The hills are
 * the board's own, always in the same places: a body near one raises it, and it sinks once none is.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LandslideLandArt {

    /** The heights it steps at, lowest first, and what each step is filled with. */
    private static final double[] STEPS = {0.12, 0.34, 0.6, 0.86, 1.14};
    private static final Color[] FILLS = {new Color(0x1C2C22), new Color(0x2A402A), new Color(0x3E562F), new Color(0x5C7639), new Color(0x7C9448)};
    private static final Color LINE = new Color(0x9CC46A);
    private static final double FILL_ALPHA = 0.46;
    private static final double LINE_ALPHA = 0.36;
    private static final float EDGE_CELLS = 0.03125f;
    /** How far apart its height is taken, in cells. */
    private static final double APART_CELLS = 0.42;
    /** How far apart the hills stand, how far off its place one may be, and how wide and high the least and the greatest are. */
    private static final double HILLS_CELLS = 1.15;
    private static final double ASTRAY_CELLS = 0.38;
    private static final double[] HILL_WIDE = {1.15, 1.6};
    private static final double[] HILL_HIGH = {0.5, 1.05};
    /** How much of the way out from a body a hill is raised whole. */
    private static final double WHOLE = 0.3;
    private static final double HIGHEST = 1.5;

    private static final KeptPictures.Part<StillPicture> KEPT = KeptPictures.Part.of(_ -> new StillPicture());

    private LandslideLandArt() {
    }

    static void paint(Graphics2D g2, LandslideLandDraw land, int scale) {
        if (land.rises().isEmpty()) {
            return;
        }
        KeptPictures.current().part(KEPT).paint(g2, land, reach(land, scale), g -> draw(g, land, scale));
    }

    private static void draw(Graphics2D g2, LandslideLandDraw land, int scale) {
        HeightField heights = heights(land, scale);
        Stroke before = g2.getStroke();
        g2.setStroke(new BasicStroke(EDGE_CELLS * scale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL));
        Path2D.Double lines = new Path2D.Double();
        for (int i = 0; i < STEPS.length; i++) {
            Path2D.Double step = heights.above(STEPS[i]);
            g2.setColor(EnemyEffects.faded(FILLS[i], FILL_ALPHA));
            g2.fill(step);
            lines.append(step, false);
        }
        g2.setColor(EnemyEffects.faded(LINE, LINE_ALPHA));
        g2.draw(lines);
        g2.setStroke(before);
    }

    /** The part of the board any of the land may lie on. */
    private static Rectangle2D reach(LandslideLandDraw land, int scale) {
        double spills = HILL_WIDE[1] * scale;
        double left = Double.MAX_VALUE;
        double top = Double.MAX_VALUE;
        double right = -Double.MAX_VALUE;
        double bottom = -Double.MAX_VALUE;
        for (Rise rise : land.rises()) {
            left = Math.min(left, rise.x() - rise.reach() - spills);
            top = Math.min(top, rise.y() - rise.reach() - spills);
            right = Math.max(right, rise.x() + rise.reach() + spills);
            bottom = Math.max(bottom, rise.y() + rise.reach() + spills);
        }
        left = Math.max(left, 0);
        top = Math.max(top, 0);
        return new Rectangle2D.Double(left, top, Math.min(right, land.width()) - left, Math.min(bottom, land.height()) - top);
    }

    /** How high the land is, at points that lie {@link #APART_CELLS} apart. Nothing is raised at the field's rim. */
    private static HeightField heights(LandslideLandDraw land, int scale) {
        double apart = APART_CELLS * scale;
        double spills = HILL_WIDE[1] * scale;
        Rectangle2D reach = reach(land, scale);
        // The points stay where they are on the board as the land moves, or its edges would shimmer.
        double x = (Math.floor(reach.getMinX() / apart) - 1) * apart;
        double y = (Math.floor(reach.getMinY() / apart) - 1) * apart;
        int across = (int) Math.ceil((reach.getMaxX() - x) / apart) + 3;
        int down = (int) Math.ceil((reach.getMaxY() - y) / apart) + 3;
        HeightField heights = new HeightField(x, y, apart, across, down);
        double hills = HILLS_CELLS * scale;
        for (int j = (int) Math.floor((y - spills) / hills); j * hills < y + down * apart + spills; j++) {
            for (int i = (int) Math.floor((x - spills) / hills); i * hills < x + across * apart + spills; i++) {
                raise(heights, x, y, land, i, j, scale);
            }
        }
        for (int row = 0; row < down; row++) {
            for (int at = 0; at < across; at++) {
                float high = heights.height(at, row);
                if (high > 0) {
                    heights.set(at, row, (float) (high * ground((x + at * apart) / scale, (y + row * apart) / scale)));
                }
            }
        }
        return heights;
    }

    /** Adds the board's hill number {@code i, j} to {@code heights} from {@code (x, y)}, as high as the bodies near it raise it. */
    private static void raise(HeightField heights, double x, double y, LandslideLandDraw land, int i, int j, int cell) {
        int seed = i * 53 + j * 197;
        double hx = (i * HILLS_CELLS + (Noise.of(seed) - 0.5) * 2 * ASTRAY_CELLS) * cell;
        double hy = (j * HILLS_CELLS + (Noise.of(seed + 1) - 0.5) * 2 * ASTRAY_CELLS) * cell;
        double raised = 0;
        for (Rise rise : land.rises()) {
            raised += rise.height() * (1 - Easing.inOut(WHOLE, 1, Math.hypot(hx - rise.x(), hy - rise.y()) / rise.reach()));
        }
        if (raised <= 0) {
            return;
        }
        double apart = APART_CELLS * cell;
        double wide = cell * (HILL_WIDE[0] + (HILL_WIDE[1] - HILL_WIDE[0]) * Noise.of(seed + 2));
        double tall = Math.min(HIGHEST, raised) * (HILL_HIGH[0] + (HILL_HIGH[1] - HILL_HIGH[0]) * Noise.of(seed + 3));
        for (int row = Math.max(1, (int) ((hy - wide - y) / apart)); row < Math.min(heights.down() - 1, (hy + wide - y) / apart + 1); row++) {
            for (int at = Math.max(1, (int) ((hx - wide - x) / apart)); at < Math.min(heights.across() - 1, (hx + wide - x) / apart + 1); at++) {
                double px = x + at * apart;
                double py = y + row * apart;
                double in = 1 - ((px - hx) * (px - hx) + (py - hy) * (py - hy)) / (wide * wide);
                if (in > 0) {
                    heights.set(at, row, (float) (heights.height(at, row) + in * in * tall));
                }
            }
        }
    }

    /** How readily the ground itself rises at a place on the board. */
    private static double ground(double x, double y) {
        return 1 + 0.2 * Math.sin(x * 1.9 + 1.6 * Math.sin(y * 1.3)) + 0.14 * Math.sin(y * 2.7 - x * 1.1);
    }
}
