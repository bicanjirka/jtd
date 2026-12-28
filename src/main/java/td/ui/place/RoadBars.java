package td.ui.place;

import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Noise;
import td.ui.paint.Tones;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

/** What bars a road that nobody comes by: the Order's barricade on the forest track, a hurdle, a cart left across the way, and fallen stones. */
final class RoadBars {

    private static final Color WOOD = new Color(0x3B2A1C);
    private static final Color WOOD_LIT = new Color(0x4D3C2B);
    private static final Color WOOD_DARK = new Color(0x28190F);
    private static final Color WHEEL = new Color(0x150E0A);
    private static final Color STONE_LIT = new Color(0x484846);
    private static final Color STONE = new Color(0x2E2E2C);

    /** How far the foot of the barricade's near stakes lies from the near edge of its cells, and of the far ones from the far edge. */
    private static final double NEAR = -0.28;
    private static final double FAR = 0.42;
    /** In seconds: how long a beam of the barricade flies once it has burst, when it begins to sink where it lies, and how long it does. */
    private static final double FLIES = 0.6;
    private static final double LIES = 1;
    /** A beam in the air is a tone lighter, and the dust it leaves is as flat as the ground: how long that takes to settle. */
    private static final Color ALOFT = new Color(0x8E775C);
    private static final double LIGHTER = 0.38;
    private static final Color DUST = new Color(0x6A583F);
    private static final double DUST_SETTLES = 0.75;
    private static final double SINKS = 0.9;
    private static final List<Beam> BEAMS = List.of(
            new Beam(WOOD_DARK, 0.085, new Vec2(-0.13, 0.02), new Vec2(-0.43, -0.46)), new Beam(WOOD_LIT, 0.085, new Vec2(-0.45, 0.02), new Vec2(-0.15, -0.46)),
            new Beam(WOOD_DARK, 0.085, new Vec2(0.43, 0.02), new Vec2(0.13, -0.46)), new Beam(WOOD_LIT, 0.085, new Vec2(0.11, 0.02), new Vec2(0.41, -0.46)),
            new Beam(WOOD, 0.12, new Vec2(-0.49, -0.2), new Vec2(0.49, -0.26)), new Beam(WOOD_LIT, 0.04, new Vec2(-0.49, -0.24), new Vec2(0.49, -0.3)));

    /** One beam of half a barricade, across and down from the middle of its foot. */
    private record Beam(Color tone, double wide, Vec2 from, Vec2 to) {
    }

    private RoadBars() {
    }

    static StandingPieces of(LandmarkKind kind, double tall) {
        StandingPieces bar = new StandingPieces();
        switch (kind) {
            case BARRICADE -> {
                barricade(bar, FAR - tall);
                barricade(bar, NEAR);
            }
            case HURDLE -> hurdle(bar);
            case CART -> cart(bar);
            case RUBBLE -> rubble(bar);
            case CITY, CHAMBER, POND, VILLAGE_HIVE, HOUSE, MILL, PEAK, TREE, BRIDGE, WAX ->
                throw new IllegalArgumentException(kind + " bars no road by standing on it");
        }
        return bar;
    }

    /** Two crossed pairs of stakes and a beam over them. */
    private static void barricade(StandingPieces bar, double foot) {
        bar.castRound(0.06, foot, 0.5, 0.1);
        BEAMS.forEach(beam -> StandingPieces.beam(bar.front(), beam.tone(), beam.wide(), beam.from().x(), foot + beam.from().y(), beam.to().x(), foot + beam.to().y()));
    }

    /**
     * Paints the barricade of a track {@code tall} cells long, burst {@code since} seconds ago from the hive's side: its beams
     * fly on, turn over, fall and sink into the ground. {@code g} draws from the middle of its foot.
     */
    static void breaking(Graphics2D g, double tall, double since) {
        for (int end = 0; end < 2; end++) {
            double foot = end == 0 ? NEAR : FAR - tall;
            puff(g, foot, end, since - end * 0.12);
            for (int i = 0; i < BEAMS.size(); i++) {
                fly(g, BEAMS.get(i), foot, i + end * BEAMS.size(), since - end * 0.12);
            }
        }
    }

    /** The dust round {@code foot} {@code since} seconds after the burst: it spreads low and thins out. */
    private static void puff(Graphics2D g, double foot, int seed, double since) {
        double way = since / DUST_SETTLES;
        if (way <= 0 || way >= 1) {
            return;
        }
        double out = Easing.out(way);
        Path2D.Double cloud = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < 5; i++) {
            double x = (i - 2) * (0.1 + 0.12 * out);
            double half = (0.14 + 0.12 * Noise.of(i + seed * 5, 826)) * (0.6 + 0.7 * out);
            double y = foot - 0.1 - 0.12 * out + 0.1 * (Noise.of(i + seed * 5, 827) - 0.5);
            cloud.append(new Ellipse2D.Double(x - half, y - half * 0.6, 2 * half, 1.2 * half), false);
        }
        g.setColor(ColorAlpha.faded(DUST, 0.6 * (1 - Easing.inOut(way))));
        g.fill(cloud);
    }

    private static void fly(Graphics2D g, Beam beam, double foot, int seed, double since) {
        double way = Easing.clamp01(since / FLIES);
        double left = 1 - Easing.inOut((since - LIES) / SINKS);
        if (left <= 0) {
            return;
        }
        double x = (beam.from().x() + beam.to().x()) / 2 + Easing.out(way) * (0.15 + 0.5 * Noise.of(seed, 821)) * (seed % 2 == 0 ? 1 : -1);
        double lift = (0.35 + 0.5 * Noise.of(seed, 822)) * 4 * way * (1 - way);
        double y = foot + (beam.from().y() + beam.to().y()) / 2 * (1 - way) - lift - Easing.out(way) * (0.15 + 0.6 * Noise.of(seed, 824));
        double angle = Math.atan2(beam.to().y() - beam.from().y(), beam.to().x() - beam.from().x()) + Easing.out(way) * 4 * (Noise.of(seed, 825) - 0.5);
        double half = Math.hypot(beam.to().x() - beam.from().x(), beam.to().y() - beam.from().y()) / 2 * (0.6 + 0.4 * left);
        double dx = Math.cos(angle) * half;
        double dy = Math.sin(angle) * half;
        g.setStroke(new BasicStroke((float) (beam.wide() * left), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        double aloft = Math.min(1, 8 * way) * (1 - Easing.inOut((since - FLIES) / 0.4));
        g.setColor(Tones.toward(beam.tone(), ALOFT, (float) (LIGHTER * aloft)));
        g.draw(new Line2D.Double(x - dx, y - dy, x + dx, y + dy));
    }

    /** Woven rails between posts, aslant over the road. */
    private static void hurdle(StandingPieces bar) {
        double[][] posts = {{-0.3, -0.78}, {-0.02, -0.46}, {0.28, -0.12}};
        LaidPieces front = bar.front();
        bar.castFlat(-0.34, -0.76, 0.24, -0.06, 0.4, -0.08, -0.18, -0.78);
        for (double up : new double[] {0.13, 0.27}) {
            StandingPieces.beam(front, WOOD, 0.07, posts[0][0], posts[0][1] - up, posts[2][0], posts[2][1] - up);
            StandingPieces.beam(front, WOOD_LIT, 0.025, posts[0][0], posts[0][1] - up - 0.03, posts[2][0], posts[2][1] - up - 0.03);
        }
        for (double[] post : posts) {
            StandingPieces.beam(front, WOOD_LIT, 0.08, post[0], post[1], post[0], post[1] - 0.38);
            StandingPieces.beam(front, WOOD_DARK, 0.03, post[0] + 0.025, post[1], post[0] + 0.025, post[1] - 0.38);
        }
    }

    private static void cart(StandingPieces bar) {
        bar.castRound(0.04, -0.24, 0.5, 0.14);
        LaidPieces front = bar.front();
        front.cut(WOOD_DARK, -0.4, -0.66, 0.36, -0.66, 0.36, -0.42, -0.4, -0.42);
        front.lay(SoftShapes.mass(-0.12, -0.68, 0.22, 0.14, 0.1, 11), new Color(0x3A3222));
        front.lay(SoftShapes.mass(0.14, -0.64, 0.17, 0.11, 0.1, 12), new Color(0x2C2519));
        front.cut(WOOD, -0.42, -0.58, 0.38, -0.58, 0.34, -0.32, -0.38, -0.32);
        front.cut(WOOD_LIT, -0.42, -0.6, 0.38, -0.6, 0.375, -0.545, -0.415, -0.545);
        StandingPieces.beam(front, WOOD, 0.06, -0.36, -0.38, -0.5, -0.12);
        for (double x : new double[] {-0.2, 0.2}) {
            front.lay(new Ellipse2D.Double(x - 0.14, -0.4, 0.28, 0.28), WHEEL);
            front.lay(new Ellipse2D.Double(x - 0.045, -0.305, 0.09, 0.09), WOOD_LIT);
        }
    }

    /** The corners of a broken stone that reaches {@code reach} round {@code x, y}, no two alike. */
    private static double[] stone(double x, double y, double reach, int seed) {
        double[] corners = new double[14];
        for (int i = 0; i < corners.length; i += 2) {
            double angle = 2 * Math.PI * (i + 1.3 * Noise.of(seed, i)) / corners.length;
            double out = reach * (0.82 + 0.3 * Noise.of(seed, i + 1));
            corners[i] = x + Math.cos(angle) * out;
            corners[i + 1] = y + Math.sin(angle) * out * 0.78;
        }
        return corners;
    }

    private static void rubble(StandingPieces bar) {
        double[][] stones = {{0.02, -0.52, 0.2}, {-0.27, -0.34, 0.2}, {0.28, -0.36, 0.19}, {-0.04, -0.2, 0.23}, {0.33, -0.14, 0.13}, {-0.36, -0.12, 0.12}};
        bar.castRound(0.05, -0.1, 0.5, 0.12);
        for (int i = 0; i < stones.length; i++) {
            double[] at = stones[i];
            bar.front().cut(STONE, stone(at[0], at[1], at[2], i));
            bar.front().cut(STONE_LIT, stone(at[0] - at[2] * 0.12, at[1] - at[2] * 0.22, at[2] * 0.66, i + 20));
        }
    }
}
