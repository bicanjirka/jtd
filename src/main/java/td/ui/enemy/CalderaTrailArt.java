package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.CalderaTrailDraw;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints the lava the Caldera leaves on its path: a molten bed on both sides of the lane's own signs, over which plates of crust close as it cools. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CalderaTrailArt {

    private static final Color CINDER = BossLooks.of(EnemyLook.CALDERA).dark();
    private static final Color TRAIL_EMBER = new Color(0xC24A1C);
    private static final Color HOT = new Color(0xFF9A3C);
    /** How much of the lava, from the boss back, still has a hot core. */
    private static final double CORE = 0.75;
    /** A crack into the burnt ground: how wide it is at first and how far aside it runs, as shares of the way between two bends, and how far past the middle the longest comes. */
    private static final double CRACK_WIDE = 0.5;
    private static final double CRACK_SLANTS = 0.7;
    private static final double CRACK_REACHES = 1.1;
    /** How dark the ground the lane's signs lie on is burnt. */
    private static final double BURNT = 0.6;
    /** The most of the bed's width that ground takes, once little is left of the bed. */
    private static final double MOST_BURNT = 0.5;
    /** A plate of crust between two bends: its corners along the bed, and across it from the bank it hangs on, 0, to the burnt ground, 1. */
    private static final double[][] PLATE = {{-0.42, 0}, {0.3, 0.05}, {0.46, 0.55}, {0.24, 0.9}, {-0.2, 1}, {-0.5, 0.6}};
    /** Over how many bends a plate closes to its whole length, and how long it is at first. */
    private static final double CLOSES_OVER = 5;
    private static final double THIN_PLATE = 0.5;
    /** Keeps the outer edge of a corner sharper than a square one from running far out. */
    private static final double MITRE_LEAST = 0.8;

    private CalderaTrailArt() {
    }

    static void paint(Graphics2D g2, CalderaTrailDraw trail) {
        List<Vec2> course = trail.course();
        if (course.size() < 2) {
            return;
        }
        g2.setColor(EnemyEffects.faded(CINDER, BURNT * trail.alpha()));
        g2.fill(burnt(trail));
        g2.setColor(EnemyEffects.faded(TRAIL_EMBER, trail.alpha()));
        g2.fill(banks(trail, 1, 1));
        g2.setColor(EnemyEffects.faded(HOT, trail.alpha()));
        g2.fill(banks(trail, CORE, 0.75));
        g2.fill(cracks(trail));
        Path2D.Double crust = new Path2D.Double();
        for (int i = 1; i < course.size() - 1; i++) {
            plate(crust, trail, i);
        }
        g2.setColor(EnemyEffects.faded(CINDER, trail.alpha()));
        g2.fill(crust);
    }

    /** The plate on the bed behind bend {@code i}, hung on one bank or the other. */
    private static void plate(Path2D.Double crust, CalderaTrailDraw trail, int i) {
        List<Vec2> course = trail.course();
        int own = trail.first() - i;
        double age = i - 1 + trail.into();
        double grown = Math.min(1, age) * (THIN_PLATE + (1 - THIN_PLATE) * Easing.clamp01(age / CLOSES_OVER));
        double goes = Math.min(1, course.size() - 1 - age);
        double half = trail.width() / 2 * thinning(trail, i, 1) * goes;
        double burnt = Math.min(trail.signs() / 2, MOST_BURNT * half);
        int side = own % 2 == 0 ? 1 : -1;
        double large = 0.7 + 1.1 * Noise.of(own, -1);
        double reaches = 0.55 + 0.7 * Noise.of(own, -2);
        double slants = 0.6 * (Noise.of(own, -3) - 0.5);
        Path2D.Double plate = new Path2D.Double();
        for (int k = 0; k < PLATE.length; k++) {
            double across = Math.min(1, PLATE[k][1] * reaches * (0.85 + 0.3 * Noise.of(own, k + PLATE.length)));
            double along = 0.5 + PLATE[k][0] * grown * large * (0.85 + 0.3 * Noise.of(own, k)) + across * slants;
            double out = side * (half + (burnt - half) * across);
            across(plate, trail, i, along, -out);
        }
        plate.closePath();
        crust.append(plate, false);
    }

    /** The ground down its middle that the lava has only burnt, where the lane's signs lie. */
    private static Path2D.Double burnt(CalderaTrailDraw trail) {
        Path2D.Double path = new Path2D.Double();
        int last = trail.course().size() - 1;
        for (int i = 0; i <= last; i++) {
            corner(path, trail, i, 1, inner(trail, i, 1));
            if (i < last) {
                knee(path, trail, i, 1, (inner(trail, i, 1) + inner(trail, i + 1, 1)) / 2);
            }
        }
        for (int i = last; i >= 0; i--) {
            if (i < last) {
                knee(path, trail, i, -1, (inner(trail, i, -1) + inner(trail, i + 1, -1)) / 2);
            }
            corner(path, trail, i, -1, inner(trail, i, -1));
        }
        path.closePath();
        return path;
    }

    /** Where the core runs into cracks of the burnt ground: each pointed by the middle, so that no sign is lost in one. */
    private static Path2D.Double cracks(CalderaTrailDraw trail) {
        List<Vec2> course = trail.course();
        Path2D.Double cracks = new Path2D.Double();
        for (int i = 1; i < course.size() - 1; i++) {
            int own = trail.first() - i;
            double wide = CRACK_WIDE * Math.min(1, i - 1 + trail.into()) * thinning(trail, i, CORE) * (0.5 + Noise.of(own, -4)) / 2;
            if (wide <= 0) {
                continue;
            }
            double slants = CRACK_SLANTS * (Noise.of(own, -5) - 0.5);
            int side = Noise.of(own, -6) < 0.5 ? 1 : -1;
            double bank = side * inner(trail, i, -side);
            double tip = -bank * CRACK_REACHES * Noise.of(own, -7);
            Path2D.Double crack = new Path2D.Double();
            across(crack, trail, i, slants - wide, 1.1 * bank);
            across(crack, trail, i, slants + wide, 1.1 * bank);
            across(crack, trail, i, 0.3 * wide, 0.2 * bank);
            across(crack, trail, i, -slants, tip);
            across(crack, trail, i, -0.4 * wide, 0.3 * bank);
            crack.closePath();
            cracks.append(crack, false);
        }
        return cracks;
    }

    /** On to the point {@code along} of the way from bend {@code i} to the one behind it and {@code out} to its left, round the corner where the lane turns one. */
    private static void across(Path2D path, CalderaTrailDraw trail, int i, double along, double out) {
        int way = along < 0 && turns(trail, i - 1) ? i - 1 : along > 1 && turns(trail, i + 1) ? i + 1 : i;
        if (turns(trail, way)) {
            round(path, trail, way, along + i - way, out);
            return;
        }
        Vec2 at = trail.course().get(i);
        Vec2 back = trail.course().get(i + 1);
        double dx = back.x() - at.x();
        double dy = back.y() - at.y();
        double length = Math.max(0.01, Math.hypot(dx, dy));
        FlatShapes.to(path, at.x() + dx * along + dy / length * out, at.y() + dy * along - dx / length * out);
    }

    private static boolean turns(CalderaTrailDraw trail, int way) {
        return way >= 0 && way < trail.knees().size() && trail.knees().get(way).isPresent();
    }

    /** The same on a way that turns a corner. */
    private static void round(Path2D path, CalderaTrailDraw trail, int way, double along, double out) {
        Vec2 knee = trail.knees().get(way).orElseThrow();
        Vec2 at = trail.course().get(way);
        Vec2 back = trail.course().get(way + 1);
        double before = Math.hypot(knee.x() - at.x(), knee.y() - at.y());
        double share = before / (before + Math.hypot(back.x() - knee.x(), back.y() - knee.y()));
        boolean past = along > share;
        double toKnee = past ? (1 - along) / (1 - share) : along / share;
        Vec2 from = past ? back : at;
        Vec2 straight = past ? left(knee, back) : left(at, knee);
        Vec2 mitre = mitre(at, knee, back);
        double turned = Easing.clamp01(toKnee);
        FlatShapes.to(path, from.x() + (knee.x() - from.x()) * toKnee + out * (straight.x() + (mitre.x() - straight.x()) * turned),
                from.y() + (knee.y() - from.y()) * toKnee + out * (straight.y() + (mitre.y() - straight.y()) * turned));
    }

    /** On to the point {@code out} on {@code side} from the corner the lane turns between bend {@code i} and the one behind it, if it does. */
    private static void knee(Path2D path, CalderaTrailDraw trail, int i, int side, double out) {
        if (turns(trail, i)) {
            Vec2 knee = trail.knees().get(i).orElseThrow();
            Vec2 mitre = mitre(trail.course().get(i), knee, trail.course().get(i + 1));
            FlatShapes.to(path, knee.x() + mitre.x() * side * out, knee.y() + mitre.y() * side * out);
        }
    }

    /** The way to the left at a corner, as long as keeps an edge as far from the lane there as beside it. */
    private static Vec2 mitre(Vec2 at, Vec2 knee, Vec2 back) {
        Vec2 one = left(at, knee);
        Vec2 other = left(knee, back);
        double by = 1 / Math.max(MITRE_LEAST, 1 + one.x() * other.x() + one.y() * other.y());
        return new Vec2((one.x() + other.x()) * by, (one.y() + other.y()) * by);
    }

    /** One pixel to the left of the way from {@code at} back to {@code back}. */
    private static Vec2 left(Vec2 at, Vec2 back) {
        double dx = back.x() - at.x();
        double dy = back.y() - at.y();
        double length = Math.max(0.01, Math.hypot(dx, dy));
        return new Vec2(dy / length, -dx / length);
    }

    /** The lava on both sides of that ground, the first {@code share} of it, {@code wide} as wide as it is. */
    private static Path2D.Double banks(CalderaTrailDraw trail, double share, double wide) {
        int last = (int) Math.ceil((trail.course().size() - 1) * share);
        Path2D.Double banks = new Path2D.Double();
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double bank = new Path2D.Double();
            for (int i = 0; i <= last; i++) {
                double out = Math.max(inner(trail, i, side), wide * outer(trail, i, side, share));
                corner(bank, trail, i, side, out);
                if (i < last) {
                    double next = Math.max(inner(trail, i + 1, side), wide * outer(trail, i + 1, side, share));
                    knee(bank, trail, i, side, (out + next) / 2);
                }
            }
            for (int i = last; i >= 0; i--) {
                if (i < last) {
                    knee(bank, trail, i, side, (inner(trail, i, side) + inner(trail, i + 1, side)) / 2);
                }
                corner(bank, trail, i, side, inner(trail, i, side));
            }
            bank.closePath();
            banks.append(bank, false);
        }
        return banks;
    }

    /** What is left at bend {@code i} of the width of its first {@code share}: less, steadily, as the boss walks on. */
    private static double thinning(CalderaTrailDraw trail, int i, double share) {
        double age = i == 0 ? 0 : i - 1 + trail.into();
        return Math.sqrt(Math.max(0, 1 - age / (trail.course().size() - 1) / share));
    }

    /** How far out the bank of the first {@code share} of it is at bend {@code i} on {@code side}, with its own jag. */
    private static double outer(CalderaTrailDraw trail, int i, int side, double share) {
        double jag = Noise.of((trail.first() - i) * 2 + (side + 1) / 2);
        return thinning(trail, i, share) * trail.width() / 2 * (0.7 + 0.6 * jag);
    }

    /** How far out the burnt ground is there. */
    private static double inner(CalderaTrailDraw trail, int i, int side) {
        double jag = Noise.of((trail.first() - i) * 2 + (side + 1) / 2, -8);
        return Math.min(trail.signs() / 2 * (0.7 + 0.8 * jag), MOST_BURNT * outer(trail, i, side, 1));
    }

    /** On to the point {@code out} from bend {@code i} on {@code side}. */
    private static void corner(Path2D path, CalderaTrailDraw trail, int i, int side, double out) {
        List<Vec2> course = trail.course();
        Vec2 at = course.get(i);
        Vec2 mitre = mitre(course.get(Math.max(i - 1, 0)), at, course.get(Math.min(i + 1, course.size() - 1)));
        FlatShapes.to(path, at.x() + mitre.x() * side * out, at.y() + mitre.y() * side * out);
    }
}
