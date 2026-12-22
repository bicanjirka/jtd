package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;

/**
 * The captives broken loose, in cells round where each stands: each cut from the masses, the colours and the kit it has
 * under the gun ({@link ScorcherBodies}, {@link ScorcherCaptives}), risen from its crouch, off its chains and with its
 * eyes lit. The Daemon and the Yeti stand turned toward the viewer's left, as they do there; the Dragon flies along
 * {@code +x}.
 */
final class LooseCut {

    /** A captive breaks loose only at the last tier, so it is the bigger one, as thick as that tier makes it. */
    private static final ScorcherCut STAND = ScorcherCut.of(WorkPose.TIERS - 1, false, false, 0);
    /** How far they turn toward the viewer's left, in degrees: less than under the gun, which no longer hides them. */
    private static final double FACING = 8;
    private static final double AHEAD = -90;
    private static final int LUMP_SIDES = ScorcherBodies.LUMP_SIDES;
    private static final int LIMB_SIDES = ScorcherBodies.LIMB_SIDES;

    /** Skin between a wing's fingers, by turns; a flat tone each, so no wing changes its tone with the way it flies. */
    private static final Color DAEMON_SKIN_DARK = BeingPainter.mix(ScorcherBodies.DAEMON_WING, ScorcherBodies.DAEMON_SKIN, 0.4);
    private static final Color DAEMON_SKIN_LIT = BeingPainter.mix(ScorcherBodies.DAEMON_WING, ScorcherBodies.DAEMON_SKIN, 0.85);
    /** Its eyes burn paler than its skin and its Soulfire: they are what it is found by in its own flame. */
    private static final Color DAEMON_EYE = BeingPainter.mix(ScorcherWorks.EYES_LIT.get(ScorcherBodies.Kind.DAEMON), Color.WHITE, 0.5);
    /** Its head and shoulders stand lighter than the flame behind them. */
    private static final Color DAEMON_LIT = BeingPainter.mix(ScorcherBodies.DAEMON_SKIN, Color.WHITE, 0.16);
    private static final Color DRAGON_SKIN_DARK = ScorcherCaptives.DRAGON_DARK;
    private static final Color DRAGON_SKIN_LIT = BeingPainter.mix(DRAGON_SKIN_DARK, ScorcherCaptives.DRAGON, 0.35);

    /** The crest down the Dragon's back: where along it each spike stands, how high, and how large it is. */
    private static final double[][] SPIKES = {{0.2, 0.37, 1}, {0.09, 0.385, 1.15}, {-0.03, 0.375, 1.1}, {-0.15, 0.36, 1},
            {-0.28, 0.32, 0.8}, {-0.41, 0.3, 0.65}};
    /** The Daemon's are spread behind it across the screen, its shoulders before them. */
    private static final Wing DAEMON_WING = new Wing(new double[][] {{-0.05, 0.1, 0.55}, {-0.06, 0.36, 0.84}, {-0.05, 0.37, 0.95},
            {-0.06, 0.09, 0.32}, {-0.06, 0.55, 0.62}, {-0.06, 0.44, 0.42}, {-0.06, 0.27, 0.3}},
            ScorcherBodies.DAEMON_WING, DAEMON_SKIN_DARK, DAEMON_SKIN_LIT);
    private static final Wing DRAGON_WING = new Wing(new double[][] {{0.13, 0.07, 0.35}, {0.2, 0.38, 0.5}, {0.3, 0.42, 0.52},
            {-0.2, 0.06, 0.31}, {-0.02, 0.66, 0.44}, {-0.2, 0.5, 0.38}, {-0.27, 0.28, 0.34}},
            ScorcherCaptives.DRAGON, DRAGON_SKIN_DARK, DRAGON_SKIN_LIT);
    /** The shaggy mane round the Yeti's head, on one side: each tuft's root and tip, across and up. */
    private static final double[][] MANE = {{0.12, 0.6, 0.26, 0.52}, {0.15, 0.7, 0.29, 0.69}, {0.13, 0.8, 0.26, 0.86},
            {0.07, 0.83, 0.17, 0.95}, {0.01, 0.84, 0.05, 0.97}};
    private static final double TUFT_HALF = 0.07;
    private static final double MANE_BEHIND = -0.05;
    private static final Color TUFT_SHADE = BeingPainter.mix(ScorcherCaptives.FUR, ScorcherCaptives.MITT, 0.25);
    private static final Color TUFT = BeingPainter.mix(ScorcherCaptives.FUR, Color.WHITE, 0.2);
    /** Its limbs are a tone darker than its mane and its fists darker again: a pale fist would be taken for one more frozen enemy. */
    private static final Color YETI_LIMB = BeingPainter.mix(ScorcherCaptives.FUR, ScorcherCaptives.MITT, 0.6);
    private static final Color YETI_FIST = BeingPainter.mix(ScorcherCaptives.MITT, ScorcherCaptives.YETI_FACE, 0.4);
    /** The dark its feet stand in, one corner a line, aside and up: it ends the Yeti where it stands, whatever is under it. */
    private static final double[][] SOLE = {{-0.25, -0.02}, {-0.26, -0.1}, {-0.2, -0.155}, {0.15, -0.155}, {0.22, -0.1}, {0.21, -0.02}};
    private static final double SOLE_BEHIND = -0.05;
    /** Where a foot's claws are, as shares of its reach aside. */
    private static final double[] CLAWS = {-0.55, 0, 0.55};
    /** The front of its belt from one side to the other, each point ahead, aside and up: it lies level on the screen. */
    private static final double[][] BELT = {{0.04, -0.21, 0.21}, {0.15, -0.12, 0.3}, {0.15, 0.12, 0.3}, {0.04, 0.21, 0.21}};
    /** Flat marks on a face, each corner aside and up as shares of the head's reach: an eye's outline is its right one's. */
    private static final double[][] DAEMON_BAND = {{0.98, 0.56}, {0.86, -0.12}, {0, -0.1}, {-0.86, -0.12}, {-0.98, 0.56}, {0, 0.16}};
    private static final double[][] DAEMON_GAZE = {{0.22, 0.02}, {0.48, 0.3}, {0.82, 0.38}, {0.7, 0.02}, {0.42, -0.07}};
    private static final double[][] YETI_GAZE = {{0.14, 0.2}, {0.4, 0.44}, {0.76, 0.42}, {0.6, 0.12}, {0.3, 0.08}};
    private static final double[][] YETI_MOUTH = {{-0.5, -0.2}, {0.5, -0.2}, {0.4, -0.72}, {-0.4, -0.72}};
    /** A lit eye's pupil, as shares of the eye. */
    private static final double PUPIL_WIDE = 0.009 / 0.046;
    private static final double PUPIL_TALL = 0.72;
    /** Where in a wing its claw, its hip and its first finger are. */
    private static final int CLAW = 2;
    private static final int HIP = 3;
    private static final int FIRST_FINGER = 4;

    private LooseCut() {
    }

    /**
     * A wing: its shoulder, its wrist, that one's claw and its hip, then its fingers' tips from the foremost, each ahead,
     * aside and up; its bones, and the two tones of the skin between them.
     */
    private record Wing(double[][] points, Color bone, Color dark, Color lit) {

        /** Its points on side {@code s} of a creature. */
        List<BeingPoint> on(CaptiveCut d, int s) {
            return Arrays.stream(this.points).map(point -> d.at(point[0], point[1] * s, point[2])).toList();
        }
    }

    /**
     * The frame of a creature risen to its feet: the board is seen from steeply above, so its heights are stretched until
     * they show as long as its widths do, and its head stands over its chest on the screen, not before it.
     */
    private static CaptiveCut risen() {
        double a = Math.toRadians(FACING);
        return new CaptiveCut(STAND, -Math.sin(a), Math.cos(a), 1, 1 / TowerAnchors.LIFT, 1);
    }

    private static CaptiveCut frame(double degrees) {
        return CaptiveCut.of(STAND, degrees, STAND.h() - STAND.wide(0.2));
    }

    /** On its feet on what it is on, its arms out and its claws down, its wings spread behind it. */
    static Being daemon() {
        BeingSketch b = new BeingSketch();
        CaptiveCut d = risen();
        // Darker than its head and shoulders, which so stand out before it.
        Color trunk = BeingPainter.mix(ScorcherBodies.DAEMON_SKIN, ScorcherBodies.DAEMON_WING, 0.6);
        CaptiveCut.lump(b, d.mass(0, 0, 0.3, 0.09, 0.105, 0.12), LIMB_SIDES, trunk);
        CaptiveCut.lump(b, d.mass(0, 0, 0.49, 0.1, 0.17, 0.12), LUMP_SIDES, DAEMON_LIT);
        for (int s = -1; s <= 1; s += 2) {
            CaptiveCut.spine(b, List.of(d.at(0, 0.07 * s, 0.25), d.at(0.08, 0.16 * s, 0.21), d.at(0.04, 0.12 * s, 0.05)),
                    new double[] {0.06, 0.05, 0.034}, LIMB_SIDES, trunk);
            CaptiveCut.limb(b, d.at(0.03, 0.12 * s, 0.05), 0.036, d.at(0.13, 0.15 * s, 0.05), 0.03, LIMB_SIDES, ScorcherBodies.HORN);
            CaptiveCut.spine(b, List.of(d.at(0.01, 0.18 * s, 0.53), d.at(0.04, 0.3 * s, 0.44), d.at(0.1, 0.26 * s, 0.33)),
                    new double[] {0.062, 0.045, 0.035}, LIMB_SIDES, DAEMON_LIT);
            CaptiveCut.limb(b, d.at(0.1, 0.26 * s, 0.33), 0.04, d.at(0.13, 0.21 * s, 0.26), 0.004, LIMB_SIDES, ScorcherBodies.HORN);
            wing(b, d, DAEMON_WING, s);
        }
        daemonHead(b, d);
        return WorkFooting.finished(b);
    }

    private static void daemonHead(BeingSketch b, CaptiveCut d) {
        CaptiveCut.Mass head = d.mass(0.06, 0, 0.79, new double[] {0.13, 0.185, 0.14}, FACING, 25);
        CaptiveCut.lump(b, head, LUMP_SIDES, DAEMON_LIT);
        // A dark band under both eyes: their light is as violet as the skin.
        flat(b, ScorcherBodies.DAEMON_WING, head, 1.2, DAEMON_BAND);
        CaptiveCut.lump(b, head.part(0.62, 0, -0.65, 0.6, 0.42, 0.45), LIMB_SIDES, DAEMON_LIT);
        for (int s = -1; s <= 1; s += 2) {
            CaptiveCut.spine(b, List.of(head.point(-0.1, 0.55 * s, 0.6), head.point(-0.2, 1.05 * s, 1.1),
                    head.point(-0.3, 1 * s, 1.75)), new double[] {0.045, 0.033, 0.002}, 4, ScorcherBodies.HORN);
            gaze(b, head, 1.3, DAEMON_EYE, s, DAEMON_GAZE);
            flat(b, ScorcherBodies.HORN, head, 1.45, new double[][] {{0.32 * s, -0.7}, {0.12 * s, -0.72}, {0.24 * s, -1.05}});
        }
    }

    /** Risen on its short legs, belted, its fists thrown up beside its mane and its mouth open in a roar. */
    static Being yeti() {
        BeingSketch b = new BeingSketch();
        CaptiveCut d = risen();
        Color fur = ScorcherCaptives.FUR;
        CaptiveCut.lump(b, d.mass(0, 0, 0.22, 0.14, 0.2, 0.14), LUMP_SIDES, fur);
        CaptiveCut.lump(b, d.mass(0, 0, 0.42, 0.13, 0.24, 0.16), LUMP_SIDES, fur);
        for (int i = 0; i + 1 < BELT.length; i++) {
            CaptiveCut.limb(b, d.at(BELT[i][0], BELT[i][1], BELT[i][2]), 0.024,
                    d.at(BELT[i + 1][0], BELT[i + 1][1], BELT[i + 1][2]), 0.024, 4, ScorcherBodies.LEATHER);
        }
        for (int s = -1; s <= 1; s += 2) {
            CaptiveCut.limb(b, d.at(0.02, 0.11 * s, 0.2), 0.1, d.at(0.03, 0.12 * s, 0.13), 0.1, LIMB_SIDES, YETI_LIMB);
            foot(b, d.mass(0.1, 0.12 * s, 0.14, 0.09, 0.115, 0.05));
            CaptiveCut.spine(b, List.of(d.at(-0.01, 0.2 * s, 0.5), d.at(0.02, 0.31 * s, 0.5), d.at(0.02, 0.33 * s, 0.7)),
                    new double[] {0.09, 0.085, 0.065}, LIMB_SIDES, YETI_LIMB);
            CaptiveCut.lump(b, d.mass(0.03, 0.33 * s, 0.77, 0.07, 0.085, 0.06), LIMB_SIDES, YETI_FIST);
            for (int i = 0; i < MANE.length; i++) {
                mane(b, d, MANE[i], s, i % 2 == 0 ? TUFT_SHADE : TUFT);
            }
        }
        skin(b, ScorcherBodies.PUPIL, Arrays.stream(SOLE).map(at -> d.at(SOLE_BEHIND, at[0], at[1])).toList());
        yetiHead(b, d);
        return WorkFooting.finished(b);
    }

    /** A broad foot as dark as its face, its claws pale. */
    private static void foot(BeingSketch b, CaptiveCut.Mass foot) {
        CaptiveCut.lump(b, foot, LUMP_SIDES, ScorcherCaptives.YETI_FACE);
        for (double claw : CLAWS) {
            flat(b, ScorcherBodies.HORN, foot, 0.75, new double[][] {{claw - 0.16, 0.1}, {claw + 0.16, 0.1}, {claw, -0.65}});
        }
    }

    private static void yetiHead(BeingSketch b, CaptiveCut d) {
        CaptiveCut.Mass head = d.mass(0.04, 0, 0.72, new double[] {0.13, 0.2, 0.16}, FACING, 25);
        CaptiveCut.lump(b, head, LUMP_SIDES, TUFT);
        CaptiveCut.Mass face = head.part(0.62, 0, -0.08, 0.62, 0.88, 0.9);
        CaptiveCut.lump(b, face, LUMP_SIDES, ScorcherCaptives.YETI_FACE);
        flat(b, ScorcherBodies.PUPIL, face, 1.1, YETI_MOUTH);
        for (int s = -1; s <= 1; s += 2) {
            gaze(b, face, 1.1, ScorcherWorks.EYES_LIT.get(ScorcherBodies.Kind.YETI), s, YETI_GAZE);
            flat(b, ScorcherBodies.HORN, face, 1.2, new double[][] {{0.38 * s, -0.22}, {0.16 * s, -0.22}, {0.27 * s, -0.62}});
        }
    }

    /** A flat tuft of the mane on side {@code s}, from its root to its tip, in its own tone: a cone's dark side breaks the head up. */
    private static void mane(BeingSketch b, CaptiveCut d, double[] tuft, int s, Color color) {
        double x = tuft[2] - tuft[0];
        double y = tuft[3] - tuft[1];
        double half = TUFT_HALF / Math.hypot(x, y);
        skin(b, color, List.of(d.at(MANE_BEHIND, (tuft[0] - y * half) * s, tuft[1] + x * half), d.at(MANE_BEHIND, tuft[2] * s, tuft[3]),
                d.at(MANE_BEHIND, (tuft[0] + y * half) * s, tuft[1] - x * half)));
    }

    /** The eye on side {@code s} of a face, lit in {@code light}, its outline in the face's shares, and its slit of a pupil. */
    private static void gaze(BeingSketch b, CaptiveCut.Mass head, double ahead, Color light, int s, double[][] outline) {
        flat(b, light, head, ahead, Arrays.stream(outline).map(at -> new double[] {at[0] * s, at[1]}).toArray(double[][]::new));
        double across = Arrays.stream(outline).mapToDouble(at -> at[0]).average().orElseThrow() * s;
        double up = Arrays.stream(outline).mapToDouble(at -> at[1]).average().orElseThrow();
        flat(b, ScorcherBodies.PUPIL, head, ahead + 0.06, new double[][] {{across - 0.05, up}, {across, up + 0.14}, {across + 0.05, up},
                {across, up - 0.14}});
    }

    /** A flat mark across the front of {@code head}, {@code ahead} of its middle, each corner aside and up as shares of its reach. */
    private static void flat(BeingSketch b, Color color, CaptiveCut.Mass head, double ahead, double[][] outline) {
        BeingPoint in = head.middle();
        b.facet(color, true, in.x(), in.y(), in.z(), Arrays.stream(outline).map(at -> xyz(head.point(ahead, at[0], at[1]))).toList());
    }

    /** An eye lit in {@code light}, slanted {@code tilt} degrees, {@code wide} and {@code tall}, its pupil over it. */
    private static void eye(BeingSketch b, CaptiveCut.Mass head, Color light, double lon, double lat, double tilt, double wide,
            double tall) {
        CaptiveCut.eye(b, head, lon, lat, wide, tall, 4, light, 4, tilt);
        CaptiveCut.eye(b, head, lon, lat, wide * PUPIL_WIDE, tall * PUPIL_TALL, 4, ScorcherBodies.PUPIL, 6, 0);
    }

    static Being dragon() {
        BeingSketch b = new BeingSketch();
        CaptiveCut d = frame(AHEAD);
        Color skin = ScorcherCaptives.DRAGON;
        CaptiveCut.lump(b, d.mass(0.07, 0, 0.3, 0.17, 0.1, 0.1), LUMP_SIDES, skin);
        CaptiveCut.lump(b, d.mass(-0.12, 0, 0.29, 0.15, 0.08, 0.085), LUMP_SIDES, skin);
        CaptiveCut.spine(b, List.of(d.at(-0.2, 0, 0.29), d.at(-0.4, 0.02, 0.27), d.at(-0.58, -0.02, 0.27), d.at(-0.74, 0, 0.29)),
                new double[] {d.r(0.062), d.r(0.042), d.r(0.026), d.r(0.012)}, LIMB_SIDES, skin);
        CaptiveCut.sheet(b, ScorcherCaptives.DRAGON_DARK, List.of(xyz(d.at(-0.72, 0, 0.29)), xyz(d.at(-0.79, 0.07, 0.29)),
                xyz(d.at(-0.92, 0, 0.29)), xyz(d.at(-0.79, -0.07, 0.29))));
        for (double[] spike : SPIKES) {
            CaptiveCut.limb(b, d.at(spike[0], 0, spike[1]), d.r(0.034) * spike[2],
                    d.at(spike[0] - 0.07 * spike[2], 0, spike[1] + 0.13 * spike[2]), d.r(0.002), 4, ScorcherBodies.HORN);
        }
        dragonHead(b, d);
        for (int s = -1; s <= 1; s += 2) {
            wing(b, d, DRAGON_WING, s);
            CaptiveCut.spine(b, List.of(d.at(-0.17, 0.07 * s, 0.26), d.at(-0.27, 0.13 * s, 0.22), d.at(-0.38, 0.11 * s, 0.2)),
                    new double[] {d.r(0.04), d.r(0.028), d.r(0.012)}, LIMB_SIDES, ScorcherCaptives.DRAGON_DARK);
        }
        return WorkFooting.finished(b);
    }

    /** Its head on its neck, as on its stand, reaching ahead. */
    private static void dragonHead(BeingSketch b, CaptiveCut d) {
        Color skin = ScorcherCaptives.DRAGON;
        CaptiveCut.Mass skull = d.mass(0.44, 0, 0.38, 0.09, 0.08, 0.075);
        CaptiveCut.spine(b, List.of(d.at(0.16, 0, 0.31), d.at(0.3, 0, 0.35), skull.middle()),
                new double[] {d.r(0.07), d.r(0.052), d.r(0.045)}, LIMB_SIDES, skin);
        CaptiveCut.lump(b, skull, LUMP_SIDES, skin);
        CaptiveCut.limb(b, skull.point(0.5, 0, -0.1), d.r(0.048), skull.point(1.65, 0, -0.25), d.r(0.032), LIMB_SIDES, skin);
        CaptiveCut.limb(b, skull.point(0.4, 0, -0.6), d.r(0.032), skull.point(1.5, 0, -0.68), d.r(0.022), LIMB_SIDES,
                ScorcherCaptives.DRAGON_DARK);
        for (int s = -1; s <= 1; s += 2) {
            CaptiveCut.spine(b, List.of(skull.point(-0.2, 0.45 * s, 0.6), skull.point(-0.8, 0.65 * s, 0.95),
                    skull.point(-1.9, 0.75 * s, 1.5)), new double[] {d.r(0.024), d.r(0.017), d.r(0.002)}, 4, ScorcherBodies.HORN);
            eye(b, skull, ScorcherWorks.EYES_LIT.get(ScorcherBodies.Kind.DRAGON), 40 * s, 34, 0, d.r(0.046), d.r(0.025));
        }
    }

    /** A wing's arm, its fingers fanning back from its wrist and the skin between them cut in scallops. */
    private static void wing(BeingSketch b, CaptiveCut d, Wing w, int s) {
        List<BeingPoint> points = w.on(d, s);
        BeingPoint shoulder = points.get(0);
        BeingPoint wrist = points.get(1);
        List<BeingPoint> fingers = points.subList(FIRST_FINGER, points.size());
        skin(b, w.dark(), List.of(shoulder, wrist, fingers.getLast(), points.get(HIP)));
        for (int i = 0; i + 1 < fingers.size(); i++) {
            BeingPoint dip = WorkCut.between(WorkCut.between(fingers.get(i), fingers.get(i + 1), 0.5), wrist, 0.25);
            skin(b, w.lit(), List.of(wrist, fingers.get(i), dip));
            skin(b, w.dark(), List.of(wrist, dip, fingers.get(i + 1)));
        }
        CaptiveCut.limb(b, shoulder, d.r(0.036), wrist, d.r(0.026), LIMB_SIDES, w.bone());
        for (BeingPoint finger : fingers) {
            CaptiveCut.limb(b, wrist, d.r(0.018), finger, d.r(0.006), 4, w.bone());
        }
        CaptiveCut.limb(b, wrist, d.r(0.02), points.get(CLAW), d.r(0.002), 4, ScorcherBodies.HORN);
    }

    /** A sheet of skin through {@code corners}, turned to the viewer, in its own tone whatever the light. */
    private static void skin(BeingSketch b, Color color, List<BeingPoint> corners) {
        BeingPoint on = corners.getFirst();
        b.facet(color, true, on.x(), on.y() - 1, on.z() - 1, corners.stream().map(LooseCut::xyz).toList());
    }

    private static double[] xyz(BeingPoint p) {
        return new double[] {p.x(), p.y(), p.z()};
    }
}
