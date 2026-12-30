package td.ui.tower;

import td.ui.paint.FlatShapes;
import td.ui.paint.SceneLight;
import td.ui.render.DragonFireDraw;
import td.ui.render.FlameDraw;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * What a loose Dragon burns: its breath fans from its mouth to the front, which lies as far out as it burns, rolls back
 * under its wings, and stays behind on the ground in tongues that thin and go out. The tongues keep their places on the
 * ground; only the front flies with the Dragon. It falls from the sky, over whatever stands.
 */
final class DragonFireArt {

    private static final double SHADE_ALPHA = 0.88;
    /** The front rolls in this many billows a side, so deep a share of the reach, on their way back from its middle. */
    private static final double BILLOWS = 3.2;
    private static final double BILLOW_DEEP = 0.13;
    private static final double BILLOWS_ROLL = 1.5;
    private static final int FRONT_STEPS = 44;
    /** The front's mass goes this far back, in cells, where the tongues take over. */
    private static final double BACK = 0.55;
    /** Where the mouth is, ahead of its middle, in cells. */
    private static final double MOUTH = 0.72;
    private static final int FAN = 7;
    private static final double FAN_WIDE = Math.toRadians(68);
    /** How far out a flame of the breath is thickest, and how far its point is swept to its side, in radians. */
    private static final double BELLY = 0.5;
    private static final double SWEPT = 0.22;
    /** The tongues left behind: how far apart along the way, how many across it, how thick and how long, in cells. */
    private static final double ROW = 0.4;
    private static final int ACROSS = 5;
    private static final double THICK = 0.27;
    private static final double LONG = 1.2;
    /** Not every tongue is hot enough to glow in its middle. */
    private static final double LIT_SHARE = 0.62;

    private DragonFireArt() {
    }

    static void paint(Graphics2D g2, DragonFireDraw fire, SceneLight light) {
        double out = fire.reach() + DragonFireDraw.TAIL_CELLS * fire.unit();
        BlastPen.still(g2, fire, fire.x(), fire.y(), out, 0,
                g -> BlastPen.round(g, fire.x(), fire.y(), fire.unit(), pen -> {
                    pen.g().rotate(fire.heading());
                    burn(pen, fire);
                }));
        CaptiveArt.dragonShadow(g2, fire, light);
    }

    /** Layer by layer, each filled once, so its tongues are one fire. */
    private static void burn(BlastPen pen, DragonFireDraw fire) {
        double reach = lit(fire);
        if (reach <= 0) {
            return;
        }
        Path2D.Double shade = front(reach, fire.flown(), 0);
        tongues(shade, fire, 1, 1, 1);
        layer(pen, shade, FlameTones.Layer.SHADE, SHADE_ALPHA);
        Path2D.Double body = front(reach * 0.88, fire.flown(), 0.9);
        tongues(body, fire, 0.78, 0.86, 1);
        layer(pen, body, FlameTones.Layer.BODY, 1);
        Path2D.Double lit = new Path2D.Double(Path2D.WIND_NON_ZERO);
        tongues(lit, fire, 0.4, 0.7, LIT_SHARE);
        fan(lit, reach, fire.flown(), 0.2, 0.96);
        layer(pen, lit, FlameTones.Layer.LIGHT, 1);
        Path2D.Double gold = new Path2D.Double(Path2D.WIND_NON_ZERO);
        fan(gold, reach, fire.flown(), 0.11, 0.82);
        layer(pen, gold, FlameTones.Layer.GOLD, 1);
    }

    private static void layer(BlastPen pen, Path2D.Double shape, FlameTones.Layer layer, double alpha) {
        pen.fill(shape, FlameTones.of(FlameDraw.Fire.DRAGON, layer), alpha);
    }

    /** How far out it burns now, in cells: its breath runs out ahead only as it comes over the board's edge. */
    private static double lit(DragonFireDraw fire) {
        return (fire.reach() / fire.unit() + Math.min(0, fire.flown())) * fire.left();
    }

    /** The mass at the front, {@code reach} out: half a round ahead of the Dragon, its edge rolling back to both sides. */
    private static Path2D.Double front(double reach, double flown, double shift) {
        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i <= FRONT_STEPS; i++) {
            // From the right wing round to the left: the way the tongues wind, so filled as one neither cuts the other.
            double angle = Math.PI / 2 - Math.PI * i / FRONT_STEPS;
            double billow = Math.abs(Math.sin(Math.abs(angle) * BILLOWS - flown * BILLOWS_ROLL + shift));
            double out = reach * (1 - BILLOW_DEEP * (1 - billow));
            FlatShapes.to(p, Math.cos(angle) * out, Math.sin(angle) * out);
        }
        double back = BACK * Math.min(1, reach);
        p.lineTo(-back, -reach * 0.8);
        p.lineTo(-back, reach * 0.8);
        p.closePath();
        return p;
    }

    /** The breath itself: flames from the mouth whose points lick {@code far} of the way out to the front, {@code thick} at most. */
    private static void fan(Path2D.Double path, double reach, double flown, double thick, double far) {
        double mouth = Math.min(MOUTH, reach * 0.5);
        for (int i = 0; i < FAN; i++) {
            double across = 2.0 * i / (FAN - 1) - 1;
            double angle = FAN_WIDE * across + 0.08 * Math.sin(flown * 3.1 + i * 2.4);
            double longest = i % 2 == 0 ? 1 : 0.84;
            double out = reach * far * longest * (0.95 + 0.05 * Math.sin(flown * 4.3 + i * 1.7));
            double r = thick * (1 - 0.25 * Math.abs(across)) * Math.min(1, reach);
            double tipX = Math.cos(angle) * out;
            double tipY = Math.sin(angle) * out;
            double x = mouth + (tipX - mouth) * BELLY;
            double y = tipY * BELLY;
            path.append(BlastShapes.drop(x, y, mouth, 0, r), false);
            // Its point is swept back round the front, as the whole fire is.
            path.append(BlastShapes.drop(x, y, Math.cos(angle + SWEPT * across) * out, Math.sin(angle + SWEPT * across) * out, r), false);
        }
    }

    /** What burns on behind: tongues {@code thick} of their full size, gone after {@code lasts} of the tail, {@code share} of them all. */
    private static void tongues(Path2D.Double path, DragonFireDraw fire, double thick, double lasts, double share) {
        double reach = lit(fire);
        double flown = fire.flown();
        int first = (int) Math.ceil((flown - DragonFireDraw.TAIL_CELLS) / ROW);
        int last = (int) Math.floor((flown + 0.3) / ROW);
        for (int row = first; row <= last; row++) {
            boolean between = Math.floorMod(row, 2) == 1;
            int count = between ? ACROSS - 1 : ACROSS;
            for (int i = 0; i < count; i++) {
                long seed = row * 31L + 7;
                if (TowerLifeArt.hash(seed + 3, i) >= share) {
                    continue;
                }
                double x = row * ROW - flown + 0.36 * (TowerLifeArt.hash(seed, i) - 0.5);
                double life = DragonFireDraw.TAIL_CELLS * lasts * (0.72 + 0.28 * TowerLifeArt.hash(seed, i + ACROSS));
                double age = Math.clamp(-x / life, 0, 1);
                double left = 1 - age * age;
                double r = THICK * thick * left * (0.7 + 0.5 * TowerLifeArt.hash(seed, i + 2 * ACROSS)) * fire.left();
                if (r <= 0.004) {
                    continue;
                }
                double side = (2.0 * i / (count - 1) - 1) * (between ? 1 - 1.0 / (ACROSS - 1) : 1);
                double y = side * (reach - THICK * 1.1);
                double sway = 0.09 * Math.sin(flown * 2.6 + row * 1.9 + i * 2.3) * age;
                double tail = LONG * (0.45 + 0.55 * thick) * (0.5 + 0.9 * age) * (1 - 0.75 * age * age);
                path.append(BlastShapes.drop(x, y + sway, x - r - tail, y * 0.94 - sway, r), false);
            }
        }
    }
}
