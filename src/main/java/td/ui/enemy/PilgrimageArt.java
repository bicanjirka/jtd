package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.render.PilgrimageBossDraw;
import td.ui.render.PilgrimageDraw;
import td.ui.render.PilgrimageLanternsDraw;
import td.ui.render.PilgrimageLightsDraw;
import td.ui.render.PilgrimageLightsDraw.Light;
import td.ui.render.PilgrimageRoadDraw;
import td.ui.render.PilgrimageTollDraw;
import td.ui.render.PilgrimageTrainDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Paints the Pilgrimage's march: the hood it comes out of, the tolls that call it, the lights it carries, its end. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class PilgrimageArt {

    private static final Color WARM = new Color(0xFFC860);
    private static final Color PALE = new Color(0xFFF1CC);
    private static final Color HOOD = new Color(0x54D6DE);
    private static final Color HOOD_SHADE = new Color(0x2A7F98);
    private static final Color HOOD_DARK = new Color(0x184B66);
    private static final Color DARK = new Color(0x04060E);
    private static final Color GOLD = new Color(0xE8B854);
    private static final Color ROAD = new Color(0xB5622E);
    private static final Color LANTERN = new Color(0xFF9E45);
    private static final int TOLL_RINGS = 3;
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

    static void paintOf(Graphics2D g2, PilgrimageBossDraw draw) {
        switch (draw) {
            case PilgrimageTrainDraw train -> PilgrimageTrainArt.paint(g2, train);
            case PilgrimageLightsDraw lights -> lights(g2, lights);
            case PilgrimageRoadDraw road -> road(g2, road);
            case PilgrimageLanternsDraw lanterns -> lanterns(g2, lanterns);
            case PilgrimageTollDraw toll -> toll(g2, toll);
            case PilgrimageDraw piece -> {
                switch (piece.piece()) {
                    case GATE -> gate(g2, piece);
                    case THREAD -> thread(g2, piece);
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
                pool(shapes, light);
            } else {
                shapes.append(BossShapes.sliver(light.x(), light.y(), light.streakX(), light.streakY(), light.size() * 0.6), false);
            }
        }
        g2.setColor(EnemyEffects.faded(draw.onGround() ? WARM : PALE, draw.onGround() ? 0.3 : 1));
        g2.fill(shapes);
    }

    private static void pool(Path2D.Double shapes, Light light) {
        for (int i = 0; i < 6; i++) {
            double a = EnemyEffects.TAU * i / 6;
            double x = light.x() + Math.cos(a) * light.size() * 1.2;
            double y = light.y() + Math.sin(a) * light.size() * 0.75;
            if (i == 0) {
                shapes.moveTo(x, y);
            } else {
                shapes.lineTo(x, y);
            }
        }
        shapes.closePath();
    }

    /** Rings of light run along the road, the first the widest. */
    private static void toll(Graphics2D g2, PilgrimageTollDraw toll) {
        Stroke stroke = g2.getStroke();
        for (int ring = 0; ring < TOLL_RINGS; ring++) {
            int at = ring * toll.course().size() / TOLL_RINGS;
            if (at >= toll.course().size()) {
                break;
            }
            Vec2 middle = toll.course().get(at);
            double r = toll.width() * (0.75 - 0.18 * ring);
            g2.setStroke(new BasicStroke((float) Math.max(1, r * 0.14)));
            g2.setColor(EnemyEffects.faded(PALE, (0.95 - 0.28 * ring) * toll.strength()));
            g2.draw(new Ellipse2D.Double(middle.x() - r, middle.y() - r * 0.7, r * 2, r * 1.4));
        }
        g2.setStroke(stroke);
    }

    /** The road, a band of light with a paler one down its middle. */
    private static void road(Graphics2D g2, PilgrimageRoadDraw draw) {
        if (draw.course().size() < 2) {
            return;
        }
        Path2D.Double road = new Path2D.Double();
        for (Vec2 at : draw.course()) {
            if (road.getCurrentPoint() == null) {
                road.moveTo(at.x(), at.y());
            } else {
                road.lineTo(at.x(), at.y());
            }
        }
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(draw.width(), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(ROAD, 0.5 * draw.strength()));
        g2.draw(road);
        g2.setStroke(new BasicStroke(draw.width() * 0.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(WARM, 0.5 * draw.strength()));
        g2.draw(road);
        g2.setStroke(stroke);
    }

    /** The lamps let go: each a paper lantern going up from the road at its own time. */
    private static void lanterns(Graphics2D g2, PilgrimageLanternsDraw draw) {
        Path2D.Double paper = new Path2D.Double();
        Path2D.Double flames = new Path2D.Double();
        for (int i = 0; i < PilgrimagePoses.LAMPS; i++) {
            double t = (draw.share() - 0.4 * (i * EVEN_STEP * EVEN_STEP % 1)) / 0.6;
            if (t <= 0 || t >= 1) {
                continue;
            }
            Vec2 from = draw.course().get((int) (i * EVEN_STEP % 1 * (draw.course().size() - 1)));
            double r = draw.cell() * (0.16 + 0.12 * BossShapes.noise(i + 7)) * Math.min(1, Math.min(t * 8, (1 - t) * 3));
            double x = from.x() + Math.sin(t * 5 + i) * draw.cell() * 0.5 + (BossShapes.noise(i + 50) - 0.5) * draw.cell() * 5 * t;
            double y = from.y() - t * t * draw.cell() * (4 + 5 * BossShapes.noise(i + 33));
            paper.append(BossShapes.polygon(new double[] {x - r * 0.65, y + r}, new double[] {x - r, y - r * 0.5}, new double[] {x - r * 0.5, y - r},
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
        g2.fill(outline(HOOD_RIM, x, y, r, tall));
        g2.setColor(EnemyEffects.faded(HOOD, alpha));
        g2.fill(outline(HOOD_LIT, x, y, r, tall));
        g2.setColor(EnemyEffects.faded(GOLD, alpha));
        g2.fill(outline(HOOD_MOUTH, x, y, r * 1.07, tall));
        g2.setColor(EnemyEffects.faded(DARK, alpha));
        g2.fill(outline(HOOD_MOUTH, x, y, r, tall));
    }

    private static Path2D.Double outline(double[][] corners, double x, double y, double r, double tall) {
        double[][] placed = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            placed[i] = new double[] {x + corners[i][0] * r, y + (corners[i][1] < 0 ? corners[i][1] * tall : corners[i][1]) * r};
        }
        return BossShapes.polygon(placed);
    }

    /** It draws tight, snaps in its middle and whips back to both ends. */
    private static void thread(Graphics2D g2, PilgrimageDraw thread) {
        double t = thread.share();
        double back = Easing.out(t) / 2;
        double x = thread.x();
        double y = thread.y() - thread.reach() * 0.4;
        double dx = thread.toX() - x;
        double dy = thread.toY() - y;
        g2.setColor(EnemyEffects.faded(PALE, (1 - t) * 0.9));
        g2.fill(BossShapes.sliver(x, y, x + dx * (0.5 - back), y + dy * (0.5 - back), thread.reach() * 0.09));
        g2.fill(BossShapes.sliver(thread.toX(), thread.toY(), thread.toX() - dx * (0.5 - back), thread.toY() - dy * (0.5 - back), thread.reach() * 0.09));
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
            g2.fill(BossShapes.sliver(bare.x() + Math.cos(a) * bare.reach() * out * 0.5, bare.y() + Math.sin(a) * bare.reach() * out * 0.5,
                    bare.x() + Math.cos(a) * bare.reach() * out, bare.y() + Math.sin(a) * bare.reach() * out, bare.reach() * 0.03));
        }
    }

    /** Its hood stands empty, then sinks on itself, its train flat behind it. */
    private static void empties(Graphics2D g2, PilgrimageDraw fall) {
        double r = fall.reach() * 0.55;
        double alpha = 1 - Easing.inOut(0.85, 1, fall.share());
        g2.setColor(EnemyEffects.faded(HOOD_DARK, alpha));
        g2.fill(outline(FALLEN_CLOAK, fall.x(), fall.y() + r * 0.2, r * 1.3, 1));
        hood(g2, fall.x(), fall.y(), r, 1.2 - 0.85 * Easing.inOut(0.03, 0.2, fall.share()), alpha);
    }
}
