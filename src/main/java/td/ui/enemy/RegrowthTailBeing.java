package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.List;

/**
 * A tail the Regrowth shed: it crawls torn end first, a splinter of its bone in the wound, its ringed and thorny hide
 * lashing to one side and the other behind it down to a whip of new flesh.
 */
final class RegrowthTailBeing {

    private static final Color HIDE = new Color(0xCC4410);
    private static final Color BELLY = new Color(0x7A2412);
    private static final Color STRIPE = new Color(0xFFC01E);
    private static final Color NEW = new Color(0xB4E628);
    private static final Color FLESH = new Color(0xE23A5E);
    private static final Color WOUND = new Color(0x3A0E16);
    private static final Color BONE = new Color(0xFFF1D2);
    private static final int JOINTS = 11;
    /** Its last joints are new flesh, and no thorns grow from the one before them on. */
    private static final int WHIP = 3;
    private static final double ROOT = 1.6;
    private static final double LENGTH = 4.6;
    private static final double THICK = 0.7;
    private static final int FLAPS = 7;

    private final double[] x = new double[JOINTS + 1];
    private final double[] y = new double[JOINTS + 1];
    private final double[] z = new double[JOINTS + 1];
    private final double[] wide = new double[JOINTS + 1];
    private final BeingSketch sketch = new BeingSketch();

    private RegrowthTailBeing(double gait) {
        double sway = Math.sin(EnemyEffects.TAU * gait);
        double ripple = Math.cos(EnemyEffects.TAU * gait);
        this.x[0] = ROOT;
        for (int i = 0; i <= JOINTS; i++) {
            double t = (double) i / JOINTS;
            this.wide[i] = THICK * Math.pow(1 - t, 0.95) + 0.03;
            this.z[i] = 0.1 + t * t;
            if (i > 0) {
                double way = Math.PI - 0.15 * sway + (0.6 + 3.5 * sway) * Math.pow(t, 1.3) + 1.1 * ripple * Math.sin(5 * t);
                this.x[i] = this.x[i - 1] + Math.cos(way) * LENGTH / JOINTS;
                this.y[i] = this.y[i - 1] + Math.sin(way) * LENGTH / JOINTS;
            }
        }
    }

    static Being drawn(BeingPose pose) {
        return new RegrowthTailBeing(pose.gait()).drawn(pose.death());
    }

    private Being drawn(double gone) {
        for (int i = 0; i < JOINTS; i++) {
            this.ring(i);
        }
        this.wound();
        return this.sketch.bones(this.bones().done()).shadow(0.9).sinking(gone);
    }

    /** From joint {@code i} to the next: its belly, its hide either side of its ridge, a thorn a side and a piece of the stripe. */
    private void ring(int i) {
        boolean whip = i >= JOINTS - WHIP;
        boolean thorny = i % 2 == 0;
        Color skin = whip ? NEW : thorny ? HIDE : BeingPainter.mix(HIDE, BELLY, 0.6);
        for (int side = -1; side <= 1; side += 2) {
            Color tone = side < 0 ? skin : BeingPainter.mix(skin, BELLY, 0.35);
            this.flat(BELLY, this.at(i, side * 0.75, -0.2), this.at(i + 1, side * 0.75, -0.2), this.at(i + 1, side, 0.3), this.at(i, side, 0.3));
            this.flat(tone, this.at(i, side, 0.3), this.at(i + 1, side, 0.3), this.at(i + 1, 0, 1), this.at(i, 0, 1));
            if (thorny && i < JOINTS - WHIP - 1) {
                this.flat(side < 0 ? HIDE : BELLY, this.at(i, side * 0.9, 0.35), this.at(i + 1, side * 0.9, 0.35), this.at(i + 1, side * 1.75, 0.4));
            }
        }
        if (thorny && !whip) {
            this.flat(STRIPE, this.at(i, 0, 1.3), this.at(i + 1, 0.45, 1.25), this.at(i + 1, 0, 1.4), this.at(i + 1, -0.45, 1.25));
        }
    }

    /** Its torn end: flaps of hide hanging off round raw flesh, and the bone sticking out of it. */
    private void wound() {
        double middle = this.z[0] + THICK * 0.4;
        double[] inside = {ROOT, 0, middle};
        for (int i = 0; i < FLAPS; i++) {
            double[] from = rim(i, 1, 0);
            double[] to = rim(i + 1, 1, 0);
            List<double[]> flap = List.of(from, to, rim(i + 0.5, i % 2 == 0 ? 1.5 : 1.2, 0.5));
            this.sketch.facet(i % 2 == 0 ? HIDE : BELLY, false, ROOT - 9, 0, middle, flap);
            this.sketch.facet(BeingPainter.mix(FLESH, WOUND, 0.3), false, ROOT + 9, 0, middle, flap);
            this.sketch.facet(WOUND, false, ROOT - 9, 0, middle, List.of(from, to, inside));
        }
        this.sketch.lamp(ROOT + 0.12, 0, middle + 0.06, 0.44, FLESH).limb(ROOT, 0, middle + 0.06, 0.15, ROOT + 0.5, 0, middle + 0.16, 0.2, BONE);
    }

    /** On its torn rim, {@code flap} of them round, {@code out} of its thickness from the middle and {@code ahead} of it. */
    private static double[] rim(double flap, double out, double ahead) {
        double angle = flap * EnemyEffects.TAU / FLAPS;
        double up = Math.sin(angle) * THICK * out;
        return new double[] {ROOT + ahead - up * 0.15, Math.cos(angle) * THICK * out, 0.1 + THICK * 0.4 + up};
    }

    /** A bone for every joint down to nothing, each with a thorn to either side. */
    private BoneSketch bones() {
        double[] spine = new double[this.x.length * 3];
        BoneSketch bones = new BoneSketch().bone(0.2, ROOT + 0.5, 0, 0.5, ROOT, 0, 0.5);
        for (int i = 0; i <= JOINTS; i++) {
            System.arraycopy(this.at(i, 0, 0.5), 0, spine, i * 3, 3);
            if (i < JOINTS - 1) {
                double[] left = this.at(i, -0.85, 0.4);
                double[] right = this.at(i, 0.85, 0.4);
                bones.shaft(0.12, 0.12, left[0], left[1], left[2], right[0], right[1], right[2]);
            }
        }
        return bones.shaft(0.2, 0.08, spine);
    }

    /** At joint {@code i}, {@code out} of its width aside and {@code up} of it above its foot. */
    private double[] at(int i, double out, double up) {
        int before = Math.max(0, i - 1);
        int after = Math.min(JOINTS, i + 1);
        double dx = this.x[after] - this.x[before];
        double dy = this.y[after] - this.y[before];
        double aside = this.wide[i] * out / Math.hypot(dx, dy);
        return new double[] {this.x[i] - dy * aside, this.y[i] + dx * aside, this.z[i] + this.wide[i] * up};
    }

    /** A flat piece through {@code corners}, seen from above. */
    private void flat(Color color, double[]... corners) {
        this.sketch.facet(color, false, corners[0][0], corners[0][1], -9, List.of(corners));
    }
}
