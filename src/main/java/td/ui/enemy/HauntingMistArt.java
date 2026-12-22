package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.HauntingMistDraw;
import td.ui.render.HauntingMistDraw.Bank;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints the mist the Haunting leaves: low banks along the lanes in two flat tones, that stand up all at once. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class HauntingMistArt {

    private static final Color MIST = new Color(0x587088);
    static final Color MIST_LIT = new Color(0x93ABC0);
    /** Drawn up off its lane. */
    private static final Color[] STANDING = {new Color(0x7F98B0), new Color(0xB7C9D9)};
    /** How much of the lane under it a bank hides, and how much more its crowns do. */
    private static final double THICK = 0.5;
    private static final double THICK_LIT = 0.5;
    /** How wide a lump is to a side, at least, and how much wider at most, and how far off the middle of the lane it lies, in cells. */
    private static final double SMALL = 0.42;
    private static final double BIGGER = 0.3;
    private static final double OFF = 0.16;
    /** How tall a lump is to its width: flat along a level lane, and nearly round where lumps lie one over another up the screen. */
    private static final double FLAT = 0.46;
    private static final double ROUND = 0.85;
    /** How much an upright bank narrows to its ends. */
    private static final double THINS = 0.4;
    private static final double LUMPS_A_CELL = 4.4;
    /** Corners a lump is cut with. */
    private static final int CUT = 12;
    /** A crown on a lump: round as the lump is, flat under. */
    private static final double[][] CROWN = {{-0.98, -0.12}, {-0.82, -0.55}, {-0.45, -0.88}, {0, -1}, {0.45, -0.88}, {0.82, -0.55}, {0.98, -0.12},
        {0.4, -0.3}, {-0.5, -0.22}};
    private static final double SLIVERS_A_CELL = 3;
    private static final double STEPS_A_CELL = 4;

    private HauntingMistArt() {
    }

    static void paint(Graphics2D g2, HauntingMistDraw draw, int scale) {
        if (draw.standing()) {
            stand(g2, draw, scale);
        } else {
            lie(g2, draw, scale);
        }
    }

    private static void lie(Graphics2D g2, HauntingMistDraw draw, int scale) {
        // Wound one way round, lumps that meet are one mass, no thicker where they overlap.
        Path2D.Double lumps = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double crowns = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (Bank bank : draw.banks()) {
            double grown = Easing.out(bank.share());
            if (grown > 0) {
                heap(lumps, crowns, bank, grown, scale, draw.seconds() * 0.4 + bank.seed() * 1.7);
            }
        }
        g2.setColor(EnemyEffects.faded(MIST, THICK));
        g2.fill(lumps);
        g2.setColor(EnemyEffects.faded(MIST_LIT, THICK_LIT));
        g2.fill(crowns);
    }

    /** One bank, gathered {@code grown} of the way out from its middle; its lumps swell and sink with {@code stirs}. */
    private static void heap(Path2D.Double lumps, Path2D.Double crowns, Bank bank, double grown, double cell, double stirs) {
        List<Vec2> course = bank.course();
        int count = (int) Math.round(course.size() / STEPS_A_CELL * LUMPS_A_CELL);
        double end = SMALL * STEPS_A_CELL / course.size();
        boolean rises = course.getLast().y() < course.getFirst().y();
        for (int i = 0; i < count; i++) {
            int seed = i + bank.seed() * 13;
            double along = end + (1 - 2 * end) * (i + 0.35 * (Noise.of(seed + 5) - 0.5)) / (count - 1);
            double share = 0.5 + (along - 0.5) * grown;
            Vec2 at = HauntingTrackArt.at(course, share);
            Vec2 off = HauntingTrackArt.normal(course, (int) Math.round(Easing.clamp01(share) * (course.size() - 1)));
            int side = i / 2 % 2 == 0 ? 1 : -1;
            double upright = Easing.inOut(0.3, 0.95, Math.abs(off.x()));
            double thin = 1 - upright * THINS * Math.pow(2 * along - 1, 2);
            double r = cell * grown * thin * (SMALL + BIGGER * Noise.of(seed) + 0.02 * Math.sin(stirs + i * 2.4));
            double x = at.x() + off.x() * side * OFF * cell;
            double y = at.y() + off.y() * side * OFF * cell;
            double flat = FLAT + (ROUND - FLAT) * upright;
            lumps.append(lump(x, y, r, flat, seed), false);
            // Lit off the middle of the lane, so that what runs there stays clear; an upright bank at its top and once below it.
            boolean lit = upright > 0.5 ? i == (rises ? count - 1 : 0) || i == (rises ? count / 3 : count * 2 / 3)
                    : off.y() * side < 0.3 && Noise.of(seed + 3) > 0.62;
            if (lit) {
                double wide = r * (0.62 + 0.3 * Noise.of(seed + 8));
                double aside = side * (r - wide) * (1 - 0.6 * upright);
                double[][] corners = new double[CROWN.length][];
                for (int k = 0; k < corners.length; k++) {
                    corners[k] = new double[] {x + off.x() * aside + CROWN[k][0] * wide,
                        y - r * flat + wide * FLAT + CROWN[k][1] * wide * FLAT};
                }
                crowns.append(FlatShapes.polygon(corners), false);
            }
        }
    }

    private static Path2D.Double lump(double x, double y, double r, double flat, int seed) {
        double[][] corners = new double[CUT][];
        for (int i = 0; i < CUT; i++) {
            double angle = EnemyEffects.TAU * (i + 0.4 * Noise.of(seed)) / CUT;
            double far = r * (0.93 + 0.1 * Noise.of(seed * 7 + i));
            corners[i] = new double[] {x + Math.cos(angle) * far, y + Math.sin(angle) * far * flat};
        }
        return FlatShapes.polygon(corners);
    }

    /** The banks drawn up off their lanes, sliver by sliver from one end to the other. */
    private static void stand(Graphics2D g2, HauntingMistDraw draw, int scale) {
        for (Bank bank : draw.banks()) {
            int slivers = (int) (bank.course().size() / STEPS_A_CELL * SLIVERS_A_CELL);
            for (int i = 0; i < slivers; i++) {
                double share = (i + 0.5) / slivers;
                double t = (bank.share() - 0.4 * share) / 0.6;
                if (t > 0 && t < 1) {
                    g2.setColor(EnemyEffects.faded(STANDING[i % 2], 0.6));
                    g2.fill(sliver(bank, share, t, i, scale));
                }
            }
        }
    }

    /** One drawn up {@code share} of the way along its bank, {@code t} of the way through going. */
    private static Path2D.Double sliver(Bank bank, double share, double t, int number, double cell) {
        Vec2 at = HauntingTrackArt.at(bank.course(), share);
        Vec2 off = HauntingTrackArt.normal(bank.course(), (int) (share * (bank.course().size() - 1)));
        double aside = (Noise.of(number + bank.seed() * 9) - 0.5) * cell * 0.8;
        double x = at.x() + off.x() * aside;
        double foot = at.y() + off.y() * aside - Easing.inOut(t) * cell * 1.2 + cell * 0.2;
        double tall = cell * (1.1 + 1.1 * Noise.of(number + 3)) * Math.sin(Math.PI * t);
        return FlatShapes.sliver(x, foot, x, foot - tall, cell * 0.24);
    }
}
