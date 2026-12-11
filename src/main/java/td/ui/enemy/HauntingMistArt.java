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

/** Paints the mist the Haunting leaves: low wisps along the lanes in a few flat tones, that stand up all at once. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class HauntingMistArt {

    /** From the ground up. */
    private static final Color[] TONES = {new Color(0x5E7A72), new Color(0x8FA89E), new Color(0xC4D8CD)};
    private static final double[] ALPHAS = {0.5, 0.42, 0.4};
    /** By tone, its wisps: where along the stretch, how long and how far aside and wide, as shares of the stretch and of a cell. */
    private static final double[][][] WISPS = {
        {{0.24, 0.26, -0.14, 0.4}, {0.52, 0.3, 0.16, 0.42}, {0.78, 0.25, -0.12, 0.38}},
        {{0.34, 0.24, 0.16, 0.24}, {0.76, 0.2, -0.16, 0.24}},
        {{0.22, 0.17, -0.12, 0.11}, {0.64, 0.2, 0.08, 0.12}}};
    private static final int ROUND = 7;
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
        for (int tone = 0; tone < TONES.length; tone++) {
            g2.setColor(EnemyEffects.faded(TONES[tone], ALPHAS[tone]));
            for (Bank bank : draw.banks()) {
                double grown = Easing.out(bank.share());
                for (int i = 0; i < WISPS[tone].length && grown > 0; i++) {
                    double[] wisp = WISPS[tone][i];
                    double drift = 0.07 * Math.sin(draw.seconds() * 0.4 + bank.seed() * 1.7 + i * 2 + tone * 4);
                    g2.fill(lens(bank.course(), wisp[0] + drift, wisp[1] * grown, wisp[2] * scale, wisp[3] * scale * grown));
                }
            }
        }
    }

    /** A wisp along the lane round {@code middle} of it, {@code aside} of its middle, drawn out to a point at both ends. */
    private static Path2D.Double lens(List<Vec2> course, double middle, double half, double aside, double wide) {
        double[][] corners = new double[2 * ROUND][];
        for (int i = 0; i < ROUND; i++) {
            double u = i / (ROUND - 1.0);
            double share = Easing.clamp01(middle + (2 * u - 1) * half);
            Vec2 at = HauntingArt.at(course, share);
            Vec2 off = HauntingArt.normal(course, (int) Math.round(share * (course.size() - 1)));
            double out = wide * Math.sin(Math.PI * u);
            corners[i] = new double[] {at.x() + off.x() * (aside + out), at.y() + off.y() * (aside + out)};
            corners[2 * ROUND - 1 - i] = new double[] {at.x() + off.x() * (aside - out * 0.6), at.y() + off.y() * (aside - out * 0.6)};
        }
        return FlatShapes.polygon(corners);
    }

    /** One lump by itself. */
    static void puff(Graphics2D g2, double x, double y, double r, int seed, double alpha) {
        double[][] corners = new double[7][];
        for (int i = 0; i < corners.length; i++) {
            double a = EnemyEffects.TAU * i / corners.length;
            double far = r * (0.75 + 0.4 * Noise.of(seed * 13 + i));
            corners[i] = new double[] {x + Math.cos(a) * far, y + Math.sin(a) * far * 0.6};
        }
        g2.setColor(EnemyEffects.faded(TONES[seed % TONES.length], alpha));
        g2.fill(FlatShapes.polygon(corners));
    }

    /** The banks drawn up off their lanes, sliver by sliver from one end to the other. */
    private static void stand(Graphics2D g2, HauntingMistDraw draw, int scale) {
        for (Bank bank : draw.banks()) {
            int slivers = (int) (bank.course().size() / STEPS_A_CELL * SLIVERS_A_CELL);
            for (int i = 0; i < slivers; i++) {
                double share = (i + 0.5) / slivers;
                double t = (bank.share() - 0.4 * share) / 0.6;
                if (t > 0 && t < 1) {
                    g2.setColor(EnemyEffects.faded(TONES[1 + i % 2], 0.6));
                    g2.fill(sliver(bank, share, t, i, scale));
                }
            }
        }
    }

    /** One drawn up {@code share} of the way along its bank, {@code t} of the way through going. */
    private static Path2D.Double sliver(Bank bank, double share, double t, int number, double cell) {
        Vec2 at = HauntingArt.at(bank.course(), share);
        Vec2 off = HauntingArt.normal(bank.course(), (int) (share * (bank.course().size() - 1)));
        double aside = (Noise.of(number + bank.seed() * 9) - 0.5) * cell * 0.8;
        double x = at.x() + off.x() * aside;
        double foot = at.y() + off.y() * aside - Easing.inOut(t) * cell * 1.2 + cell * 0.2;
        double tall = cell * (1.1 + 1.1 * Noise.of(number + 3)) * Math.sin(Math.PI * t);
        return FlatShapes.sliver(x, foot, x, foot - tall, cell * 0.24);
    }
}
