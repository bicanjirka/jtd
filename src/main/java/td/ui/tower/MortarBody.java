package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.LoadedShell;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.awt.Color;
import java.util.List;

/**
 * The standing parts of a Mortar's work: the hip on three braced legs, the pump at its right front, two of them once it
 * loads faster, and at its left front the crate its shells come out of, every kind it was bought standing in it. With
 * Quick Load a tall case beside the barrel takes the crate's place, its shells lying one over another.
 */
final class MortarBody {

    /** It stands on this many legs. */
    static final int FEET = 3;
    /** How far a full squat lowers the hip, in cells. */
    static final double HIP_DROP = 0.14;
    /** The tier whose faster loading gives it a second pump. */
    private static final int SECOND_PUMP = 3;

    private static final Color GUN = MortarWorks.GUN;
    private static final Color GUN_DARK = new Color(0x353a47);
    private static final Color HIP = new Color(0x6a5a50);
    private static final Color MORTAR = TowerLooks.color(TowerLook.MORTAR);
    private static final Color CRATE_INSIDE = new Color(0x3a2e29);

    private static final double CRATE_X = -0.14;
    private static final double CRATE_Y = 0.27;
    private static final double CRATE_HIGH = 0.07;
    private static final double CRATE_DEEP = 0.075;
    private static final double CRATE_WALL = 0.02;
    /** How far apart the shells in the crate stand, and how far under its lip. */
    private static final double SHELL_APART = 0.11;
    private static final double SHELL_SUNK = 0.015;

    private static final double CASE_X = -0.31;
    private static final double CASE_Y = 0.12;
    private static final double CASE_WIDE = 0.12;
    private static final double CASE_DEEP = 0.1;
    /** How high the case's lip stands over the hip. */
    private static final double CASE_TOP = 0.5;
    private static final int CASE_ROWS = 4;
    /** How far nearer the eye the shells in the case are sorted than its front, so it never covers them. */
    private static final double CASE_AHEAD = 0.4;

    /** Where along its half length a lying shell's nose starts. */
    private static final double NOSE_FROM = 0.55;

    private MortarBody() {
    }

    /** The footing, the legs, the hip, the pump and the crate, squatting and cocked as {@code pose}'s step keeps them. */
    static Being standing(WorkPose pose, MortarStrider s) {
        BeingSketch b = new BeingSketch();
        WorkFooting.lay(b, pose.tier(), MORTAR, MORTAR);
        double squat = MortarPump.squatOf(pose.step());
        double hip = s.hip() - HIP_DROP * squat;
        double k = s.k();
        double out = s.feet(pose.great(), squat);
        for (int i = 0; i < FEET; i++) {
            double x = Math.cos(bearing(i));
            double y = Math.sin(bearing(i));
            WorkCut.bar(b, new BeingPoint(0.08 * x, 0.08 * y, hip + 0.02), 0.06 * k,
                    new BeingPoint(out * x, out * y, s.z() + 0.05), 0.05 * k, 4, GUN);
            WorkCut.post(b, out * x, out * y, s.z(), 0.075 * k, s.z() + 0.05, 0.065 * k, WorkCut.SMALL_SIDES, GUN_DARK);
        }
        double wide = s.grown() * k;
        WorkCut.post(b, 0, 0, hip - 0.1, 0.17 * wide, hip + 0.05, 0.215 * wide, WorkCut.GREAT_SIDES, HIP);
        WorkCut.post(b, 0, 0, hip + 0.05, 0.215 * wide, hip + 0.12, 0.16 * wide, WorkCut.GREAT_SIDES, HIP);
        pump(b, pose, s);
        if (!pose.has(TowerCue.QUICK_LOAD)) {
            crate(b, bought(pose.stock()), s);
        }
        return WorkFooting.finished(b);
    }

    private static void pump(BeingSketch b, WorkPose pose, MortarStrider s) {
        double k = s.k();
        double cocked = MortarPump.cockedOf(pose.step());
        if (pose.tier() >= SECOND_PUMP) {
            plunger(b, 0.31 * k, 0.02 * k, s.z(), 0.065 * k, 0.17, cocked);
            plunger(b, 0.17 * k, 0.26 * k, s.z(), 0.065 * k, 0.17, cocked);
        } else {
            plunger(b, 0.22 * k, 0.18 * k, s.z(), 0.06 * k, 0.12, cocked);
        }
    }

    /** A brass cylinder and the plunger in it, pushed down as it cocks. */
    private static void plunger(BeingSketch b, double x, double y, double z, double r, double high, double cocked) {
        double head = z + high + 0.03 + 0.2 * (1 - cocked);
        WorkCut.post(b, x, y, z, r, z + high, r * 0.94, WorkCut.SMALL_SIDES, WorkFooting.BRASS);
        WorkCut.post(b, x, y, z + high, r * 0.4, head, r * 0.4, 4, GUN_DARK);
        WorkCut.post(b, x, y, head, r * 0.95, head + 0.045, r * 0.85, WorkCut.SMALL_SIDES, GUN);
    }

    /**
     * An open crate at its feet, a shell of every kind it was bought standing in it nose up, and beside them the empty
     * place its Normals and Heavies come out of.
     */
    private static void crate(BeingSketch b, List<LoadedShell> kinds, MortarStrider s) {
        double half = 0.08 + SHELL_APART / 2 * kinds.size();
        double top = s.z() + CRATE_HIGH;
        WorkCut.box(b, CRATE_X, CRATE_Y, s.z(), top, half, CRATE_DEEP, WorkMaterials.WOOD);
        inside(b, CRATE_X, CRATE_Y, top, half - CRATE_WALL, CRATE_DEEP - CRATE_WALL, CRATE_INSIDE);
        for (int i = 0; i < kinds.size(); i++) {
            BeingPoint foot = inCrate(i, kinds.size(), s);
            MortarShells.standing(b, kinds.get(i), foot.x(), foot.y(), foot.z(), MortarShells.WIDE, MortarShells.WHOLE);
        }
    }

    /** The dark inside of an open box, level with its lip. */
    private static void inside(BeingSketch b, double x, double y, double z, double halfX, double halfY, Color dark) {
        double over = z + 0.002;
        b.facet(dark, true, x, y, z - 1, List.of(new double[] {x - halfX, y - halfY, over},
                new double[] {x + halfX, y - halfY, over}, new double[] {x + halfX, y + halfY, over},
                new double[] {x - halfX, y + halfY, over}));
    }

    /** Quick Load's case: a shell of every kind it was bought on top, plain ones under them, and a chute to the breech. */
    static Being shellCase(WorkPose pose, MortarStrider s) {
        BeingSketch f = new BeingSketch();
        double x = CASE_X * s.k();
        double half = CASE_WIDE * s.k();
        double low = s.z();
        double high = s.hip() + CASE_TOP;
        double front = CASE_Y + CASE_DEEP;
        WorkCut.box(f, x, CASE_Y, low, high, half, CASE_DEEP, WorkFooting.BRASS);
        inside(f, x, CASE_Y + CASE_DEEP * 0.1, high + 0.01, half * 0.72, CASE_DEEP * 0.36, GUN_DARK);
        double in = half * 0.82;
        f.facet(GUN_DARK, true, x, CASE_Y, low, List.of(new double[] {x - in, front + 0.001, low + 0.06},
                new double[] {x + in, front + 0.001, low + 0.06}, new double[] {x + in, front + 0.001, high - 0.04},
                new double[] {x - in, front + 0.001, high - 0.04}));
        List<LoadedShell> kinds = bought(pose.stock());
        double step = (high - low - 0.1) / CASE_ROWS;
        for (int i = 0; i < CASE_ROWS; i++) {
            lying(f, x, front, high - 0.04 - step * (i + 0.5), half * 0.56, step * 0.42 * BeingPainter.LIFT,
                    MortarShells.colourOf(i < kinds.size() ? kinds.get(i) : LoadedShell.NORMAL));
        }
        WorkCut.bar(f, new BeingPoint(x + half * 0.6, CASE_Y - 0.02, high - 0.08), 0.05,
                new BeingPoint(-0.06, 0.04, s.hip() + 0.2), 0.04, 4, GUN);
        return WorkFooting.finished(f);
    }

    /** A shell lying across at ({@code x, y, z}), {@code half} long each way and {@code r} wide: its shade and its lit side. */
    private static void lying(BeingSketch f, double x, double y, double z, double half, double r, Color kind) {
        Color shade = BeingPainter.mix(kind, Color.BLACK, 0.35);
        double near = y + CASE_AHEAD;
        double up = z + CASE_AHEAD / BeingPainter.LIFT;
        f.flow(x - half, near, up, r, x + half * NOSE_FROM, near, up, r, shade);
        f.flow(x + half * NOSE_FROM, near, up, r * 0.8, x + half * 1.45, near, up, r * 0.2, shade);
        near += 0.1;
        up += 0.1 / BeingPainter.LIFT + 0.022;
        f.flow(x - half, near, up, r * 0.6, x + half * NOSE_FROM, near, up, r * 0.6, kind);
        f.flow(x + half * NOSE_FROM, near, up, r * 0.5, x + half * 1.35, near, up, r * 0.12, kind);
    }

    /** The kinds of {@code stock} a Mortar has to be bought. */
    private static List<LoadedShell> bought(List<LoadedShell> stock) {
        return stock.stream().filter(kind -> kind != LoadedShell.NORMAL && kind != LoadedShell.HEAVY).toList();
    }

    /** The bearing foot {@code i} stands out on, in radians: east is 0. */
    static double bearing(int i) {
        return Math.toRadians(30 + 120.0 * i);
    }

    /** Foot {@code i} of a Mortar of {@code tier} standing, in cells round its ground centre. */
    static BeingPoint footAt(int tier, int i) {
        MortarStrider s = MortarStrider.of(tier, false);
        double out = s.feet(tier == WorkPose.TIERS - 1, 0);
        return new BeingPoint(out * Math.cos(bearing(i)), out * Math.sin(bearing(i)), s.z());
    }

    /**
     * Where a shell is taken from to be loaded, in cells round the tower's ground centre, and whether it stands there in
     * full already rather than rising out of an opening.
     */
    record Store(BeingPoint at, boolean standing) {
    }

    /** Where a Mortar of {@code tier} in {@code pose} takes a shell of {@code kind} from. */
    static Store storeOf(int tier, TowerPose pose, LoadedShell kind) {
        MortarStrider s = MortarStrider.of(tier, false);
        if (pose.has(TowerCue.QUICK_LOAD)) {
            return new Store(new BeingPoint(CASE_X * s.k(), CASE_Y, s.hip() + CASE_TOP), false);
        }
        List<LoadedShell> kinds = bought(pose.stock());
        int place = kinds.indexOf(kind);
        return place < 0 ? new Store(inCrate(kinds.size(), kinds.size(), s), false)
                : new Store(inCrate(place, kinds.size(), s), true);
    }

    /** The foot of the shell at {@code place} in the crate of one that was bought {@code kinds}; past the last is the empty place. */
    private static BeingPoint inCrate(int place, int kinds, MortarStrider s) {
        return new BeingPoint(CRATE_X + SHELL_APART * (place - kinds / 2.0), CRATE_Y, s.z() + CRATE_HIGH - SHELL_SUNK);
    }
}
