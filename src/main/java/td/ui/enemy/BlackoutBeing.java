package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/**
 * A lighthouse that walks on four legs, its own lantern room dark. Its arms and the
 * lanterns they hold are painted live over it; as it dies only its legs are left of it.
 */
final class BlackoutBeing {

    private static final Color PALE = new Color(134, 127, 176);
    private static final Color IRON = new Color(70, 66, 104);
    private static final Color DARK = new Color(46, 42, 70);
    private static final Color LIT = new Color(164, 156, 206);
    private static final Color GLASS = new Color(24, 20, 36);
    private static final Color EYE = new Color(206, 172, 255);
    private static final int LEGS = 4;
    private static final int SIDES = 8;
    private static final int LEG_SIDES = 6;
    private static final double HIP = 1.9;
    /** Where the tower stands on its legs, and its gallery is. */
    private static final double FOOT = HIP + 0.4;
    private static final double GALLERY = 8.8;
    private static final int BANDS = 5;
    private static final double TURN = 2 * Math.PI / LEGS;

    private BlackoutBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.BLACKOUT, BlackoutBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        for (int i = 0; i < LEGS; i++) {
            leg(b, bones, i, pose.gait());
        }
        b.crag(0, 0, HIP - 0.5, 0.7, HIP, 1.2, SIDES, DARK).crag(0, 0, HIP, 1.2, HIP + 0.4, 1.1, SIDES, LIT);
        if (pose.death() <= 0) {
            tower(b, 0.05 * pose.step());
        }
        spine(bones, 0.05 * pose.step());
        return b.bones(bones.done()).shadow(1.9).sinking(pose.death());
    }

    /** One of its legs: out to a knee as high as its hip, then straight down to a broad foot. */
    private static void leg(BeingSketch b, BoneSketch bones, int index, double gait) {
        double at = (index + 0.5) * TURN;
        double stride = 2 * Math.PI * (gait + index % 2 * 0.5);
        double swing = 0.3 * Math.sin(stride);
        double up = 0.35 * Math.max(0, Math.cos(stride));
        double kneeX = Math.cos(at) * 1.6 + swing * 0.5;
        double kneeY = Math.sin(at) * 1.6;
        double kneeZ = HIP + 0.1 + up * 0.5;
        double footX = Math.cos(at) * 1.95 + swing;
        double footY = Math.sin(at) * 1.95;
        double hipX = Math.cos(at) * 0.8;
        double hipY = Math.sin(at) * 0.8;
        b.cut(hipX, hipY, HIP - 0.1, 0.4, kneeX, kneeY, kneeZ, 0.32, LEG_SIDES, IRON)
                .cut(kneeX, kneeY, kneeZ, 0.36, footX, footY, 0.35 + up, 0.22, LEG_SIDES, IRON)
                .crag(kneeX, kneeY, kneeZ - 0.38, 0.24, kneeZ + 0.1, 0.45, LEG_SIDES, PALE)
                .crag(kneeX, kneeY, kneeZ + 0.1, 0.45, kneeZ + 0.4, 0.24, LEG_SIDES, PALE)
                .crag(footX, footY, up, 0.5, up + 0.4, 0.3, 6, PALE);
        bones.bone(0.22, hipX, hipY, HIP, kneeX, kneeY, kneeZ).shaft(0.2, 0.12, kneeX, kneeY, kneeZ, footX, footY, 0.1 + up)
                .hand(footX, footY, 0.1 + up, 0.4, at);
    }

    private static void tower(BeingSketch b, double sway) {
        for (int i = 0; i < BANDS; i++) {
            double from = FOOT + (GALLERY - FOOT) * i / BANDS;
            double to = FOOT + (GALLERY - FOOT) * (i + 1) / BANDS;
            b.crag(0, sway * from / BlackoutPoses.TOP, from, wideAt(from), to, wideAt(to), SIDES, i % 2 == 0 ? DARK : PALE);
        }
        b.crag(0, sway, GALLERY - 0.25, 0.6, GALLERY, 0.92, SIDES, DARK).crag(0, sway, GALLERY, 0.92, GALLERY + 0.2, 0.92, SIDES, LIT);
        b.crag(0, sway, GALLERY + 0.2, 0.5, BlackoutPoses.TOP - 1.2, 0.5, SIDES, GLASS)
                .mark(EYE, 0.2, new double[] {1, 0, 0.1}, 0.44, sway - 0.32, GALLERY + 0.75, 0.5, sway, GALLERY + 0.6, 0.44, sway + 0.32, GALLERY + 0.75);
        b.crag(0, sway, BlackoutPoses.TOP - 1.2, 0.68, BlackoutPoses.TOP - 1, 0.62, SIDES, LIT).crag(0, sway, BlackoutPoses.TOP - 1, 0.62, BlackoutPoses.TOP, 0.05, SIDES, IRON);
    }

    private static double wideAt(double z) {
        return 1.05 - 0.5 * (z - FOOT) / (GALLERY - FOOT);
    }

    /** Vertebrae all the way up it to a skull under its roof, and stubs where its arms are hung. */
    private static void spine(BoneSketch bones, double sway) {
        for (double z = HIP; z < GALLERY; z += 0.42) {
            bones.bone(0.18, 0, -0.24 + sway * z / BlackoutPoses.TOP, z, 0, 0.24 + sway * z / BlackoutPoses.TOP, z);
        }
        bones.shaft(0.18, 0.12, 0, 0, HIP, 0, sway, GALLERY).skull(0.06, sway, GALLERY + 0.6, 0.55).ring(0, 0, HIP, 0.9, 0.12);
        for (double z : new double[] {BlackoutPoses.UPPER, BlackoutPoses.LOWER}) {
            bones.bone(0.18, 0, -0.75, z, 0, 0.75, z);
        }
    }
}
