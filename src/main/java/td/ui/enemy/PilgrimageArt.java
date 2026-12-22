package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.EnemyLook;
import td.ui.render.PilgrimageBossDraw;
import td.ui.render.PilgrimageDraw;
import td.ui.render.PilgrimageLanternsDraw;
import td.ui.render.PilgrimageLightsDraw;
import td.ui.render.PilgrimageLightsDraw.Light;
import td.ui.render.PilgrimageRoadDraw;
import td.ui.render.PilgrimageThreadDraw;
import td.ui.render.PilgrimageTollDraw;
import td.ui.render.PilgrimageTrainDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints the Pilgrimage's march: the hood it comes out of, the tolls that call it, the lights it carries, its end. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class PilgrimageArt {

    private static final Color WARM = new Color(0xFFC860);
    private static final Color PALE = new Color(0xFFF1CC);
    private static final Color HOOD = PilgrimageBeing.HOOD;
    static final Color HOOD_SHADE = new Color(0x2A7F98);
    static final Color HOOD_DARK = new Color(0x184B66);
    private static final Color DARK = BossLooks.of(EnemyLook.PILGRIMAGE).dark();
    private static final Color GOLD = PilgrimageBeing.BELL;
    private static final Color ROAD = new Color(0xB5622E);
    private static final Color LANTERN = new Color(0xFF9E45);
    /** How far a lantern's pool on the ground reaches, as a share of its light, and how flat it lies. */
    private static final double POOL_WIDE = 1.2;
    private static final double POOL_FLAT = 0.625;
    /** Over how many cells the road changes how broad it is. */
    private static final double ROAD_WAVERS = 1.8;
    private static final int TOLL_WAVES = 3;
    /** A toll's wave: how many corners its front has, how far round it bends either way, how thick it is, beside its size, and how flat it lies. */
    private static final int WAVE_CORNERS = 13;
    private static final double WAVE_BENDS = 1.2;
    private static final double WAVE_THICK = 0.29;
    private static final double GROUND_FLAT = 0.7;
    /** How much larger a wave is on the open road, where a pilgrim stands in its middle, and how much less one behind another fades there. */
    private static final double WAVE_OPENS = 0.45;
    private static final double WAVE_KEEPS = 0.45;
    /** Spreads what it steps evenly between 0 and 1. */
    private static final double EVEN_STEP = 0.618;
    private static final double CARRIED_UP = 1.4;
    /** The hood's corners in its own size, its foot at 0. */
    private static final double[][] HOOD_RIM = {{-0.95, 0.55}, {-1.08, -0.15}, {-0.85, -0.8}, {-0.3, -1.25}, {0.4, -1.4}, {1.05, -1.2},
        {1.42, -0.72}, {0.98, -0.82}, {1.08, -0.15}, {0.95, 0.55}};
    private static final double[][] HOOD_LIT = {{-0.95, 0.55}, {-1.08, -0.15}, {-0.85, -0.8}, {-0.3, -1.25}, {0.4, -1.4}, {-0.1, -0.95},
        {-0.65, 0.55}};
    private static final double[][] HOOD_MOUTH = {{-0.6, 0.5}, {-0.74, 0}, {-0.6, -0.52}, {-0.22, -0.85}, {0.22, -0.85}, {0.6, -0.52},
        {0.74, 0}, {0.6, 0.5}};
    private static final double[][] FALLEN_CLOAK = {{-1.1, 0.2}, {-0.8, -0.35}, {0.3, -0.45}, {1.2, -0.15}, {0.85, 0.4}, {-0.4, 0.48}};
    /** Where a pair of eyes opens in the dark of the gate, aside and up. */
    private static final double[][] GATE_EYES = {{0.26, 0.3}, {0.44, -0.05}, {0.14, 0.62}, {0.2, -0.22}};

    private PilgrimageArt() {
    }

    static void paintOf(Graphics2D g2, PilgrimageBossDraw draw, int scale) {
        switch (draw) {
            case PilgrimageTrainDraw train -> PilgrimageTrainArt.paint(g2, train, scale);
            case PilgrimageLightsDraw lights -> lights(g2, lights);
            case PilgrimageRoadDraw road -> road(g2, road, scale);
            case PilgrimageLanternsDraw lanterns -> lanterns(g2, lanterns, scale);
            case PilgrimageTollDraw toll -> toll(g2, toll);
            case PilgrimageThreadDraw thread -> thread(g2, thread);
            case PilgrimageDraw piece -> {
                switch (piece.piece()) {
                    case GATE -> gate(g2, piece);
                    case BARE -> bare(g2, piece);
                    case EMPTIES -> empties(g2, piece);
                }
            }
        }
    }

    /** Every pilgrim's pool, or the streak of one that runs, as one fill; every lantern as another. */
    private static void lights(Graphics2D g2, PilgrimageLightsDraw draw) {
        Path2D.Double shapes = new Path2D.Double();
        for (Light light : draw.lights()) {
            if (!draw.onGround()) {
                PilgrimageTrainArt.diamond(shapes, light.x() + light.size(), light.y() - light.size() * CARRIED_UP, light.size() * 0.3);
            } else if (light.streakX() == light.x() && light.streakY() == light.y()) {
                shapes.append(FlatShapes.polygon(FlatShapes.hexagon(light.x(), light.y(), light.size() * POOL_WIDE, 0, POOL_FLAT)), false);
            } else {
                shapes.append(FlatShapes.sliver(light.x(), light.y(), light.streakX(), light.streakY(), light.size() * 0.6), false);
            }
        }
        g2.setColor(EnemyEffects.faded(draw.onGround() ? WARM : PALE, draw.onGround() ? 0.3 : 1));
        g2.fill(shapes);
    }

    /** Waves of light run along the road, the first the widest: each a crescent, its front bent the way it runs. */
    private static void toll(Graphics2D g2, PilgrimageTollDraw toll) {
        List<Vec2> course = toll.course();
        for (int wave = 0; wave < TOLL_WAVES; wave++) {
            int at = wave * course.size() / TOLL_WAVES;
            if (at + 1 >= course.size()) {
                break;
            }
            Vec2 middle = course.get(at);
            Vec2 behind = course.get(at + 1);
            g2.setColor(EnemyEffects.faded(PALE, (0.95 - 0.28 * wave * (1 - WAVE_KEEPS * toll.clear())) * toll.strength()));
            g2.fill(crescent(middle, Math.atan2(middle.y() - behind.y(), middle.x() - behind.x()), (1 + WAVE_OPENS * toll.clear()) * toll.width() * (0.75 - 0.18 * wave)));
        }
    }

    /** A crescent on the ground round {@code at}, {@code r} out to its front, which looks {@code heading}. */
    private static Path2D.Double crescent(Vec2 at, double heading, double r) {
        double[][] corners = new double[2 * WAVE_CORNERS][];
        for (int i = 0; i < WAVE_CORNERS; i++) {
            double aside = 2.0 * i / (WAVE_CORNERS - 1) - 1;
            double front = Math.cos(aside * WAVE_BENDS);
            double thick = WAVE_THICK * (1 - aside * aside);
            corners[i] = onRoad(at, heading, r * front, r * Math.sin(aside * WAVE_BENDS));
            corners[corners.length - 1 - i] = onRoad(at, heading, r * (front - thick), r * Math.sin(aside * WAVE_BENDS));
        }
        return FlatShapes.polygon(corners);
    }

    private static double[] onRoad(Vec2 at, double heading, double ahead, double aside) {
        return new double[] {at.x() + Math.cos(heading) * ahead - Math.sin(heading) * aside,
            at.y() + (Math.sin(heading) * ahead + Math.cos(heading) * aside) * GROUND_FLAT};
    }

    /** The road, light spilled out of the gate: broad there and pointed at its foot, a paler tongue in it. */
    private static void road(Graphics2D g2, PilgrimageRoadDraw draw, int scale) {
        if (draw.course().size() < 2) {
            return;
        }
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(ROAD, WARM, 0.2), 0.62 * draw.strength()));
        g2.fill(spilled(draw, ROAD_WAVERS * scale, 1, 0));
        g2.setColor(EnemyEffects.faded(WARM, 0.62 * draw.strength()));
        g2.fill(spilled(draw, ROAD_WAVERS * scale, 0.5, 1));
    }

    /** What is lit of the road, {@code wide} as wide as it is: its edges, its own by {@code number}, change every {@code wavers} pixels. */
    private static Path2D.Double spilled(PilgrimageRoadDraw draw, double wavers, double wide, int number) {
        List<Vec2> course = draw.course();
        int last = course.size() - 1;
        double[][] corners = new double[2 * course.size()][];
        double fromGate = 0;
        double whole = 1e-6;
        for (int i = last; i > 0; i--) {
            whole += Math.hypot(course.get(i).x() - course.get(i - 1).x(), course.get(i).y() - course.get(i - 1).y());
        }
        for (int i = last; i >= 0; i--) {
            Vec2 at = course.get(i);
            Vec2 ahead = course.get(Math.max(0, i - 1));
            Vec2 back = course.get(Math.min(last, i + 1));
            if (i < last) {
                fromGate += Math.hypot(back.x() - at.x(), back.y() - at.y());
            }
            double length = Math.max(1e-6, Math.hypot(ahead.x() - back.x(), ahead.y() - back.y()));
            double nx = -(ahead.y() - back.y()) / length;
            double ny = (ahead.x() - back.x()) / length;
            double half = draw.width() / 2 * wide * Math.sqrt(Math.max(0, 1 - fromGate / whole));
            double left = half * (0.75 + 0.5 * uneven(fromGate / wavers, number * 2));
            double right = half * (0.75 + 0.5 * uneven(fromGate / wavers, number * 2 + 1));
            corners[i] = new double[] {at.x() + nx * left, at.y() + ny * left};
            corners[corners.length - 1 - i] = new double[] {at.x() - nx * right, at.y() - ny * right};
        }
        return FlatShapes.polygon(corners);
    }

    /** A number from 0 to 1 that drifts as {@code along} goes on. */
    private static double uneven(double along, int edge) {
        int step = (int) Math.floor(along);
        double from = Noise.of(edge, step);
        return from + (Noise.of(edge, step + 1) - from) * Easing.inOut(along - step);
    }

    /** The lamps let go: each a paper lantern going up from the road at its own time. */
    private static void lanterns(Graphics2D g2, PilgrimageLanternsDraw draw, int scale) {
        Path2D.Double paper = new Path2D.Double();
        Path2D.Double flames = new Path2D.Double();
        for (int i = 0; i < PilgrimagePoses.LAMPS; i++) {
            double t = (draw.share() - PilgrimageLanternsDraw.ALL_RISEN * (i * EVEN_STEP * EVEN_STEP % 1)) / (1 - PilgrimageLanternsDraw.ALL_RISEN);
            if (t <= 0 || t >= 1) {
                continue;
            }
            Vec2 from = draw.course().get((int) (i * EVEN_STEP % 1 * (draw.course().size() - 1)));
            double r = scale * (0.16 + 0.12 * Noise.of(i + 7)) * Math.min(1, Math.min(t * 8, (1 - t) * 3));
            double x = from.x() + Math.sin(t * 5 + i) * scale * 0.5 + (Noise.of(i + 50) - 0.5) * scale * 5 * t;
            double y = from.y() - t * t * scale * (4 + 5 * Noise.of(i + 33));
            paper.append(FlatShapes.polygon(new double[] {x - r * 0.65, y + r}, new double[] {x - r, y - r * 0.5}, new double[] {x - r * 0.5, y - r},
                    new double[] {x + r * 0.5, y - r}, new double[] {x + r, y - r * 0.5}, new double[] {x + r * 0.65, y + r}), false);
            PilgrimageTrainArt.diamond(flames, x, y + r * 0.35, r * 0.55);
        }
        g2.setColor(LANTERN);
        g2.fill(paper);
        g2.setColor(PALE);
        g2.fill(flames);
    }

    /** A great hood standing at the head of the lane, the more eyes in its dark the wider it stands. */
    private static void gate(Graphics2D g2, PilgrimageDraw gate) {
        double r = gate.reach();
        double alpha = Math.min(1, gate.share() * 3);
        Glows.paint(g2, gate.x(), gate.y(), (float) (r * 2), WARM, 0.35 * gate.share());
        hood(g2, gate.x(), gate.y(), r, 1, alpha);
        Path2D.Double eyes = new Path2D.Double();
        int pairs = (int) Math.round(gate.share() * GATE_EYES.length);
        for (int i = 0; i < pairs; i++) {
            for (int side = -1; side <= 1; side += 2) {
                PilgrimageTrainArt.diamond(eyes, gate.x() + side * r * GATE_EYES[i][0], gate.y() - r * GATE_EYES[i][1], r * (i == 0 ? 0.13 : 0.075));
            }
        }
        g2.setColor(EnemyEffects.faded(PALE, alpha));
        g2.fill(eyes);
    }

    /** An open hood, its tip hanging over to one side, {@code tall} of its height up. */
    private static void hood(Graphics2D g2, double x, double y, double r, double tall, double alpha) {
        g2.setColor(EnemyEffects.faded(HOOD_SHADE, alpha));
        g2.fill(FlatShapes.polygonAt(HOOD_RIM, x, y, r, tall));
        g2.setColor(EnemyEffects.faded(HOOD, alpha));
        g2.fill(FlatShapes.polygonAt(HOOD_LIT, x, y, r, tall));
        g2.setColor(EnemyEffects.faded(GOLD, alpha));
        g2.fill(FlatShapes.polygonAt(HOOD_MOUTH, x, y, r * 1.07, tall));
        g2.setColor(EnemyEffects.faded(DARK, alpha));
        g2.fill(FlatShapes.polygonAt(HOOD_MOUTH, x, y, r, tall));
    }

    /** It draws tight, snaps in its middle and whips back to both ends. */
    private static void thread(Graphics2D g2, PilgrimageThreadDraw thread) {
        double t = thread.share();
        double back = Easing.out(t) / 2;
        double x = thread.x();
        double y = thread.y() - thread.reach() * 0.4;
        double dx = thread.toX() - x;
        double dy = thread.toY() - y;
        g2.setColor(EnemyEffects.faded(PALE, (1 - t) * 0.9));
        g2.fill(FlatShapes.sliver(x, y, x + dx * (0.5 - back), y + dy * (0.5 - back), thread.reach() * 0.09));
        g2.fill(FlatShapes.sliver(thread.toX(), thread.toY(), thread.toX() - dx * (0.5 - back), thread.toY() - dy * (0.5 - back), thread.reach() * 0.09));
        double r = thread.reach() * (0.25 + 0.5 * Easing.out(t));
        Path2D.Double spark = new Path2D.Double();
        PilgrimageTrainArt.diamond(spark, x, y, r * (1 - t));
        g2.fill(spark);
    }

    /** Its last lamp out: what held it together flies off it. */
    private static void bare(Graphics2D g2, PilgrimageDraw bare) {
        double t = bare.share();
        double out = Easing.out(t);
        Glows.paint(g2, bare.x(), bare.y(), bare.reach() * (0.2 + 0.4 * (float) out), PALE, 0.8 * (1 - t));
        g2.setColor(EnemyEffects.faded(PALE, 1 - t));
        for (int i = 0; i < PilgrimagePoses.LAMPS_A_BAND; i++) {
            double a = EnemyEffects.TAU * i / PilgrimagePoses.LAMPS_A_BAND;
            g2.fill(FlatShapes.sliver(bare.x() + Math.cos(a) * bare.reach() * out * 0.5, bare.y() + Math.sin(a) * bare.reach() * out * 0.5,
                    bare.x() + Math.cos(a) * bare.reach() * out, bare.y() + Math.sin(a) * bare.reach() * out, bare.reach() * 0.03));
        }
    }

    /** Its hood stands empty, then sinks on itself, its train flat behind it. */
    private static void empties(Graphics2D g2, PilgrimageDraw fall) {
        double r = fall.reach() * 0.55;
        double alpha = 1 - Easing.inOut(0.85, 1, fall.share());
        g2.setColor(EnemyEffects.faded(HOOD_DARK, alpha));
        g2.fill(FlatShapes.polygonAt(FALLEN_CLOAK, fall.x(), fall.y() + r * 0.2, r * 1.3, 1));
        hood(g2, fall.x(), fall.y(), r, 1.2 - 0.85 * Easing.inOut(0.03, 0.2, fall.share()), alpha);
    }
}
