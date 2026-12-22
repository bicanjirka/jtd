package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.StillPictures;
import td.ui.render.ColossusBossDraw;
import td.ui.render.ColossusHeatDraw;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Paints the heat that runs along the lane from the crossing where the Iron Colossus will stop: one crack torn into the
 * ground beside the lane's own signs, wide here and a hair there, molten within, small cracks running off it away from the
 * lane; and as it reaches the exit, the exit glowing. It is live while it runs out and kept once it stands still.
 */
final class ColossusHeatArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.COLOSSUS);
    /** What the heat glows as while it is faint. */
    private static final Color EMBER = new Color(0x7A2A10);
    /** Everything along the crack is in points of its line, where it begins outside the collar, and how far its tip tapers. */
    private static final double BEGINS = 1.3;
    private static final double TIP = 2;
    /** How near a further lane it breaks off. */
    private static final double BREAKS = 0.75;
    /** Everything across it is in cells: how far it keeps off the lane's signs, half its width, and how far it wanders aside. */
    private static final double KEEPS_OFF = 0.03;
    private static final double LEAST = 0.02;
    private static final double MORE = 0.13;
    private static final double WANDERS = 0.2;
    /** Every so many joints a crack runs off it, no nearer its end or a break than this many points. */
    private static final int SPLITS_EVERY = 4;
    private static final double SPLIT_ROOM = 1.2;

    private ColossusHeatArt() {
    }

    /** A place on the crack: how far along its line, how far aside of the lane, and half its width there. */
    private record Joint(double along, double aside, double half) {
    }

    static void paint(Graphics2D g2, ColossusHeatDraw heat, int scale) {
        if (heat.reach() < 1 || heat.heat() < 1) {
            // It differs in every paint: asking for its picture would cost as much as painting it.
            paintCrack(g2, heat, scale);
        } else {
            StillPictures.paint(g2, heat, () -> around(heat.line(), scale), g -> paintCrack(g, heat, scale));
        }
        double lit = Easing.inOut(0.85, 1, heat.reach());
        if (lit > 0) {
            Vec2 exit = heat.line().getLast();
            Glows.paint(g2, exit.x(), exit.y(), heat.glow() / 2, LOOK.light(false), 0.7 * heat.heat() * lit);
        }
    }

    private static Rectangle2D around(List<Vec2> line, double by) {
        Path2D.Double lane = AuraShapes.path();
        lane.moveTo(line.getFirst().x(), line.getFirst().y());
        for (Vec2 point : line) {
            lane.lineTo(point.x(), point.y());
        }
        Rectangle2D box = lane.getBounds2D();
        return new Rectangle2D.Double(box.getX() - by, box.getY() - by, box.getWidth() + 2 * by, box.getHeight() + 2 * by);
    }

    private static void paintCrack(Graphics2D g2, ColossusHeatDraw heat, double cell) {
        int last = heat.line().size() - 1;
        double front = BEGINS + heat.reach() * (last - BEGINS);
        List<Joint> joints = joints(heat, last, front);
        int n = joints.size();
        if (n < 2) {
            return;
        }
        double[][] line = new double[n][];
        double[] molten = new double[n];
        double[] white = new double[n];
        Path2D.Double metal = AuraShapes.path();
        for (int k = 0; k < n; k++) {
            Joint joint = joints.get(k);
            double closes = Math.clamp((front - joint.along()) / TIP, 0, 1);
            line[k] = beside(heat.line(), joint.along(), joint.aside() * cell);
            molten[k] = joint.half() * cell * closes;
            white[k] = molten[k] * heat.heat() * 0.55 * Math.clamp((joint.half() - LEAST) / (0.35 * MORE), 0, 1);
            double splits = Math.clamp((front - joint.along() - TIP) / TIP, 0, 1);
            if (k % SPLITS_EVERY == 2 && splits > 0 && !isBroken(heat, joint.along() + SPLIT_ROOM) && joint.along() < last - SPLIT_ROOM) {
                split(metal, heat.line(), joint, k, splits, cell);
            }
        }
        metal.append(BossShapes.band(line, molten), false);
        double shows = Math.min(1, 3 * heat.heat());
        AuraShapes.fill(g2, BeingPainter.mix(EMBER, LOOK.light(false), heat.heat()), shows, metal);
        AuraShapes.fill(g2, LOOK.light(true), shows, BossShapes.band(line, white));
    }

    /** The crack's joints as far as {@code front}, unevenly apart, each on the other side of its run from the one before. */
    private static List<Joint> joints(ColossusHeatDraw heat, int last, double front) {
        List<Joint> joints = new ArrayList<>();
        Joint before = new Joint(BEGINS, aside(0, 0), 0);
        joints.add(before);
        for (int k = 1; before.along() < front; k++) {
            double along = Math.min(last, before.along() + 0.45 + 0.75 * Noise.of(k, 1));
            for (double broken : heat.broken()) {
                if (before.along() < broken - BREAKS && along > broken - BREAKS) {
                    along = broken - BREAKS;
                } else if (before.along() == broken - BREAKS) {
                    along = broken + BREAKS;
                }
            }
            double wide = Noise.of(k, 2);
            double half = isBroken(heat, along) ? 0 : (LEAST + MORE * wide * wide) * (1 - 0.45 * along / last);
            Joint next = new Joint(along, aside(k, half), half);
            if (along >= front) {
                double part = (front - before.along()) / (along - before.along());
                joints.add(new Joint(front, before.aside() + (next.aside() - before.aside()) * part, 0));
                break;
            }
            joints.add(next);
            before = next;
        }
        return joints;
    }

    private static boolean isBroken(ColossusHeatDraw heat, double along) {
        for (double broken : heat.broken()) {
            if (Math.abs(along - broken) <= BREAKS) {
                return true;
            }
        }
        return false;
    }

    /** How far aside of the lane joint {@code k} is, the whole of its width clear of the lane's signs. */
    private static double aside(int k, double half) {
        double swings = k % 2 == 0 ? 0.35 * Noise.of(k, 3) : 0.55 + 0.45 * Noise.of(k, 3);
        return ColossusBossDraw.SIGNS_CELLS + KEEPS_OFF + half + WANDERS * swings;
    }

    /** A crack that runs off the outer side of {@code joint}, bent once and closing to a point. */
    private static void split(Path2D metal, List<Vec2> lane, Joint joint, int k, double splits, double cell) {
        double runs = (0.4 + 0.45 * Noise.of(k, 6)) * splits;
        double leans = 0.35 + 0.5 * Noise.of(k, 7);
        double[][] line = {beside(lane, joint.along(), joint.aside() * cell), beside(lane, joint.along() + 0.9 * runs, (joint.aside() + leans * runs) * cell),
            beside(lane, joint.along() + 2.1 * runs, (joint.aside() + (leans + 0.12) * runs) * cell)};
        double half = Math.max(0.045, 0.6 * joint.half()) * cell;
        metal.append(BossShapes.band(line, new double[] {half, half * 0.55, 0}), false);
    }

    /** The place {@code aside} pixels off the lane, {@code along} points down it. */
    private static double[] beside(List<Vec2> lane, double along, double aside) {
        int last = lane.size() - 1;
        int from = (int) Math.clamp(along, 0, last - 1);
        Vec2 a = lane.get(from);
        Vec2 b = lane.get(from + 1);
        double part = along - from;
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double length = Math.max(1e-6, Math.hypot(dx, dy));
        return new double[] {a.x() + dx * part + dy / length * aside, a.y() + dy * part - dx / length * aside};
    }
}
