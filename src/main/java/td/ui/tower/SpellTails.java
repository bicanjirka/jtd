package td.ui.tower;

import td.ui.paint.BoltShapes;
import td.ui.render.EffectLook;
import td.ui.render.FlightTrail;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * What a spell leaves along its way, in cells round its head, closing to a point: a ball of lightning a jagged bolt that stays
 * where it struck, the Hexer's orb and its curses one winding ribbon of smoke.
 */
final class SpellTails {

    /** The jags of a bolt lie this much of a whole tail apart, and swing this many head radii aside. */
    private static final double JAG_GAP = 0.13;
    private static final double JAG_SWING = 1.15;
    /** How fast the smoke winds along the way, and how far aside of it, in head radii. */
    private static final double WINDS = 8;
    private static final double ASIDE = 0.8;
    /** The light along the smoke: its share of the smoke's length, and how far toward its lit side it lies, in head radii. */
    private static final double LIGHT_SHARE = 0.72;
    private static final double LIGHT_OFF = 0.16;

    private SpellTails() {
    }

    /** The bolt behind a ball of lightning {@code r} large, {@code unit} pixels to a cell. */
    static void bolt(BlastPen pen, FlightTrail trail, double unit, double r) {
        TrailShape way = new TrailShape(trail, unit, 0);
        if (!way.shows()) {
            return;
        }
        List<double[]> laid = new ArrayList<>();
        laid.add(way.at(way.ageOf(1), 0).xy());
        way.each(JAG_GAP, (k, age, t) -> {
            double aside = (k % 2 == 0 ? 1 : -1) * (0.45 + 0.55 * way.chance(k)) * JAG_SWING * r * Math.min(1, t * 5) * (1 - t);
            laid.add(way.at(age, aside).xy());
        });
        laid.add(new double[] {0, 0});
        double[][] joints = laid.toArray(new double[0][]);
        pen.fill(BoltShapes.band(joints, t -> r * 0.5 * t), EffectLook.STORM_BLAST, 1);
        pen.fill(BoltShapes.band(joints, t -> r * 0.24 * Math.max(0, 1.3 * t - 0.3)), EffectLook.STORM_LIT, 1);
    }

    /** The smoke behind a head {@code r} large, {@code full} heads broad where it leaves it, in {@code deep} with {@code light} along it. */
    static void smoke(BlastPen pen, FlightTrail trail, double unit, double r, double full, Color deep, Color light) {
        TrailShape way = new TrailShape(trail, unit, 0);
        if (!way.shows()) {
            return;
        }
        pen.fill(way.strand(1, t -> r * full * Math.pow(1 - t, 1.15), t -> winding(way, r, t)), deep, 1);
        pen.fill(way.strand(LIGHT_SHARE, t -> r * full * 0.36 * Math.pow(1 - t, 1.15),
                t -> winding(way, r, t * LIGHT_SHARE) + r * LIGHT_OFF * (1 - t)), light, 1);
    }

    private static double winding(TrailShape way, double r, double t) {
        return r * ASIDE * Math.min(1, t * 1.6) * Math.sin(way.laidAt(t) * WINDS);
    }
}
