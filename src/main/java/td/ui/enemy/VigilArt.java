package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.enemy.VigilWindowArt.Petal;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.render.EnemyLook;
import td.ui.render.VigilBossDraw;
import td.ui.render.VigilCandlesDraw;
import td.ui.render.VigilDraw;
import td.ui.render.VigilFlame;
import td.ui.render.VigilPanesDraw;
import td.ui.render.VigilWindowDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** Paints the lights of the Vigil: what runs out as it absolves itself, the flame and the cross it runs in, its fall. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class VigilArt {

    static final int SIX = 6;
    static final double SIXTH = EnemyEffects.TAU / SIX;
    /** How much flatter than wide what stands round it on the ground is. */
    static final double TILT = 0.8;
    /** The colours of its window as it opens for good, petal by petal. */
    private static final Color[] JEWELS = {new Color(0xE8546A), new Color(0xF2A64B), new Color(0xF4E27A), new Color(0x6CCB8E),
        new Color(0x5FA8F0), new Color(0xA878EC)};
    private static final Color STEEL = new Color(0xD8DCE8);
    private static final Color STEEL_SHADE = new Color(0x8A90A8);
    private static final Color HILT = new Color(0x5A5470);
    /** The arms of its cross, right, down, left and up. */
    private static final double[][] ARMS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    /** What its two bands are lit in; how wide each is to a side where it is widest, and how far out that is, as shares of its reach. */
    private static final Color CROSS_RIM = new Color(0xFFE6A2);
    private static final Color CROSS_HEART = new Color(0xFFF1C4);
    private static final double RIM_WIDE = 0.022;
    private static final double HEART_WIDE = 0.0075;
    private static final double WIDEST = 0.3;
    /** How strongly its hearts shine. */
    private static final double HEART = 0.62;
    /** The heart of an arm that lies along the way it runs: a thread, so that the lane's signs stand out on it. */
    private static final double LANE_HEART = 0.42;
    private static final double LANE_HEART_WIDE = 0.0026;
    /** When in its fall its sword has come down, and when it goes. */
    private static final double SWORD_DOWN = 0.06;
    private static final double SWORD_GOES = 0.9;

    private VigilArt() {
    }

    static void paintOf(Graphics2D g2, VigilBossDraw draw, int scale) {
        switch (draw) {
            case VigilWindowDraw window -> VigilWindowArt.paint(g2, window);
            case VigilCandlesDraw candles -> VigilCandlesArt.paint(g2, candles);
            case VigilPanesDraw panes -> VigilPanesArt.paint(g2, panes);
            case VigilDraw vigil -> paint(g2, vigil, scale);
        }
    }

    /** Its light in its {@code last} phase or before. */
    static Color light(boolean last) {
        return BossArt.lightOf(EnemyLook.VIGIL, last);
    }

    /** The colour {@code flame} burns in: that of what lit it. */
    static Color colorOf(VigilFlame flame) {
        return flame.look().map(MarkerLooks::light).orElseGet(() -> light(false));
    }

    static void paint(Graphics2D g2, VigilDraw draw, int scale) {
        switch (draw.piece()) {
            case ABSOLVED -> absolved(g2, draw, scale);
            case PILLARS -> pillars(g2, draw);
            case CROSS -> cross(g2, draw);
            case FLAME_LIGHT -> flameLight(g2, draw);
            case FLAME -> carried(g2, draw);
            case DAWN -> dawn(g2, draw);
            case SWORD -> sword(g2, draw);
        }
    }

    /** Two six-sided fronts run out, the petals of the window thrown out with the first. */
    private static void absolved(Graphics2D g2, VigilDraw draw, int scale) {
        double t = draw.share();
        double out = Easing.out(t);
        double left = (1 - t) * (1 - t);
        Color light = light(draw.last());
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * (0.12 + 0.2 * out), light, 0.7 * left * draw.alpha());
        for (int i = 0; i < SIX; i++) {
            VigilWindowArt.petal(g2, new Petal(draw.x(), draw.y(), draw.reach() * (0.15 + 0.6 * out), i * SIXTH), light,
                    0.4 * left * draw.alpha());
        }
        Stroke stroke = g2.getStroke();
        for (double late : new double[] {0, 0.18}) {
            double r = draw.reach() * Easing.out(t - late);
            g2.setStroke(new BasicStroke((float) (draw.reach() * 0.012 * (1 - t) + 0.03125 * scale)));
            g2.setColor(EnemyEffects.faded(Color.WHITE, 0.9 * (1 - t) * draw.alpha()));
            g2.draw(FlatShapes.polygon(FlatShapes.hexagon(draw.x(), draw.y(), r, 0, TILT)));
        }
        g2.setStroke(stroke);
    }

    /** A blade of light over every candle. */
    private static void pillars(Graphics2D g2, VigilDraw draw) {
        double t = draw.share();
        double tall = draw.reach() * Easing.out(t * 2.5);
        double wide = draw.reach() * 0.09 * (1 - t);
        for (int i = 0; i < SIX; i++) {
            double x = draw.x() + Math.cos(draw.heading() + i * SIXTH) * draw.reach() * 0.48;
            double y = draw.y() + Math.sin(draw.heading() + i * SIXTH) * draw.reach() * 0.48 * TILT;
            double[] tip = {x, y - tall};
            double[] foot = {x, y + wide * 0.5};
            g2.setColor(EnemyEffects.faded(light(draw.last()), 0.75 * (1 - t) * draw.alpha()));
            g2.fill(FlatShapes.polygon(tip, new double[] {x + wide, y - tall * 0.12}, foot, new double[] {x - wide, y - tall * 0.12}));
            g2.setColor(EnemyEffects.faded(Color.WHITE, (1 - t) * draw.alpha()));
            g2.fill(FlatShapes.polygon(tip, new double[] {x + wide * 0.4, y - tall * 0.12}, foot,
                    new double[] {x - wide * 0.4, y - tall * 0.12}));
        }
    }

    /** Four arms of light out over the ground to the board's edges, each drawn out to a point. */
    private static void cross(Graphics2D g2, VigilDraw draw) {
        double breath = 0.85 + 0.15 * Math.sin(draw.seconds() * 2.2);
        for (double[] arm : ARMS) {
            double along = Math.cos(draw.heading()) * arm[0] + Math.sin(draw.heading()) * arm[1];
            double lane = along * along;
            g2.setColor(EnemyEffects.faded(CROSS_RIM, 0.2 * breath * draw.alpha()));
            g2.fill(ray(draw, arm, RIM_WIDE));
            g2.setColor(EnemyEffects.faded(CROSS_HEART, (HEART + (LANE_HEART - HEART) * lane) * breath * draw.alpha()));
            g2.fill(ray(draw, arm, HEART_WIDE + (LANE_HEART_WIDE - HEART_WIDE) * lane));
        }
    }

    /** One arm, {@code wide} to each side where it is widest. */
    private static Path2D.Double ray(VigilDraw draw, double[] arm, double wide) {
        double far = draw.reach() * draw.share();
        double aside = far * wide;
        double x = draw.x() + arm[0] * far * WIDEST;
        double y = draw.y() + arm[1] * far * WIDEST;
        return FlatShapes.polygon(new double[] {draw.x(), draw.y()}, new double[] {x - arm[1] * aside, y + arm[0] * aside},
                new double[] {draw.x() + arm[0] * far, draw.y() + arm[1] * far}, new double[] {x + arm[1] * aside, y - arm[0] * aside});
    }

    /** What its one flame lights, painted behind it so that it runs dark before its own light. */
    private static void flameLight(Graphics2D g2, VigilDraw draw) {
        double r = draw.reach() * draw.share();
        Glows.paint(g2, draw.x(), draw.y() - r * 0.3, r * 2.6, light(draw.last()), 0.55 * beat(draw) * draw.alpha());
    }

    private static double beat(VigilDraw draw) {
        return 0.92 + 0.08 * Math.sin(draw.seconds() * 11);
    }

    /** Its one flame, streaming back as it runs. */
    private static void carried(Graphics2D g2, VigilDraw draw) {
        double r = draw.reach() * draw.share();
        double bx = -Math.cos(draw.heading());
        double by = -Math.sin(draw.heading());
        for (int k = 0; k < 3; k++) {
            double length = r * (1.9 - 0.5 * k) * (0.9 + 0.1 * Math.sin(draw.seconds() * 9 + k * 2));
            double side = (k - 1) * 0.3 * r + 0.12 * r * Math.sin(draw.seconds() * 7 + k);
            double w = r * 0.17;
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(light(draw.last()), Color.WHITE, 0.3), (0.5 - 0.1 * k) * draw.alpha()));
            g2.fill(FlatShapes.polygon(new double[] {draw.x() - by * w, draw.y() - r * 0.2 + bx * w},
                    new double[] {draw.x() + bx * length - by * side, draw.y() - r * 0.2 + by * length + bx * side - r * 0.35},
                    new double[] {draw.x() + by * w, draw.y() - r * 0.2 - bx * w}));
        }
        VigilCandlesArt.flame(g2, draw.x(), draw.y(), r, light(draw.last()), draw.alpha(), draw.seconds());
    }

    /** Its window opens once more, in every colour, and goes. */
    private static void dawn(Graphics2D g2, VigilDraw draw) {
        double t = draw.share();
        double left = 1 - Easing.inOut(0.45, 1, t);
        double out = Easing.out(t * 2.2);
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * 0.75 * out, light(draw.last()), 0.6 * left * (1 - Easing.inOut(0, 0.5, t) * 0.5));
        for (int i = 0; i < SIX; i++) {
            double opened = Easing.out(t * 3.2 - i * 0.12);
            VigilWindowArt.petal(g2, new Petal(draw.x(), draw.y(), draw.reach() * opened, i * SIXTH - SIXTH / 2),
                    JEWELS[i], 0.5 * left);
            VigilWindowArt.petal(g2, new Petal(draw.x(), draw.y(), draw.reach() * opened * 0.5, i * SIXTH),
                    BeingPainter.mix(JEWELS[i], Color.WHITE, 0.5), 0.3 * left);
        }
    }

    /** Its sword comes down out of the dark and stands where it fell, its tip in the ground. */
    private static void sword(Graphics2D g2, VigilDraw draw) {
        double t = draw.share();
        double left = 1 - Easing.inOut(SWORD_GOES, 1, t);
        double r = draw.reach();
        double foot = draw.y() - r * 2 * (1 - Easing.clamp01(t / SWORD_DOWN));
        double x = draw.x();
        double w = r * 0.07;
        Glows.paint(g2, x, foot - r * 0.5, r * 0.9, light(draw.last()), 0.5 * left);
        double neck = foot - r * 0.78;
        g2.setColor(EnemyEffects.faded(STEEL, left));
        g2.fill(FlatShapes.polygon(new double[] {x, foot}, new double[] {x - w, foot - r * 0.12}, new double[] {x - w, neck},
                new double[] {x, neck}));
        g2.setColor(EnemyEffects.faded(STEEL_SHADE, left));
        g2.fill(FlatShapes.polygon(new double[] {x, foot}, new double[] {x + w, foot - r * 0.12}, new double[] {x + w, neck},
                new double[] {x, neck}));
        g2.setColor(EnemyEffects.faded(light(draw.last()), left));
        g2.fill(new Rectangle2D.Double(x - r * 0.24, neck - r * 0.04, r * 0.48, r * 0.08));
        g2.setColor(EnemyEffects.faded(HILT, left));
        g2.fill(new Rectangle2D.Double(x - w * 0.55, neck - r * 0.26, w * 1.1, r * 0.22));
        g2.setColor(EnemyEffects.faded(light(draw.last()), left));
        g2.fill(FlatShapes.polygon(new double[] {x, neck - r * 0.36}, new double[] {x + w, neck - r * 0.29},
                new double[] {x, neck - r * 0.22}, new double[] {x - w, neck - r * 0.29}));
    }
}
