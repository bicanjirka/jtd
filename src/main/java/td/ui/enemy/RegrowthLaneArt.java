package td.ui.enemy;

import td.path.Vec2;
import td.ui.enemy.RegrowthTailShape.Build;
import td.ui.enemy.RegrowthTailShape.Way;
import td.ui.paint.Glows;
import td.ui.paint.Stamps;
import td.ui.render.RegrowthCordDraw;
import td.ui.render.RegrowthLaneDraw;
import td.ui.render.RegrowthLaneDraw.Sprout;
import td.ui.render.RegrowthLaneDraw.State;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints what the Regrowth grows along its lane, and the cords its tails feed it by. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RegrowthLaneArt {

    private static final Color STEM = new Color(0x5E7A1C);
    private static final Color LEAF = new Color(0x9CC42C);
    private static final Color STILL = new Color(0x6E7A80);
    private static final int JOINTS = 9;
    private static final int KINDS = 3;
    private static final int SWAYS = 8;
    private static final int SIZE_STEPS = 12;
    private static final int BEADS = 5;

    private RegrowthLaneArt() {
    }

    /** What one sprout's picture is of. */
    private record Blade(int kind, boolean right, State state, int size, int sway, int cell) {

        static Blade of(Sprout sprout, RegrowthLaneDraw lane, int scale) {
            return new Blade(sprout.seed() / 2 % KINDS, sprout.right(), sprout.state(), Math.round(sprout.size() * SIZE_STEPS),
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
        RegrowthTailShape tail = new RegrowthTailShape(0, 0,
                new Way(-Math.PI / 2 - lean * 0.35, lean * (1.9 + 0.8 * blade.kind()), 0.4, blade.sway() * EnemyEffects.TAU / SWAYS),
                new Build(tall, blade.cell() * 0.2 * Math.sqrt(blade.cells()), 1, JOINTS));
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
            RegrowthArt.dot(g, tail.tipX(), tail.tipY(), blade.cell() * 0.05, RegrowthArt.LIGHT);
        }
    }

    /** A sinuous cord, and beads of what feeds the boss running up it. */
    static void paintCord(Graphics2D g2, RegrowthCordDraw cord, int scale) {
        List<Vec2> course = cord.course();
        int first = (int) ((1 - cord.left()) * (course.size() - 1));
        Path2D.Double line = new Path2D.Double();
        for (int i = first; i < course.size(); i++) {
            double[] at = at(cord, i, scale);
            if (i == first) {
                line.moveTo(at[0], at[1]);
            } else {
                line.lineTo(at[0], at[1]);
            }
        }
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(scale * 0.11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(cord.held() ? STILL : STEM, 0.9 * cord.alpha()));
        g2.draw(line);
        g2.setStroke(new BasicStroke(scale * 0.045f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(cord.held() ? STILL.brighter() : RegrowthArt.NEW, cord.alpha()));
        g2.draw(line);
        g2.setStroke(stroke);
        if (cord.pulse() >= 0 && cord.pulse() <= 1 && cord.left() >= 1) {
            for (int k = 0; k < BEADS; k++) {
                double along = cord.pulse() * (course.size() - 1) - k * 0.75;
                if (along >= 0) {
                    double[] at = at(cord, along, scale);
                    Glows.paint(g2, at[0], at[1], scale * 0.5, RegrowthArt.NEW, 0.7);
                    RegrowthArt.dot(g2, at[0], at[1], scale * (0.15 - 0.02 * k), RegrowthArt.LIGHT);
                }
            }
        }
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
