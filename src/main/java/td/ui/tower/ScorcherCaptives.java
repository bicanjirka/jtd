package td.ui.tower;

import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The Dragon and the Yeti chained under a Scorcher's gun, cut as its Daemon is: turned toward the viewer's left, the head
 * turned back to look at the viewer. The Dragon lies in two turns rising to a saddle under the mount, spikes on its
 * back, its head out in front on a collared neck; the Yeti squats on its fists, belted, a strap over one shoulder to the
 * gun on its back. A bigger Dragon grows a crest of spikes along its coil and longer horns; a bigger Yeti a shaggy mane.
 */
final class ScorcherCaptives {

    private static final double FACING = ScorcherBodies.FACING;
    private static final int LUMP_SIDES = ScorcherBodies.LUMP_SIDES;
    private static final int LIMB_SIDES = ScorcherBodies.LIMB_SIDES;

    static final Color DRAGON = new Color(0xc2443a);
    static final Color DRAGON_DARK = new Color(0x862a2c);

    static final Color FUR = new Color(0x9cbedc);
    private static final Color TUFT = new Color(0xb0d0ea);
    static final Color YETI_FACE = new Color(0x34507e);
    static final Color MITT = new Color(0x6080b0);

    private ScorcherCaptives() {
    }

    /** The Dragon; how high the gun's mount stands on it. */
    static double dragon(BeingSketch b, ScorcherCut c, double top) {
        CaptiveCut d = CaptiveCut.of(c, FACING, top);
        boolean big = c.big();
        double turns = big ? 1.9 : 1.65;
        int lengths = big ? 21 : 18;
        List<BeingPoint> coil = new ArrayList<>(lengths + 1);
        double[] radii = new double[lengths + 1];
        for (int i = 0; i <= lengths; i++) {
            double p = turns * i / lengths;
            double share = p / turns;
            double low = Math.clamp((p - 0.45) / 0.6, 0, 1);
            radii[i] = d.r(0.014 + 0.05 * (1 - share * share));
            double reach = 0.13 + 0.1 * low;
            double a = Math.PI + 2 * Math.PI * p;
            coil.add(d.at(reach * Math.cos(a), reach * Math.sin(a), 0.21 - 0.15 * low));
        }
        // Its last turn, round the footing under the first, is in the darker red so the two turns read apart; they meet
        // out of sight behind the mount.
        int under = (int) Math.round(lengths / turns);
        CaptiveCut.spine(b, coil.subList(0, under + 1), Arrays.copyOfRange(radii, 0, under + 1), LIMB_SIDES, DRAGON);
        CaptiveCut.spine(b, coil.subList(under, lengths + 1), Arrays.copyOfRange(radii, under, lengths + 1), LIMB_SIDES,
                DRAGON_DARK);
        BeingPoint tip = coil.getLast();
        BeingPoint before = coil.get(lengths - 1);
        double tx = tip.x() - before.x();
        double ty = tip.y() - before.y();
        CaptiveCut.sheet(b, DRAGON_DARK, List.of(new double[] {tip.x() - ty * 0.3, tip.y() + tx * 0.3, tip.z()},
                new double[] {tip.x() + tx * 0.55, tip.y() + ty * 0.55, tip.z()},
                new double[] {tip.x() + ty * 0.3, tip.y() - tx * 0.3, tip.z()},
                new double[] {tip.x() - tx * 0.1, tip.y() - ty * 0.1, tip.z()}));
        CaptiveCut.lump(b, d.mass(-0.01, 0, 0.27, 0.11, 0.1, 0.08), LUMP_SIDES, DRAGON);
        double[] spikes = big ? new double[] {0.56, 0.68, 0.8, 0.92, 1.04, 1.16} : new double[] {0.6, 0.75, 0.9};
        for (double at : spikes) {
            int i = (int) Math.round(at / turns * lengths);
            spike(b, d, coil.get(i), coil.get(i + 1), radii[i], big ? 1.15 : 1);
        }
        CaptiveCut.lump(b, d.mass(-0.01, 0, 0.36, 0.1, 0.09, 0.03), LUMP_SIDES, ScorcherBodies.LEATHER);
        for (int s = -1; s <= 1; s += 2) {
            CaptiveCut.limb(b, d.at(-0.01, 0.08 * s, 0.37), d.r(0.012), d.at(-0.01, 0.11 * s, 0.22), d.r(0.012), 4,
                    ScorcherBodies.LEATHER);
        }
        BeingPoint chest = d.at(0.04, -0.01, 0.28);
        BeingPoint throat = d.at(0.12, -0.06, 0.34);
        // Its head is turned well toward the viewer's left, in near profile, so its long snout reads as a dragon's.
        CaptiveCut.Mass skull = dragonSkull(d);
        CaptiveCut.spine(b, List.of(chest, throat, skull.middle()), new double[] {d.r(0.065), d.r(0.052), d.r(0.045)}, LIMB_SIDES,
                DRAGON);
        BeingPoint collar = WorkCut.between(throat, skull.middle(), 0.2);
        CaptiveCut.limb(b, WorkCut.between(chest, throat, 0.7), d.r(0.062), collar, d.r(0.058), LUMP_SIDES, ScorcherCut.GUN);
        CaptiveCut.lump(b, skull, LUMP_SIDES, DRAGON);
        CaptiveCut.limb(b, skull.point(0.5, 0, -0.1), d.r(0.048), skull.point(1.65, 0, -0.25), d.r(0.032), LIMB_SIDES, DRAGON);
        CaptiveCut.limb(b, skull.point(0.4, 0, -0.6), d.r(0.032), skull.point(1.5, 0, -0.68), d.r(0.022), LIMB_SIDES,
                DRAGON_DARK);
        for (int s = -1; s <= 1; s += 2) {
            double length = big ? 1.3 : 1;
            // Swept back along the neck, not out to the sides, or they read as a bull's.
            CaptiveCut.spine(b, List.of(skull.point(-0.2, 0.45 * s, 0.6),
                    skull.point(-0.8, 0.55 * s, 0.95),
                    skull.point(-0.9 - 0.8 * length, 0.5 * s, 1.0 + 0.5 * length)),
                    new double[] {d.r(0.024), d.r(0.016), d.r(0.002)}, 4, ScorcherBodies.HORN);
            ScorcherBodies.eye(b, d, skull, 30 * s, 22);
        }
        d.chain(b, collar, d.at(0.26, 0.1, 0));
        return d.at(0, 0, 0.39).z();
    }

    /** A spike on the coil's back at {@code on}, {@code r} thick there, {@code size} of a full one, leaning toward {@code next}. */
    private static void spike(BeingSketch b, CaptiveCut d, BeingPoint on, BeingPoint next, double r, double size) {
        double out = Math.hypot(next.x() - on.x(), next.y() - on.y());
        double ox = out < 1e-6 ? 0 : (next.x() - on.x()) / out;
        double oy = out < 1e-6 ? 0 : (next.y() - on.y()) / out;
        BeingPoint root = new BeingPoint(on.x(), on.y(), on.z() + r * 0.6);
        double length = d.r(0.16) * size;
        BeingPoint tip = new BeingPoint(root.x() + ox * length * 0.2, root.y() + oy * length * 0.2, root.z() + length);
        CaptiveCut.limb(b, root, d.r(0.036) * size, tip, d.r(0.002), 4, ScorcherBodies.HORN);
    }

    static CaptiveCut.Mass dragonSkull(CaptiveCut d) {
        return d.mass(0.21, -0.08, 0.38, new double[] {0.09, 0.08, 0.075}, -40, 12);
    }

    private static CaptiveCut.Mass yetiHead(CaptiveCut d) {
        return d.mass(0.16, -0.08, 0.4, new double[] {0.1, 0.105, 0.095}, FACING, 26);
    }

    static CaptiveCut.Mass yetiFace(CaptiveCut d) {
        return yetiHead(d).part(0.5, 0, -0.1, 0.55, 0.78, 0.7);
    }

    /** The Yeti; how high the gun's mount stands on it. */
    static double yeti(BeingSketch b, ScorcherCut c, double top) {
        CaptiveCut d = CaptiveCut.of(c, FACING, top);
        boolean big = c.big();
        CaptiveCut.lump(b, d.mass(-0.08, 0, 0.17, 0.12, 0.17, 0.15), LUMP_SIDES, FUR);
        for (int s = -1; s <= 1; s += 2) {
            CaptiveCut.spine(b, List.of(d.at(-0.06, 0.11 * s, 0.1), d.at(0.1, 0.14 * s, 0.2), d.at(0.17, 0.1 * s, 0.04)),
                    new double[] {d.r(0.075), d.r(0.065), d.r(0.05)}, LIMB_SIDES, FUR);
            CaptiveCut.lump(b, d.mass(0.2, 0.09 * s, 0.025, 0.065, 0.045, 0.025), LIMB_SIDES, MITT);
        }
        CaptiveCut.Mass belly = d.mass(0.1, 0, 0.17, new double[] {0.13, 0.15, 0.17}, 0, -40);
        CaptiveCut.lump(b, belly, LUMP_SIDES, FUR);
        belt(b, d, belly, 0.1);
        CaptiveCut.lump(b, d.mass(0.02, 0, 0.34, 0.13, 0.17, 0.14), LUMP_SIDES, FUR);
        for (int s = -1; s <= 1; s += 2) {
            BeingPoint shoulder = d.at(0.04, 0.17 * s, 0.4);
            BeingPoint elbow = d.at(0.12, 0.22 * s, 0.22);
            BeingPoint fist = d.at(0.21, 0.18 * s, 0.05);
            CaptiveCut.spine(b, List.of(shoulder, elbow, fist), new double[] {d.r(0.08), d.r(0.068), d.r(0.06)}, LIMB_SIDES, FUR);
            CaptiveCut.lump(b, d.mass(0.22, 0.18 * s, 0.045, 0.06, 0.06, 0.045), LIMB_SIDES, MITT);
            d.chain(b, d.at(0.19, 0.2 * s, 0.1), d.at(0.27, 0.12 * s, 0));
            if (big) {
                for (int i = 0; i < 3; i++) {
                    double a = Math.toRadians(70 + 40 * i);
                    double fwd = Math.cos(a);
                    double side = Math.sin(a) * s;
                    CaptiveCut.limb(b, d.at(0.02 + 0.12 * fwd, 0.15 * side, 0.46), d.r(0.055),
                            d.at(0.02 + 0.2 * fwd, 0.28 * side, 0.41), d.r(0.006), LIMB_SIDES, TUFT);
                }
            }
        }
        CaptiveCut.spine(b, List.of(belly.point(0.75, 0.45, 0.45), d.at(0.15, -0.07, 0.42), d.at(0.03, -0.14, 0.49),
                d.at(-0.06, -0.03, 0.5)), new double[] {d.r(0.016), d.r(0.016), d.r(0.016), d.r(0.016)}, 4,
                ScorcherBodies.LEATHER);
        CaptiveCut.Mass head = yetiHead(d);
        CaptiveCut.lump(b, head, LUMP_SIDES, FUR);
        CaptiveCut.lump(b, head.part(-0.25, 0, 0.75, 0.6, 0.6, 0.5), LIMB_SIDES, TUFT);
        CaptiveCut.Mass face = yetiFace(d);
        CaptiveCut.lump(b, face, LUMP_SIDES, YETI_FACE);
        for (int s = -1; s <= 1; s += 2) {
            ScorcherBodies.eye(b, d, face, 30 * s, 22);
            CaptiveCut.limb(b, face.point(0.9, 0.3 * s, -0.25), d.r(0.013), face.point(1.0, 0.32 * s, -0.95), d.r(0.002), 4,
                    ScorcherBodies.HORN);
        }
        return d.at(0, 0, 0.48).z();
    }

    /** A belt round the front of {@code m}, {@code up} of its reach above its middle: its back is never seen. */
    private static void belt(BeingSketch b, CaptiveCut d, CaptiveCut.Mass m, double up) {
        int links = 6;
        double out = Math.sqrt(1 - up * up) + 0.04;
        List<BeingPoint> loop = new ArrayList<>(links + 1);
        double[] radii = new double[links + 1];
        for (int i = 0; i <= links; i++) {
            double a = Math.toRadians(-110 + 220.0 * i / links);
            loop.add(m.point(out * Math.cos(a), out * Math.sin(a), up));
            radii[i] = d.r(0.02);
        }
        CaptiveCut.spine(b, loop, radii, 4, ScorcherBodies.LEATHER);
    }
}
