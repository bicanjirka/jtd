package td.ui.place;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.Tones;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** What lies and grows low on a forest floor and on stony ground, in cells round the middle of its foot. */
final class WoodThings {

    private static final Tones BARK = new Tones(new Color(0x15100A), new Color(0x2A2014), new Color(0x382C1C));
    private static final Tones CUT = new Tones(new Color(0x2A1F12), new Color(0x36291A), new Color(0x3D2F1E));
    private static final Tones CUT_OLD = new Tones(new Color(0x201911), new Color(0x2C2419), new Color(0x342B1E));
    private static final Tones FERN = new Tones(new Color(0x131A0C), new Color(0x263319), new Color(0x303F20));
    private static final Tones STONE = new Tones(new Color(0x191818), new Color(0x282726), new Color(0x2C2B2A));
    private static final Color CAP = new Color(0x3B2A1A);
    private static final Color CAP_SHADE = new Color(0x2B1E13);
    private static final Color STEM = new Color(0x363023);
    private static final Color MOSS = new Color(0x232D18);

    private WoodThings() {
    }

    /** What is left of a felled tree: freshly cut, or grey by now. */
    static LaidPieces stump(double size, boolean fresh, int seed) {
        LaidPieces stump = new LaidPieces();
        Tones cut = fresh ? CUT : CUT_OLD;
        stump.lay(SoftShapes.oval(size * 0.45, size * 0.1, size * 1.25, size * 0.55), StandingPieces.CAST);
        for (int i = 0; i < 4; i++) {
            double angle = 0.2 + i * 0.85 + 0.4 * Noise.of(seed, i);
            stump.lay(FlatShapes.sliver(0, -size * 0.1, Math.cos(angle) * size * 1.7, size * 0.05 + Math.sin(angle) * size * 0.8, size * 0.6), BARK.body());
        }
        stump.lay(SoftShapes.oval(0, 0, size, size * 0.64), BARK.shade());
        stump.lay(new Rectangle2D.Double(-size, -size * 0.45, size * 2, size * 0.45), BARK.shade());
        stump.lay(new Rectangle2D.Double(-size, -size * 0.45, size * 0.9, size * 0.6), BARK.body());
        stump.lay(SoftShapes.oval(0, -size * 0.45, size, size * 0.64), cut.body());
        stump.lay(SoftShapes.oval(-size * 0.08, -size * 0.45, size * 0.66, size * 0.4), cut.shade());
        stump.lay(SoftShapes.oval(-size * 0.08, -size * 0.45, size * 0.52, size * 0.3), cut.highlight());
        return stump;
    }

    /** A fallen tree {@code tall} long from its broken foot to the right, moss on its back. */
    static LaidPieces trunk(double tall, int seed) {
        LaidPieces trunk = new LaidPieces();
        double wide = 0.2;
        trunk.lay(SoftShapes.mass(tall * 0.52, 0.09, tall * 0.54, 0.12, 0.05, seed), StandingPieces.CAST);
        trunk.cut(BARK.body(), tall * 0.55, -0.05, tall * 0.68, -0.32, tall * 0.72, -0.3, tall * 0.66, -0.05);
        trunk.cut(BARK.shade(), tall * 0.74, 0.03, tall * 0.9, 0.22, tall * 0.93, 0.19, tall * 0.84, 0.02);
        Path2D.Double body = LaidPieces.outline(0, -wide * 0.62, tall * 0.3, -wide * 0.5, tall, -wide * 0.26, tall + 0.07, 0, tall, wide * 0.22, tall * 0.3,
                wide * 0.5, 0, wide * 0.62);
        trunk.lay(body, BARK.shade());
        trunk.layWithin(body, LaidPieces.outline(0, -wide, tall * 1.1, -wide, tall * 1.1, 0.01, 0, 0.03), BARK.body());
        trunk.layWithin(body, SoftShapes.mass(tall * 0.36, -0.08, tall * 0.2, 0.085, 0.2, seed + 1), MOSS);
        trunk.layWithin(body, SoftShapes.mass(tall * 0.78, -0.05, tall * 0.1, 0.05, 0.2, seed + 2), MOSS);
        trunk.cut(CUT_OLD.body(), 0.03, -wide * 0.62, -0.1, -wide * 0.4, -0.03, -wide * 0.18, -0.13, wide * 0.05, -0.04, wide * 0.25, -0.08, wide * 0.5, 0.03,
                wide * 0.62);
        trunk.cut(CUT_OLD.shade(), 0.03, 0.02, -0.06, wide * 0.05, -0.02, wide * 0.25, -0.05, wide * 0.45, 0.03, wide * 0.62);
        return trunk;
    }

    /** A fern, its fronds bowed over to both sides from the lowest up: how many, how long and which way they lean is each one's own. */
    static LaidPieces fern(double size, int seed) {
        LaidPieces fern = new LaidPieces();
        fern.lay(SoftShapes.oval(0.04, 0.02, size * 0.8, size * 0.26), StandingPieces.CAST);
        int fronds = 5 + (int) (3 * Noise.of(seed, 20));
        double lean = 0.7 * (Noise.of(seed, 21) - 0.5);
        for (int i = 0; i < fronds; i++) {
            double rise = (i + 0.7 * Noise.of(seed, i + 30)) / fronds;
            double side = (i + seed) % 2 == 0 ? 1 : -1;
            double angle = side * (1.5 - 1.35 * rise) + lean * rise;
            double reach = size * (0.72 + 0.5 * Noise.of(seed, i));
            double x = Math.sin(angle) * reach;
            double y = -Math.cos(angle) * reach;
            boolean low = rise < 0.35;
            fern.lay(frond(x, y, size), low ? FERN.shade() : FERN.highlight());
            if (!low) {
                fern.lay(frond(x * 0.95 + size * 0.06, y * 0.8, size * 0.7), FERN.body());
            }
        }
        return fern;
    }

    /** A leaf from 0, 0 that rises and droops to its tip. */
    private static Path2D.Double frond(double x, double y, double size) {
        Path2D.Double leaf = new Path2D.Double();
        leaf.moveTo(0, 0);
        leaf.quadTo(x * 0.4, y * 1.1 - size * 0.42, x, y);
        leaf.quadTo(x * 0.55, y * 0.9 - size * 0.02, 0, 0);
        leaf.closePath();
        return leaf;
    }

    /** Two or three mushrooms, a large one and small ones under it. */
    static LaidPieces mushrooms(int count) {
        LaidPieces all = new LaidPieces();
        double[][] each = {{0, 0, 0.12}, {0.17, 0.05, 0.075}, {-0.14, 0.06, 0.06}};
        for (int i = 0; i < count; i++) {
            double x = each[i][0];
            double y = each[i][1];
            double r = each[i][2];
            all.lay(SoftShapes.oval(x + r * 0.5, y, r, r * 0.35), StandingPieces.CAST);
            all.cut(STEM, x - r * 0.25, y, x - r * 0.2, y - r * 1.1, x + r * 0.2, y - r * 1.1, x + r * 0.25, y);
            Path2D.Double cap = FlatShapes.smooth(new double[][] {{x - r, y - r * 0.9}, {x - r * 0.65, y - r * 1.6}, {x, y - r * 1.95}, {x + r * 0.65, y - r * 1.6},
                    {x + r, y - r * 0.9}, {x, y - r * 0.72}});
            all.lay(cap, CAP);
            all.layWithin(cap, SoftShapes.oval(x + r * 0.7, y - r * 0.9, r * 0.75, r), CAP_SHADE);
        }
        return all;
    }

    /** A boulder that lies half in the ground, {@code wide} to its sides, moss on it or none. */
    static LaidPieces boulder(double wide, boolean mossy, int seed) {
        LaidPieces boulder = new LaidPieces();
        double tall = wide * (0.62 + 0.16 * Noise.of(seed, 9));
        boulder.lay(SoftShapes.oval(wide * 0.3, wide * 0.08, wide * 1.05, tall * 0.42), StandingPieces.CAST);
        double a = 0.5 * Noise.of(seed, 1);
        double b = 0.4 * Noise.of(seed, 2);
        Path2D.Double body = LaidPieces.outline(-wide, 0.02, -wide * (0.95 - a * 0.3), -tall * 0.6, -wide * (0.3 + a * 0.4), -tall * 1.1, wide * (0.2 + b * 0.5),
                -tall * (0.95 + b * 0.3), wide * 0.86, -tall * (0.35 + b * 0.5), wide, wide * 0.05, wide * 0.4, wide * 0.2, -wide * 0.5, wide * 0.18);
        boulder.lay(body, STONE.shade());
        double ridge = wide * (0.1 + b * 0.6);
        boulder.layWithin(body, LaidPieces.outline(-wide * 2, -tall * 2, ridge, -tall * 2, ridge, -tall * 0.55, ridge - wide * 0.2, wide, -wide * 2, wide), STONE.body());
        boulder.layWithin(body, LaidPieces.outline(-wide * 2, -tall * 2, wide * 2, -tall * 2, wide * 0.6, -tall * 0.72, ridge, -tall * 0.55, -wide * 0.7, -tall * 0.42,
                -wide * 2, -tall * 0.2), mossy ? MOSS : STONE.highlight());
        return boulder;
    }

    /** Roots that run out from the foot of a tree. */
    static LaidPieces roots(int seed) {
        LaidPieces roots = new LaidPieces();
        double[][] ends = {{-0.34, 0.05}, {-0.18, 0.16}, {0.12, 0.17}, {0.33, 0.07}};
        for (int i = 0; i < ends.length; i++) {
            double far = 0.8 + 0.5 * Noise.of(seed, i);
            Path2D.Double way = new Path2D.Double();
            way.moveTo(0, -0.12);
            way.quadTo(ends[i][0] * 0.4, 0.02, ends[i][0] * far, ends[i][1] * far - 0.04);
            Shape root = new BasicStroke(0.055f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(way);
            roots.lay(AffineTransform.getTranslateInstance(0.01, 0.025).createTransformedShape(root), StandingPieces.CAST);
            roots.lay(root, BARK.body());
        }
        return roots;
    }

    /** Sharpened beams, broken and thrown aside. */
    static LaidPieces brokenBeams(int seed) {
        LaidPieces beams = new LaidPieces();
        double[][] each = {{-0.2, 0.06, 0.55, -0.35}, {-0.12, -0.14, 0.44, 0.5}, {0.12, 0.16, 0.26, 0.1}};
        for (int i = 0; i < each.length - seed % 2; i++) {
            LaidPieces beam = new LaidPieces();
            double tall = each[i][2];
            beam.cut(StandingPieces.CAST, 0.02, 0, tall, 0, tall + 0.02, 0.09, 0.02, 0.09);
            beam.cut(BARK.body(), 0, -0.045, tall - 0.09, -0.045, tall, 0, tall - 0.09, 0.045, 0, 0.045, 0.05, 0.02, -0.02, 0);
            beam.cut(BARK.highlight(), 0, -0.045, tall - 0.09, -0.045, tall, 0, 0.02, 0);
            beam.cut(CUT.body(), tall - 0.11, -0.045, tall, 0, tall - 0.11, 0.045);
            AffineTransform at = AffineTransform.getTranslateInstance(each[i][0], each[i][1]);
            at.rotate(each[i][3] + 0.3 * (seed % 3 - 1));
            beams.lay(beam, at);
        }
        return beams;
    }
}
