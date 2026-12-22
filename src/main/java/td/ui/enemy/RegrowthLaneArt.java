package td.ui.enemy;

import td.path.Vec2;
import td.ui.enemy.RegrowthTailShape.Build;
import td.ui.enemy.RegrowthTailShape.Way;
import td.ui.paint.BoltShapes;
import td.ui.paint.Noise;
import td.ui.paint.Stamps;
import td.ui.render.RegrowthCordDraw;
import td.ui.render.RegrowthLaneDraw;
import td.ui.render.RegrowthLaneDraw.Sprout;
import td.ui.render.RegrowthLaneDraw.State;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints what the Regrowth grows along its lane, and the cords its tails feed it by. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RegrowthLaneArt {

    private static final Color STEM = new Color(0x5E7A1C);
    private static final Color LEAF = new Color(0x9CC42C);
    private static final Color STILL = new Color(0x6E7A80);
    private static final int JOINTS = 9;
    /** A hook, one curled over to its root, and a spear that only leans. */
    private static final List<Kind> KINDS = List.of(new Kind(1.9, 0.35, 1, 0.19), new Kind(4.1, 0.2, 1.15, 0.15), new Kind(0.7, 0.55, 0.9, 0.17));
    private static final int SWAYS = 8;
    private static final int SIZE_STEPS = 12;
    /** How many joints the cord has between two points of its course, and how far what swells it reaches either way, in those points. */
    private static final int CORD_JOINTS = 4;
    private static final double BULGE = 2.4;

    private RegrowthLaneArt() {
    }

    /** How a sprout grows: how far it bends, how far it leans back from there at its root, and how tall and wide it is for its size. */
    private record Kind(double bend, double back, double tall, double wide) {
    }

    /** What one sprout's picture is of. */
    private record Blade(int kind, boolean right, State state, int size, int sway, int cell) {

        static Blade of(Sprout sprout, RegrowthLaneDraw lane, int scale) {
            return new Blade((int) (Noise.of(sprout.seed() + 31) * KINDS.size()), sprout.right(), sprout.state(), Math.round(sprout.size() * SIZE_STEPS),
                    swayOf(sprout, lane.seconds()), scale);
        }

        double cells() {
            return (double) this.size / SIZE_STEPS;
        }
    }

    static void paint(Graphics2D g2, RegrowthLaneDraw lane, int scale) {
        for (Sprout sprout : lane.sprouts()) {
            Blade blade = Blade.of(sprout, lane, scale);
            if (blade.size() > 0) {
                double reach = scale * blade.cells() * 0.9;
                Stamps.paint(g2, blade, sprout.x(), sprout.y(), reach, g -> draw(g, blade));
            }
        }
    }

    /** Which of its positions it is in: a withered one stays as it was. */
    private static int swayOf(Sprout sprout, float seconds) {
        double way = sprout.state() == State.DRY ? 0 : seconds * (sprout.state() == State.LIT ? 0.7 : 0.35) + sprout.seed() * 0.13;
        return (int) (EnemyEffects.frac(way) * SWAYS);
    }

    private static void draw(Graphics2D g, Blade blade) {
        int lean = blade.right() ? 1 : -1;
        double tall = blade.cell() * blade.cells();
        Kind kind = KINDS.get(blade.kind());
        RegrowthTailShape tail = new RegrowthTailShape(0, 0,
                new Way(-Math.PI / 2 - lean * kind.back(), lean * kind.bend(), 0.4, blade.sway() * EnemyEffects.TAU / SWAYS),
                new Build(tall * kind.tall(), blade.cell() * kind.wide() * Math.sqrt(blade.cells()), 1, JOINTS));
        Path2D.Double stem = new Path2D.Double();
        tail.addTo(stem, -1, 1, 0);
        Path2D.Double tip = new Path2D.Double();
        tail.addTo(tip, -1, 1, 0.5);
        g.setColor(switch (blade.state()) {
            case GROWING -> STEM;
            case LIT -> RegrowthArt.RAW;
            case DRY -> RegrowthArt.DRY;
        });
        g.fill(stem);
        g.setColor(switch (blade.state()) {
            case GROWING -> LEAF;
            case LIT -> RegrowthArt.NEW;
            case DRY -> RegrowthArt.DRY.brighter();
        });
        g.fill(tip);
        if (blade.state() == State.LIT) {
            Path2D.Double end = new Path2D.Double();
            tail.addTo(end, -1, 1, 0.75);
            g.setColor(RegrowthArt.LIGHT);
            g.fill(end);
        }
    }

    /** A sinew that thickens toward the boss, and what feeds the boss swelling it on its way up. */
    static void paintCord(Graphics2D g2, RegrowthCordDraw cord, int scale) {
        int last = cord.course().size() - 1;
        double first = (1 - cord.left()) * last;
        double[][] joints = new double[(int) Math.ceil((last - first) * CORD_JOINTS) + 2][];
        for (int i = 0; i < joints.length; i++) {
            joints[i] = at(cord, first + (last - first) * i / (joints.length - 1), scale);
        }
        double fed = cord.pulse() >= 0 && cord.pulse() <= 1 && cord.left() >= 1 ? cord.pulse() * last : -1;
        g2.setColor(EnemyEffects.faded(cord.held() ? STILL : STEM, cord.alpha()));
        g2.fill(BoltShapes.band(joints, share -> scale * (0.035 + 0.045 * share + 0.17 * swell(fed, (first + (last - first) * share), BULGE))));
        g2.setColor(EnemyEffects.faded(cord.held() ? STILL.brighter() : RegrowthArt.NEW, cord.alpha()));
        g2.fill(BoltShapes.band(joints, share -> scale * (0.012 + 0.026 * share + 0.145 * swell(fed, (first + (last - first) * share), BULGE * 0.85))));
        if (fed >= 0) {
            g2.setColor(EnemyEffects.faded(RegrowthArt.LIGHT, cord.alpha()));
            g2.fill(BoltShapes.band(joints, share -> scale * 0.11 * swell(fed, (first + (last - first) * share), BULGE * 0.6)));
        }
    }

    /** How swollen the cord is {@code along} its course by what is at {@code fed}, below 0 for nothing: 1 there, 0 from {@code reach} off. */
    private static double swell(double fed, double along, double reach) {
        double off = Math.abs(along - fed) / reach;
        return fed < 0 || off >= 1 ? 0 : 0.5 + 0.5 * Math.cos(Math.PI * off);
    }

    /** The point {@code along} its course, by its bends, swaying a little about the lane. */
    private static double[] at(RegrowthCordDraw cord, double along, int scale) {
        List<Vec2> course = cord.course();
        int i = Math.min(course.size() - 2, (int) along);
        Vec2 from = course.get(i);
        Vec2 to = course.get(i + 1);
        double share = along - i;
        double dx = to.x() - from.x();
        double dy = to.y() - from.y();
        double length = Math.max(1e-6, Math.hypot(dx, dy));
        double sway = Math.sin(along * 1.4 - (cord.held() ? 0 : cord.seconds() * 2.5)) * scale * 0.13
                * Math.min(1, Math.min(along, course.size() - 1 - along) / 2);
        return new double[] {from.x() + dx * share - dy / length * sway, from.y() + dy * share + dx / length * sway};
    }
}
