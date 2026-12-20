package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;

/**
 * A Sniper's tripod and the rifle on it, cut in flat faces, and the measures both are built on, in cells: how high its
 * footing stands, how thick Tier IV makes its masses, how much the tier grows it, how high the rifle rides, how far its
 * nose hangs. The rifle lies along {@code +x} and is measured along it, across it and up from its middle, before its
 * tier grows it. Each tier changes one part: a longer barrel, hard steel at its muzzle, a longer breech with a bigger
 * bolt, a second scope.
 */
record RifleCut(int tier, double z, double k, double g, double h, double hang, boolean longBarrel, boolean heavy) {

    static final Color GREEN = TowerLooks.color(TowerLook.SNIPER);
    static final Color STEEL = MortarWorks.STEEL;
    private static final Color GUN = MortarWorks.GUN;
    private static final Color GUN_DARK = new Color(0x353a47);
    /** Dark enough to stand out from the pale slab it hangs over. */
    private static final Color BOX = BeingPainter.mix(GREEN, Color.BLACK, 0.64);
    /** The stock is darker than the receiver, so the eye goes to the end that fires. */
    private static final Color STOCK_GREEN = BeingPainter.mix(GREEN, Color.BLACK, 0.22);
    private static final Color GLASS = new Color(0x1b2430);

    private static final int HARD_MUZZLE = 2;
    private static final int LONG_BREECH = 3;
    private static final int SECOND_SCOPE = 4;

    /** It stands on this many legs, the first toward the viewer's right. */
    private static final int FEET = 3;
    private static final double FEET_OUT = 0.29;
    private static final double GREAT_FEET = 1.12;

    /** How far the nose of a rifle asleep hangs, in radians. */
    private static final double ASLEEP = 0.28;

    /** Where the receiver starts, narrows and ends in the barrel, along the rifle, and in how many lengths it is laid. */
    private static final double RECEIVER = -0.12;
    private static final double NOSE = 0.12;
    private static final double SHOULDER = 0.24;
    private static final int RECEIVER_LENGTHS = 4;
    private static final double BREECH = 0.13;
    /** The stock runs back this far, its pad from {@code BUTT} on; it narrows from there to {@code NECK} behind the breech. */
    private static final double STOCK = 0.27;
    private static final double BUTT = 0.235;
    private static final double NECK = 0.1;
    private static final double BUTT_WIDE = 0.078;
    private static final double NECK_WIDE = 0.064;
    private static final double SHORT = 0.54;
    private static final double LONG = 0.72;
    private static final double SLIM = 0.05;
    private static final double THICK = 0.082;
    private static final double BRAKE = 0.1;

    /** Where along the barrel a ribbon is tied, and how wide its tail is. */
    private static final double KNOT = 0.46;
    private static final double TAIL = 0.062;

    private static final double SCOPE_FROM = -0.08;
    private static final double SCOPE_TO = 0.16;
    private static final double SCOPE_UP = 0.16;
    private static final double SCOPE_WIDE = 0.042;
    private static final double SECOND_FROM = 0;
    private static final double SECOND_TO = 0.27;
    /** Where along the rifle the bracket is that holds it. */
    private static final double SECOND_MOUNT = 0.11;
    private static final double SECOND_ACROSS = 0.18;
    private static final double SECOND_UP = 0.12;
    private static final double SECOND_WIDE = 0.038;
    /** A scope's ends are this much wider than its tube, and the glass in them this share of them. */
    private static final double BELL = 1.4;
    private static final double EYEPIECE = 1.2;
    private static final double GLASS_WIDE = 0.78;

    static RifleCut of(int tier, WorkPose.Stance stance, boolean longBarrel, boolean heavy) {
        double g = 1 + 0.06 * Math.min(tier, WorkPose.TIERS - 2);
        double z = WorkFooting.top(tier);
        return new RifleCut(tier, z, WorkFooting.thick(tier), g, z + 0.3 * g,
                stance == WorkPose.Stance.ASLEEP ? ASLEEP : 0, longBarrel || tier > 0, heavy);
    }

    static RifleCut of(WorkPose pose) {
        return of(pose.tier(), pose.stance(), pose.has(TowerCue.LONG_BARREL), pose.has(TowerCue.HEAVY_BARREL));
    }

    /** How far out its muzzle is. */
    private double tip() {
        return this.longBarrel ? LONG : SHORT;
    }

    /** Where its stock ends in the breech. */
    private double breech() {
        return this.tier >= LONG_BREECH ? RECEIVER - BREECH : RECEIVER;
    }

    private double barrel() {
        return this.heavy ? THICK : SLIM;
    }

    /** How wide {@code r} is at its tier. */
    double wide(double r) {
        return r * this.g * this.k;
    }

    /** The point {@code along} it, {@code across} it to its right and {@code up} from its middle. */
    BeingPoint at(double along, double across, double up) {
        double x = along * this.g;
        double rise = wide(up);
        double cos = Math.cos(this.hang);
        double sin = Math.sin(this.hang);
        return new BeingPoint(x * cos + rise * sin, wide(across), this.h - x * sin + rise * cos);
    }

    WorkAnchors anchors() {
        BeingPoint muzzle = at(tip(), 0, 0);
        return WorkAnchors.topped(at(0, 0, SCOPE_UP + SCOPE_WIDE).z())
                .withMuzzle(muzzle.x(), muzzle.z(), this.h)
                .withRecoil(0.08 * this.g);
    }

    /** The tripod on its footing: three square legs on pads, and the mount the rifle turns on. */
    Being stand() {
        BeingSketch b = new BeingSketch();
        WorkFooting.lay(b, this.tier, GREEN, GREEN);
        double out = feetOut();
        for (int i = 0; i < FEET; i++) {
            double a = Math.toRadians(30 + 360.0 / FEET * i);
            double x = Math.cos(a);
            double y = Math.sin(a);
            WorkCut.bar(b, new BeingPoint(0.05 * x, 0.05 * y, this.h - 0.07), 0.062 * this.k,
                    new BeingPoint(out * x, out * y, this.z + 0.03), 0.05 * this.k, 4, GUN_DARK);
            WorkCut.post(b, out * x, out * y, this.z, 0.07 * this.k, this.z + 0.04, 0.06 * this.k, WorkCut.SMALL_SIDES,
                    GUN_DARK);
        }
        WorkCut.post(b, 0, 0, this.h - 0.14, wide(0.1), this.h - 0.05, wide(0.13), WorkCut.GREAT_SIDES, GUN_DARK);
        return WorkFooting.finished(b);
    }

    /** The rifle, laid from its stock to its muzzle, its scopes over it. */
    Being rifle() {
        BeingSketch b = new BeingSketch();
        double from = breech();
        length(b, from - BUTT, from - STOCK, BUTT_WIDE + 0.008, 4, GUN_DARK);
        taper(b, from - BUTT, BUTT_WIDE, from - NECK, NECK_WIDE, STOCK_GREEN);
        length(b, from - NECK, from, 0.06, 4, STOCK_GREEN);
        if (from < RECEIVER) {
            length(b, RECEIVER, from, 0.128, 4, GUN);
        }
        // In short lengths, so each lies under the length of scope above it whichever way the rifle points.
        double step = (NOSE - RECEIVER) / RECEIVER_LENGTHS;
        for (int i = 0; i < RECEIVER_LENGTHS; i++) {
            WorkCut.steadySides(b, at(NOSE - step * i, 0, 0), wide(0.155), at(NOSE - step * (i + 1), 0, 0), wide(0.155), 4,
                    GREEN);
        }
        WorkCut.end(b, at(NOSE, 0, 0), at(RECEIVER, 0, 0), wide(0.155), 4, GREEN);
        taper(b, NOSE, 0.155, SHOULDER, barrel() + 0.035, GREEN);
        bolt(b, from);
        barrel(b);
        scope(b, 0, SCOPE_UP, SCOPE_FROM, SCOPE_TO, SCOPE_WIDE, GUN_DARK);
        if (this.tier >= SECOND_SCOPE) {
            WorkCut.steadyBar(b, at(SECOND_MOUNT, 0.08, SECOND_UP - 0.02), wide(0.04),
                    at(SECOND_MOUNT, SECOND_ACROSS, SECOND_UP - 0.02), wide(0.04), 4, GUN_DARK);
            scope(b, SECOND_ACROSS, SECOND_UP, SECOND_FROM, SECOND_TO, SECOND_WIDE, GUN);
        }
        return WorkFooting.finished(b);
    }

    private void length(BeingSketch b, double from, double to, double r, int sides, Color color) {
        WorkCut.steadyBar(b, at(from, 0, 0), wide(r), at(to, 0, 0), wide(r), sides, color);
    }

    private void taper(BeingSketch b, double from, double r0, double to, double r1, Color color) {
        WorkCut.steadyBar(b, at(from, 0, 0), wide(r0), at(to, 0, 0), wide(r1), 4, color);
    }

    /** The bolt on its right, its handle bent back: at the back of the receiver, or longer out of the long breech. */
    private void bolt(BeingSketch b, double from) {
        boolean great = from < RECEIVER;
        double along = great ? from + BREECH / 2 : -0.05;
        double out = great ? 0.18 : 0.15;
        double knob = great ? 0.05 : 0.036;
        WorkCut.bar(b, at(along, 0.07, 0.03), wide(0.026), at(along - 0.03, out, 0.03), wide(0.026), 4, STEEL);
        WorkCut.bar(b, at(along - 0.03 - knob, out, 0.03), wide(knob), at(along - 0.03 + knob, out, 0.03), wide(knob), 4,
                STEEL);
    }

    /** The barrel in one length, so no seam crosses it, then a green mouth, or the steel of the hard one: two collars with a slot between. */
    private void barrel(BeingSketch b) {
        double r = barrel();
        double tip = tip();
        length(b, SHOULDER, tip - BRAKE, r, WorkCut.GREAT_SIDES, GUN);
        double mouth;
        Color tone;
        if (this.tier >= HARD_MUZZLE) {
            mouth = r + 0.04;
            tone = STEEL;
            length(b, tip - BRAKE, tip - BRAKE * 0.55, mouth, WorkCut.GREAT_SIDES, STEEL);
            length(b, tip - BRAKE * 0.55, tip - BRAKE * 0.35, r, WorkCut.GREAT_SIDES, GUN_DARK);
            length(b, tip - BRAKE * 0.35, tip, mouth, WorkCut.GREAT_SIDES, STEEL);
        } else {
            mouth = r * 1.4;
            tone = GREEN;
            length(b, tip - BRAKE, tip - BRAKE * 0.5, r, WorkCut.GREAT_SIDES, GUN);
            length(b, tip - BRAKE * 0.5, tip, mouth, WorkCut.GREAT_SIDES, GREEN);
        }
        WorkCut.cap(b, at(0, 0, 0), at(tip, 0, 0), wide(mouth), 0.002, WorkCut.GREAT_SIDES, tone);
        WorkCut.cap(b, at(0, 0, 0), at(tip, 0, 0), wide(r * 0.75), 0.006, WorkCut.GREAT_SIDES, MortarWorks.BORE);
    }

    private void scope(BeingSketch b, double across, double up, double from, double to, double r, Color color) {
        tube(b, across, up, from + 0.05, from, r * EYEPIECE, color);
        double middle = (from + to - 0.03) / 2;
        tube(b, across, up, from + 0.05, middle, r, color);
        tube(b, across, up, middle, to - 0.08, r, color);
        tube(b, across, up, to - 0.08, to, r * BELL, color);
        glass(b, across, up, from, to, r, GLASS);
    }

    private void tube(BeingSketch b, double across, double up, double from, double to, double r, Color color) {
        WorkCut.steadyBar(b, at(from, across, up), wide(r), at(to, across, up), wide(r), WorkCut.GREAT_SIDES, color);
    }

    /** The glass at both ends of a scope, of which the eye sees one. */
    private void glass(BeingSketch b, double across, double up, double from, double to, double r, Color color) {
        BeingPoint back = at(from, across, up);
        BeingPoint front = at(to, across, up);
        WorkCut.cap(b, back, front, wide(r * BELL * GLASS_WIDE), 0.004, WorkCut.GREAT_SIDES, color);
        WorkCut.cap(b, front, back, wide(r * EYEPIECE * GLASS_WIDE), 0.004, WorkCut.GREAT_SIDES, color);
    }

    /** The scope alight in {@code color}: its glass, and a band round it, which is seen whichever way it is turned. */
    Being lit(Color color) {
        BeingSketch b = new BeingSketch();
        tube(b, 0, SCOPE_UP, SCOPE_TO - 0.08, SCOPE_TO, SCOPE_WIDE * BELL * 1.02, color);
        glass(b, 0, SCOPE_UP, SCOPE_FROM, SCOPE_TO + 0.002, SCOPE_WIDE, color);
        return WorkFooting.finished(b);
    }

    /** Where the scope's light burns. */
    BeingPoint lens() {
        return at(SCOPE_TO - 0.02, 0, SCOPE_UP);
    }

    /** The Fourth Shot's box of rounds, stuck into the receiver's left. */
    Being magazine() {
        BeingSketch b = new BeingSketch();
        WorkCut.steadyBar(b, at(0.05, -0.06, 0.01), wide(0.08), at(0.07, -0.26, 0.01), wide(0.075), 4, BOX);
        WorkCut.steadyBar(b, at(0.07, -0.26, 0.01), wide(0.082), at(0.073, -0.29, 0.01), wide(0.082), 4, GUN_DARK);
        return WorkFooting.finished(b);
    }

    /** The foot of its tripod at the viewer's left. */
    BeingPoint leftFoot() {
        double a = Math.toRadians(30 + 360.0 / FEET);
        return new BeingPoint(feetOut() * Math.cos(a), feetOut() * Math.sin(a), this.z + 0.05);
    }

    private double feetOut() {
        return FEET_OUT * this.g * (this.tier == WorkPose.TIERS - 1 ? GREAT_FEET : 1);
    }

    /** {@code count} bands round the barrel, filling it from the muzzle back, so the first are clear of the scope's light. */
    Being bands(int count, Color color) {
        BeingSketch b = new BeingSketch();
        double step = (tip() - BRAKE - SHOULDER) / SniperWorks.MOST_BANDS;
        for (int i = 0; i < count; i++) {
            double from = tip() - BRAKE - step * (i + 0.75);
            length(b, from, from + step * 0.5, barrel() + 0.012, WorkCut.GREAT_SIDES, color);
        }
        return WorkFooting.finished(b);
    }

    /** {@code count} notches cut across the stock, one for each enemy executed. */
    Being notches(int count, Color color) {
        BeingSketch b = new BeingSketch();
        double step = (BUTT - NECK) / SniperWorks.MOST_NOTCHES;
        for (int i = 0; i < count; i++) {
            double back = NECK + step * (i + 0.2);
            notch(b, breech() - back, step * 0.55, NECK_WIDE + (BUTT_WIDE - NECK_WIDE) * (back - NECK) / (BUTT - NECK), color);
        }
        return WorkFooting.finished(b);
    }

    /** A notch {@code deep} along the stock, over its top and down both sides where it is {@code r} wide. */
    private void notch(BeingSketch b, double along, double deep, double r, Color color) {
        double half = (r + 0.004) / Math.sqrt(2);
        double[][] over = {{-half, -half}, {-half, half}, {half, half}, {half, -half}};
        for (int i = 0; i + 1 < over.length; i++) {
            double[] a = over[i];
            double[] c = over[i + 1];
            b.flatFacet(color, at(along - deep / 2, 0, 0), corners(new double[][] {{along, a[0], a[1]}, {along, c[0], c[1]},
                {along - deep, c[0], c[1]}, {along - deep, a[0], a[1]}}));
        }
    }

    /**
     * A ribbon tied round the middle of the barrel, where no neighbour's rifle covers it, its two tails lying back along
     * it: the long one {@code near} further out than at rest, the short one {@code far}, both {@code longer} times as long.
     */
    Being ribbon(double near, double far, double longer, Color color) {
        BeingSketch b = new BeingSketch();
        length(b, KNOT, KNOT + 0.05, barrel() + 0.016, WorkCut.GREAT_SIDES, color);
        tail(b, KNOT, 0.22 * longer, 0.1 + near, color);
        tail(b, KNOT, 0.13 * longer, 0.19 + far, color);
        return WorkFooting.finished(b);
    }

    /** One flat tail from the {@code knot}, {@code back} long and bowed out to {@code aside}, its end cut to a notch. */
    private void tail(BeingSketch b, double knot, double back, double aside, Color color) {
        double up = 0.02;
        double r = barrel();
        double middle = knot - back * 0.5;
        double end = knot - back;
        double bow = -r - aside * 0.8;
        double out = -r - aside;
        double in = TAIL;
        double over = -TAIL * 0.4;
        flat(b, color, new double[][] {{knot + 0.05, -r, up}, {knot, -r, up}, {middle, bow + in, up}, {middle, bow + over, up}});
        flat(b, color, new double[][] {{middle, bow + over, up}, {middle, bow + in, up}, {end, out + in, up},
            {end + TAIL * 0.4, out + TAIL * 0.3, up}, {end, out + over, up}});
    }

    /** A face of cloth through {@code points}, in one tone whichever way it is turned. */
    private void flat(BeingSketch b, Color color, double[][] points) {
        b.facet(color, true, 0, 0, this.z - 1, corners(points));
    }

    /** {@code points} on the rifle, each along it, across it and up. */
    private List<double[]> corners(double[][] points) {
        return Arrays.stream(points).map(p -> at(p[0], p[1], p[2])).map(p -> new double[] {p.x(), p.y(), p.z()}).toList();
    }
}
