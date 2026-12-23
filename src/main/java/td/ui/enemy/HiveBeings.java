package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.Map;

/**
 * The hive's natives: a brood in amber, crimson and cream, with small wings and big dark eyes. Its members:
 * {@link EnemyLook#HORNET}, {@link EnemyLook#DRONE},
 * {@link EnemyLook#HIVE_GUARD}, {@link EnemyLook#NURSE}, {@link EnemyLook#LARVA}, {@link EnemyLook#COCOON}.
 */
final class HiveBeings {

    /** The hive's wings, pale as honeycomb wax. */
    private static final Color WAX = new Color(255, 244, 220);
    /** The queen's gold and red, the brood's finest trims; amber its plainer ones. */
    private static final Color GOLD = new Color(240, 190, 60);
    private static final Color AMBER = new Color(214, 140, 50);
    /** What is hard on a bee: seen on the darkest floor and the lightest. */
    private static final Color CHITIN = new Color(178, 98, 42);
    /** What is hard and cut in planes, whose lit side pales. */
    private static final Color HORN = new Color(190, 100, 12);
    private static final Color FEELER = new Color(128, 76, 34);
    private static final Color EYE = new Color(40, 24, 18);
    private static final Color SILK = new Color(228, 217, 190);
    private static final Color COLLAR = new Color(250, 236, 204);
    /** The brim of the Nurse's bonnet, seen against its cream. */
    private static final Color BRIM = new Color(250, 206, 112);
    private static final Color WRAP = new Color(160, 132, 88);
    /** How far behind the middle of the Drone's body its sting leaves it. */
    private static final double STING_ROOT = 0.74;
    /** How far behind the Hornet's middle its sting leaves it. */
    private static final double LANCE_ROOT = 1.06;
    /** How far over the Hornet's waist its tail is carried. */
    private static final double TAIL_RISE = 0.5;
    /** How far before the middle of the Hive Guard's head its horn leaves it. */
    private static final double HORN_ROOT = 0.34;
    /** How much of a stride after the one behind it each of the Larva's segments moves. */
    private static final double WAVE = 1.0 / 6;
    /** How large a Cocoon's body is against the Larva's that spins it. */
    private static final double CASE_SIZE = 1.36;
    private static final double CASE_SHADOW = 0.8;
    /** Where along its case a Cocoon wears what an affix lays on its back. */
    private static final double BACK_AT = -0.12;
    /** How far behind its middle a Cocoon's narrow end lies. */
    private static final double CASE_END = -0.98;
    /** How high the tuft on each of the Larva's segments stands against the highest. */
    private static final double[] TUFTS = {0, 0.8, 1, 0.75};

    private HiveBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.HORNET, new WalkingDesign(HiveBeings::hornet, Gait.of(2.4, 0).fine()),
                EnemyLook.DRONE, new WalkingDesign(HiveBeings::drone, Gait.of(2.4, 0).fine()),
                EnemyLook.HIVE_GUARD, new WalkingDesign(HiveBeings::hiveGuard, Gait.of(0.92, 0.14)),
                EnemyLook.NURSE, new WalkingDesign(HiveBeings::nurse, Gait.of(1.3, 0.2).fine()),
                EnemyLook.LARVA, new WalkingDesign(HiveBeings::larva, Gait.of(1, 0.3)),
                EnemyLook.COCOON, new WalkingDesign(HiveBeings::cocoon, Gait.of(2.4, 0)));
    }

    /**
     * A sleek hornet: a big-eyed head, a thin waist, a long striped abdomen that tapers into its sting, two pairs of narrow
     * wings swept back. Its rank grows what it kills with: a pale collar, then a broader one with jaws, then the sting a
     * broad-barbed lance straight out behind it, longer and gold at its point on a Champion.
     */
    private static Being hornet(BeingPose pose) {
        double gone = pose.death();
        double beat = gone > 0 ? 0.6 : Math.cos(pose.phase(2));
        Color shell = new Color(236, 124, 48);
        Color face = new Color(250, 182, 80);
        Color ruff = new Color(255, 216, 140);
        Color stripe = new Color(74, 34, 16);
        double z = 0.52;
        double hx = 0.7;
        double hz = 0.6;
        double wide = pose.ranked(0.1, 0.1, 0.13, 0.15, 0.15);
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        lance(b, pose, z);
        b.seated(0, 0, z, on -> {
            on.flow(-0.86, 0, z + 0.3, 0.16, -LANCE_ROOT, 0, z + TAIL_RISE, 0.1, CHITIN)
                    .limb(0.05, 0, z, 0.14, -0.4, 0, z, 0.14, shell)
                    .limb(-0.58, 0, z, 0.37, -1.04, 0, z + TAIL_RISE, 0.12, shell)
                    .band(stripe, new double[] {-0.5 - wide, 0, z}, 0.375, new double[] {-0.52, 0, z}, 0.375)
                    .band(stripe, new double[] {-0.8 - wide, 0, z + 0.26 + 0.9 * wide}, 0.25 - 0.4 * wide, new double[] {-0.8, 0, z + 0.26}, 0.26)
                    .ball(0.16, 0, z + 0.04, 0.34, shell);
            AffixLooks.onBack(on, pose, new double[] {-0.56, 0, z + 0.38}, 0.1, 0.22, 0.24);
            // High enough that at its lowest the near pair ends over the belly.
            double flap = Math.toRadians(54 + 7 * beat);
            on.wings(new double[] {0.02, 0.14, z + 0.3}, 0.8, 0.14, flap, WAX, 0.42 * (1 - gone))
                    .wings(new double[] {0.22, 0.16, z + 0.34}, 0.95, 0.17, flap, WAX, 0.5 * (1 - gone));
            if (pose.atLeast(RankLook.SOLDIER)) {
                double out = pose.ranked(0, 0.3, 0.42, 0.42, 0.42);
                on.limb(0.4, -out, z + 0.04, 0.15, 0.4, out, z + 0.04, 0.15, ruff);
            }
            if (pose.atLeast(RankLook.VETERAN)) {
                jaws(on, hx - 0.02, hz + 0.02, 0.32);
            }
            for (int side = -1; side <= 1; side += 2) {
                on.flow(hx + 0.1, side * 0.14, hz + 0.26, 0.035, hx + 0.38, side * 0.4, hz + 0.5, 0.03, FEELER);
            }
            on.head(hx, 0, hz, 0.36, face, Face.bare(Face.Eyes.dark(0.16, 0.62, 0.48, EYE).narrowed(pose.atLeast(RankLook.VETERAN))));
            AffixLooks.onHead(on, pose, hx - 0.03, 0, hz + 0.05, 0.33);
        });
        return b.shadow(0.18 * (1 - 0.5 * gone)).done();
    }

    /** The Hornet's sting, straight out behind it, sorted alone as it begins where the body ends. */
    private static void lance(BeingSketch b, BeingPose pose, double z) {
        double length = pose.ranked(0.2, 0.22, 0.28, 0.42, 0.66);
        double thick = pose.ranked(0.09, 0.09, 0.1, 0.12, 0.12);
        double[] from = {-LANCE_ROOT, 0, z + TAIL_RISE};
        double[] to = {-LANCE_ROOT - length, 0, z + TAIL_RISE + 0.7 * length};
        b.seated(from[0], 0, from[2], sting -> {
            sting.horn(from, thick, to, 0.015, 4, HORN, pose.atLeast(RankLook.CHAMPION) ? 0.34 : 0, GOLD);
            if (pose.atLeast(RankLook.ELITE)) {
                for (int side = -1; side <= 1; side += 2) {
                    sting.horn(new double[] {from[0] - 0.08, side * 0.04, from[2]}, 0.08,
                            new double[] {from[0] + 0.12, side * pose.ranked(0, 0, 0, 0.42, 0.5), from[2]}, 0.02, 4, HORN, 0, HORN);
                }
            }
        });
    }

    /** A pair of jaws before a head of {@code r} round ({@code x}, 0, {@code z}). */
    private static void jaws(BeingSketch on, double x, double z, double r) {
        for (int side = -1; side <= 1; side += 2) {
            on.horn(new double[] {x + 0.6 * r, side * 0.5 * r, z - 0.25 * r}, 0.25 * r,
                    new double[] {x + 1.35 * r, side * 0.18 * r, z + 0.3 * r}, 0.05 * r, 4, HORN, 0, HORN);
        }
    }

    /**
     * A round honey-yellow bee: dark stripes over its back, big eyes, small wings buzzing. Its rank grows its sting and its
     * jaws: a pale ruff, then a broader one with jaws and a long sting, then the sting a claw bent up behind it, gold at its
     * point on a Champion.
     */
    private static Being drone(BeingPose pose) {
        double gone = pose.death();
        double beat = gone > 0 ? 0.6 : Math.cos(pose.phase(2));
        Color honey = new Color(242, 191, 62);
        Color face = new Color(246, 200, 84);
        Color ruff = new Color(250, 206, 112);
        Color stripe = new Color(62, 34, 10);
        double bx = -0.16;
        double bz = 0.5;
        double r = 0.62;
        double hx = 0.5;
        double hz = 0.6;
        // A low rank has little or no pale ruff to give back the light its stripes take, so more of its honey shows.
        double broader = pose.ranked(0, 0.02, 0.1, 0.1, 0.1);
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        sting(b, pose, bx, bz);
        b.seated(bx, 0, bz, on -> {
            stingRoot(on, bx, bz);
            on.ball(bx, 0, bz, r, honey)
                    .stripe(bx, 0, bz, r, -0.38 - broader, -0.22, stripe)
                    .stripe(bx, 0, bz, r, 0.05 - broader, 0.2 + 0.4 * broader, stripe);
            AffixLooks.onBack(on, pose, new double[] {bx - 0.18, 0, bz + r * 0.96}, 0.2, 0.2, 0.3);
            on.wings(new double[] {bx + 0.2, 0.2, bz + 0.52}, 0.92, 0.27, Math.toRadians(50 + 11 * beat), WAX, 0.46 * (1 - gone));
            if (pose.atLeast(RankLook.SOLDIER)) {
                double out = pose.ranked(0, 0.46, 0.59, 0.59, 0.59);
                on.limb(0.3, -out, bz + 0.06, 0.14, 0.3, out, bz + 0.06, 0.14, ruff);
            }
            if (pose.atLeast(RankLook.VETERAN)) {
                for (int side = -1; side <= 1; side += 2) {
                    on.horn(new double[] {hx + 0.24, side * 0.2, hz - 0.1}, 0.1, new double[] {hx + 0.54, side * 0.07, hz + 0.12}, 0.02,
                            4, CHITIN, 0.3, CHITIN);
                }
            }
            for (int side = -1; side <= 1; side += 2) {
                // Laid under the head, so that they never cross it as a brow would.
                on.flow(hx + 0.1, side * 0.14, hz + 0.3, 0.03, hx + 0.17, side * 0.32, hz + 0.6, 0.035, FEELER)
                        .flow(hx + 0.17, side * 0.32, hz + 0.6, 0.035, hx + 0.36, side * 0.5, hz + 0.74, 0.06, FEELER);
            }
            on.head(hx, 0, hz, 0.4, face, Face.bare(Face.Eyes.dark(0.17, 0.6, 0.46, EYE).narrowed(pose.atLeast(RankLook.VETERAN))));
            AffixLooks.onHead(on, pose, hx - 0.03, 0, hz + 0.05, 0.36);
        });
        return b.shadow(0.31 * (1 - 0.5 * gone)).done();
    }

    /**
     * The Drone's sting: a short point behind it, a long one, then a claw that bends up behind it. It never leans aside, so it
     * is one shape on both sides of a lane, and it reaches further back than up, so that from behind its point shows past the
     * body and never over the stripes. It is sorted alone, and begins where the body ends: the order of the two changes as it
     * turns through a side view, where only the {@link #stingRoot} that belongs to the body lies on it.
     */
    private static void sting(BeingSketch b, BeingPose pose, double bx, double bz) {
        double root = bx - STING_ROOT;
        double[] from = {root, 0, bz + 0.1, pose.ranked(0.12, 0.12, 0.12, 0.15, 0.15)};
        switch (pose.rank()) {
            case GRUNT, SOLDIER, VETERAN -> {
                double length = pose.ranked(0.17, 0.17, 0.32, 0, 0);
                sting(b, from, new double[] {root - 0.6 * length, 0, bz + 0.4, 0.07}, new double[] {root - length, 0, bz + 0.5 + length, 0.01}, 0);
            }
            // Its point ends under the badge, which would hide it.
            case ELITE -> sting(b, from, new double[] {root - 0.19, 0, bz + 0.52, 0.1}, new double[] {root - 0.1, 0, bz + 0.94, 0.01}, 0);
            // Its point stands clear over the badge.
            case CHAMPION -> sting(b, from, new double[] {root - 0.35, 0, bz + 0.8, 0.08}, new double[] {root - 0.54, 0, bz + 1.52, 0.01}, 0.42);
        }
    }

    private static void sting(BeingSketch b, double[] from, double[] middle, double[] point, double gold) {
        b.seated(from[0], 0, from[2] - 0.1, sting -> sting.bend(from, middle, point, CHITIN, gold, GOLD));
    }

    /** Where the sting leaves the body, laid under it. */
    private static void stingRoot(BeingSketch on, double bx, double bz) {
        on.flow(bx - 0.4, 0, bz, 0.2, bx - STING_ROOT, 0, bz + 0.1, 0.15, CHITIN);
    }

    /**
     * A big beetle in bright amber: a domed shell split down its middle, a small head that carries a horn forward, six short
     * legs under the rim. Its rank grows its armour and its horn: a pale collar over the neck, then a broader one, then the
     * horn forked wide as a stag beetle's, longer and gold at its points on a Champion.
     */
    private static Being hiveGuard(BeingPose pose) {
        double bob = 0.02 * (1 - Math.cos(pose.phase(2)));
        Color shell = new Color(242, 172, 66);
        Color neck = new Color(204, 124, 48);
        Color face = new Color(222, 146, 62);
        Color collar = new Color(255, 218, 140);
        Color seam = new Color(112, 64, 24);
        double z = 0.56 + bob;
        double hx = 0.92;
        double hz = 0.46 + bob;
        BeingSketch b = BeingSketch.smooth();
        guardHorn(b, pose, hx, hz);
        b.seated(-0.1, 0, z, on -> {
            for (int i = 0; i < 3; i++) {
                for (int side = -1; side <= 1; side += 2) {
                    BeingPose.Foot foot = pose.foot((i % 2 == 0) == (side > 0) ? 0 : 0.5);
                    double x = 0.44 - 0.54 * i;
                    on.limb(x, side * 0.5, 0.34, 0.11, x + foot.ahead(), side * 0.73, 0.11 + foot.up(), 0.12, CHITIN);
                }
            }
            on.ball(0.5, 0, z - 0.06, 0.42, neck)
                    .limb(0.04, 0, z, 0.66, -0.36, 0, z, 0.7, shell)
                    .mark(seam, 0.065, new double[] {0, 0, 1}, 0.5, 0, z + 0.47, 0.28, 0, z + 0.61, 0.04, 0, z + 0.66, -0.36, 0, z + 0.7,
                            -0.72, 0, z + 0.6, -0.96, 0, z + 0.36);
            AffixLooks.onBack(on, pose, new double[] {-0.24, 0, z + 0.69}, 0.05, 0.32, 0.36);
            if (pose.atLeast(RankLook.SOLDIER)) {
                double out = pose.ranked(0, 0.44, 0.6, 0.6, 0.6);
                double thick = pose.ranked(0, 0.24, 0.27, 0.27, 0.27);
                on.limb(0.56, -out, z + 0.06, thick, 0.56, out, z + 0.06, thick, collar);
            }
            on.flow(hx + 0.2, 0, hz, 0.14, hx + HORN_ROOT, 0, hz + 0.04, 0.13, CHITIN)
                    .head(hx, 0, hz, 0.4, face, Face.bare(Face.Eyes.dark(0.16, 0.66, 0.5, EYE).narrowed(pose.atLeast(RankLook.VETERAN))));
            AffixLooks.onHead(on, pose, hx - 0.12, 0, hz + 0.12, 0.37);
        });
        return b.shadow(0.95).sinking(pose.death());
    }

    /**
     * The Hive Guard's horn: low before the head and carried forward, so that it is seen from every side and never hangs over
     * the face. Its two points bow out at once, past either side of the badge that hangs over a beetle walking up. It is sorted alone,
     * as it begins where the head ends.
     */
    private static void guardHorn(BeingSketch b, BeingPose pose, double hx, double hz) {
        double[] from = {hx + HORN_ROOT, 0, hz + 0.04};
        b.seated(from[0], 0, from[2], horn -> {
            if (!pose.atLeast(RankLook.ELITE)) {
                horn.horn(from, 0.13, new double[] {from[0] + pose.ranked(0.34, 0.36, 0.44, 0, 0), 0, from[2] + pose.ranked(0.16, 0.18, 0.26, 0, 0)},
                        0.03, 4, HORN, 0, HORN);
                return;
            }
            double reach = pose.ranked(0, 0, 0, 0.26, 0.5);
            for (int side = -1; side <= 1; side += 2) {
                double[] elbow = {from[0] + 0.24, side * 0.54, from[2] + 0.24};
                horn.horn(new double[] {from[0], side * 0.06, from[2]}, 0.13, elbow, 0.11, 4, HORN, 0, HORN)
                        .horn(elbow, 0.11, new double[] {elbow[0] + reach, elbow[1] - side * 0.06, elbow[2] + reach}, 0.03, 4, HORN,
                                pose.atLeast(RankLook.CHAMPION) ? 0.5 : 0, GOLD);
            }
        });
    }

    /**
     * A nurse bee on her feet: a striped body, wings on her back, a cream bonnet round her honey face, and the hive's amber
     * cross on a short staff, held out before her in one hand, so that it never lies on her back or her face; it flares as she
     * casts. Her rank grows her bonnet: a honey brim, then a broader one, then its two corners sweep out and back, gold at their
     * tips on a Champion.
     */
    private static Being nurse(BeingPose pose) {
        double cast = pose.cast();
        double gone = pose.death();
        double bob = 0.05 * Math.abs(pose.step()) + 0.12 * cast;
        double sway = 0.03 * pose.step();
        Color fur = new Color(246, 220, 144);
        Color bonnet = new Color(252, 242, 220);
        Color face = new Color(246, 200, 84);
        Color stripe = new Color(112, 64, 24);
        Color cross = new Color(242, 146, 40);
        double hz = 1.42 + bob;
        BeingSketch b = BeingSketch.smooth();
        for (int side = -1; side <= 1; side += 2) {
            BeingPose.Foot foot = pose.foot(side > 0 ? 0 : 0.5);
            b.ball(0.08 + foot.ahead(), side * 0.26, 0.16 + foot.up(), 0.18, CHITIN);
        }
        double[] grip = {0.71, -0.32, 0.42 + bob};
        b.seated(0, 0, 0.7, on -> {
            on.ball(-0.5, 0, 0.6 + bob, 0.5, fur)
                    .stripe(-0.5, 0, 0.6 + bob, 0.5, -0.36, -0.22, stripe)
                    .stripe(-0.5, 0, 0.6 + bob, 0.5, -0.06, 0.08, stripe)
                    .limb(0.02, 0, 0.5, 0.42, 0.06, sway, 0.95 + bob, 0.38, fur)
                    .wings(new double[] {-0.24, 0.24, 1.0 + bob}, 0.85, 0.2, Math.toRadians(50), WAX, 0.5 * (1 - gone));
            AffixLooks.onBack(on, pose, new double[] {-0.76, 0, 1.02 + bob}, 0.55, 0.24, 0.28);
            // Her arm belongs to her body, with the end of the staff in her hand: they never pass before her face as she turns.
            on.flow(0.58, -0.2, 0.45 + bob, 0.06, grip[0], grip[1], grip[2], 0.06, WRAP)
                    .limb(0.3, -0.3, 0.7 + bob, 0.13, 0.58, -0.2, 0.45 + bob, 0.12, fur);
            brim(on, pose, sway, hz, bonnet);
            on.head(0.1, sway, hz, 0.54, bonnet, Face.hooded(face, 0.8,
                    Face.Eyes.dark(0.16, 0.44, 0.42, EYE).narrowed(pose.atLeast(RankLook.VETERAN))));
            AffixLooks.onHead(on, pose, 0.08, sway, hz + 0.12, 0.46);
        });
        // Held low and before her, not beside her: a cross that rises on the screen joins the signs over her head.
        double top = 0.35 + bob;
        double arm = 0.25 * (1 + 0.3 * cast);
        double cx = 0.98;
        double cy = -0.58;
        b.seated(cx, cy, top, staff -> staff.flow(grip[0], grip[1], grip[2], 0.06, cx, cy, top, 0.06, WRAP)
                .uprightBeam(cx - arm, cy, top, cx + arm, cy, top, 0.1, cross)
                .beam(cx, cy, top - arm / BeingPainter.LIFT, cx, cy, top + arm / BeingPainter.LIFT, 0.1, cross));
        if (cast > 0) {
            b.halo(cx, cy, top, 0.7 + cast, AMBER, 0.7 * cast);
        }
        return b.shadow(0.72).sinking(gone);
    }

    /** The brim of the Nurse's bonnet, wider with her rank, whose corners sweep out and back on the highest. */
    private static void brim(BeingSketch on, BeingPose pose, double sway, double hz, Color bonnet) {
        if (!pose.atLeast(RankLook.SOLDIER)) {
            return;
        }
        double out = pose.ranked(0, 0.58, 0.74, 0.74, 0.74);
        on.limb(0, sway - out, hz - 0.3, 0.22, 0, sway + out, hz - 0.3, 0.22, BRIM);
        if (pose.atLeast(RankLook.ELITE)) {
            double back = pose.ranked(0, 0, 0, 0.5, 0.78);
            for (int side = -1; side <= 1; side += 2) {
                on.bend(new double[] {0, sway + side * 0.5, hz - 0.3, 0.26},
                        new double[] {-0.3 * back, sway + side * (0.72 + 0.1 * back), hz - 0.2, 0.22},
                        new double[] {-back, sway + side * (0.72 + 0.4 * back), hz + 0.1 * back, 0.06}, bonnet,
                        pose.atLeast(RankLook.CHAMPION) ? 0.14 : 0, GOLD);
            }
        }
    }

    /**
     * A soft pale grub of a few round segments with a brown head, crawling as a grub does: a wave runs through it from its
     * tail, each segment set down where it stays until the wave lifts it on. Its rank grows the tufts on its back: low
     * bumps, then higher ones with jaws, then bent spines, gold at the tip of the highest on a Champion.
     * As it spins, its silk draws it together and thickens round it, until it is the case it hatches from.
     */
    private static Being larva(BeingPose pose) {
        double cast = pose.cast();
        if (cast >= 1) {
            BeingSketch b = BeingSketch.smooth();
            silkCase(b, pose);
            return b.grow(0, CASE_SIZE, 0).shadow(CASE_SHADOW * CASE_SIZE).done();
        }
        Color grub = new Color(248, 240, 214);
        Color head = new Color(190, 116, 58);
        double[] xs = {-0.86, -0.47, -0.04, 0.37};
        double[] rs = {0.33, 0.44, 0.51, 0.45};
        double[] rear = {0, 0.05, 0.2, 0.45};
        double[][] at = new double[xs.length][];
        for (int i = 0; i < xs.length; i++) {
            BeingPose.Foot foot = pose.foot(WAVE * (xs.length - i));
            at[i] = new double[] {xs[i] * (1 - 0.3 * cast) + foot.ahead(), rs[i] + foot.up() + cast * rear[i]};
        }
        BeingPose.Foot lead = pose.foot(0);
        double hx = 0.8 * (1 - 0.3 * cast) + 0.7 * lead.ahead();
        double hz = 0.42 + 0.5 * lead.up() + cast * 0.4;
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.4, on -> {
            for (int i = 0; i < at.length; i++) {
                on.ball(at[i][0], 0, at[i][1], rs[i], grub);
            }
            for (int i = 1; i < at.length; i++) {
                if (i != 2 || !AffixLooks.onBack(on, pose, new double[] {at[i][0], 0, at[i][1] + 0.99 * rs[i]}, 0, 0.26, 0.28)) {
                    tuft(on, pose, at[i][0], at[i][1] + 0.86 * rs[i], TUFTS[i]);
                }
            }
            if (pose.atLeast(RankLook.VETERAN)) {
                jaws(on, hx, hz, 0.36);
            }
            on.head(hx, 0, hz, 0.38, head, Face.bare(Face.Eyes.dark(0.17, 0.6, 0.42, EYE).narrowed(pose.atLeast(RankLook.VETERAN))));
            AffixLooks.onHead(on, pose, hx - 0.03, 0, hz + 0.05, 0.35);
        });
        if (cast > 0) {
            double[] low = {-1.05, 0, 0.5};
            double[] high = {0.55, 0, 0.45 + 0.3 * cast};
            double r = 0.36 + 0.6 * cast;
            b.seated(0.02, 0, 0.42, silk -> {
                silk.sheerLimb(low[0], 0, low[2], 0.6 * r, high[0], 0, high[2], r, SILK, 0.25 + 0.45 * cast);
                for (int i = 1; i <= Math.round(cast * 3); i++) {
                    double t = 0.25 * i;
                    silk.band(WRAP, between(low, high, t), (0.6 + 0.4 * t) * r, between(low, high, t + 0.07), (0.6 + 0.4 * (t + 0.07)) * r);
                }
            });
        }
        return b.shadow(0.8).sinking(pose.death());
    }

    private static void tuft(BeingSketch on, BeingPose pose, double x, double z, double size) {
        if (pose.atLeast(RankLook.ELITE)) {
            double up = size * pose.ranked(0, 0, 0, 1.0, 1.4);
            on.bend(new double[] {x, 0, z - 0.06, 0.12}, new double[] {x - 0.05 * up, 0, z + 0.5 * up, 0.1},
                    new double[] {x - 0.45 * up, 0, z + up, 0.02}, AMBER,
                    pose.atLeast(RankLook.CHAMPION) && size == 1 ? 0.3 : 0, GOLD);
        } else if (pose.atLeast(RankLook.SOLDIER)) {
            on.ball(x, 0, z, size * pose.ranked(0, 0.14, 0.2, 0, 0), AMBER);
        }
    }

    /**
     * A silk-wound cocoon lying where it was spun, a fat spindle of one length in every facing: tan wraps round it, and where the
     * silk is thin the striped hornet shows through; at its fore end the wraps part on two eyes that wait. Its rank tells how near
     * the hornet is: a coil of silk wound round the case to hold it, then a second one behind it, then the hornet's sting has broken
     * out of its narrow end, longer and gold at its point on a Champion.
     */
    private static Being cocoon(BeingPose pose) {
        double gone = pose.death();
        BeingSketch b = BeingSketch.smooth();
        if (gone > 0) {
            double off = Math.min(1, gone * 1.6);
            // Its narrow end slides off backward with what had broken out of it.
            double[] end = {CASE_END - 0.5 * off, 0, 0.5 - 0.2 * off};
            caseSting(b, pose, end);
            b.limb(end[0] + 0.45, 0, end[2], 0.4, end[0], 0, end[2], 0.2, SILK);
            brokenShell(b, gone, 0.68, SILK, new Color(150, 92, 44));
            AffixLooks.onBack(b, pose, new double[] {BACK_AT - 0.7 * off, 0, 1.2 - 0.6 * off}, 0.1, 0.28, 0.34);
            AffixLooks.onHead(b, pose, 0.6 + 0.5 * off, 0, 0.8 - 0.4 * off, 0.45);
            return b.shadow(0.9).sinking(gone);
        }
        silkCase(b, pose);
        return b.shadow(CASE_SHADOW).done();
    }

    /** The whole case of a Cocoon, which a Larva's spinning ends in. */
    private static void silkCase(BeingSketch b, BeingPose pose) {
        Color inside = new Color(236, 150, 74);
        Color dark = new Color(96, 52, 24);
        double z = 0.6;
        double r = 0.66;
        double x = 0.36;
        double[] belly = {-0.04, 0, z};
        double[] end = {CASE_END, 0, 0.5};
        caseSting(b, pose, end);
        b.seated(0, 0, z, on -> {
            on.limb(belly[0], 0, z, 0.63, end[0], 0, end[2], 0.2, SILK)
                    .band(inside, between(belly, end, 0.42), 0.45, between(belly, end, 0.8), 0.287)
                    .band(dark, between(belly, end, 0.56), 0.39, between(belly, end, 0.68), 0.338)
                    .band(WRAP, between(belly, end, 0.86), 0.26, between(belly, end, 0.95), 0.22)
                    .head(x, 0, z, r, SILK, Face.slit(dark, 0.42,
                            Face.Eyes.glowing(0.12, 0.42, 0.72, new Color(255, 196, 84)).narrowed(pose.atLeast(RankLook.VETERAN))))
                    .stripe(x, 0, z, r, -0.34, -0.24, WRAP);
            if (pose.atLeast(RankLook.VETERAN)) {
                coil(on, -0.36, z - 0.03, 0.57, 0.13);
            }
            if (pose.atLeast(RankLook.SOLDIER)) {
                coil(on, 0.02, z, 0.74, 0.17);
            }
            AffixLooks.onBack(on, pose, new double[] {BACK_AT, 0, z + 0.68}, 0.1, 0.28, 0.34);
            AffixLooks.onHead(on, pose, x - 0.03, 0, z + 0.05, 0.55);
        });
    }

    /** Silk wound once more round a case at {@code x}, {@code r} out from its middle and half {@code wide} along it. */
    private static void coil(BeingSketch on, double x, double z, double r, double wide) {
        double out = r - wide;
        on.bend(new double[] {x, -out, z, wide}, new double[] {x, 0, z + 0.5 * out, wide}, new double[] {x, out, z, wide}, COLLAR, 0, COLLAR)
                .band(WRAP, new double[] {x - 0.04, 0, z}, 0.97 * r, new double[] {x + 0.04, 0, z}, 0.97 * r);
    }

    /** The sting of the hornet inside, broken out of the narrow {@code end} of its case. */
    private static void caseSting(BeingSketch b, BeingPose pose, double[] end) {
        if (!pose.atLeast(RankLook.ELITE)) {
            return;
        }
        double length = pose.ranked(0, 0, 0, 0.55, 0.85);
        b.seated(end[0] - 0.2, 0, end[2], sting -> sting.horn(new double[] {end[0] - 0.05, 0, end[2]}, 0.15,
                new double[] {end[0] - 0.1 - length, 0, end[2] + 0.1}, 0.015, 4, HORN, pose.atLeast(RankLook.CHAMPION) ? 0.4 : 0, GOLD));
    }

    private static double[] between(double[] from, double[] to, double share) {
        return new double[] {from[0] + (to[0] - from[0]) * share, from[1] + (to[1] - from[1]) * share, from[2] + (to[2] - from[2]) * share};
    }

    /** A shell broken open, {@code gone} of the way: its cup stays while two pieces of it tip off to either side. */
    private static void brokenShell(BeingSketch b, double gone, double r, Color shell, Color inside) {
        double off = Math.min(1, gone * 1.6);
        b.ball(0, 0, r * 0.55, r * 0.8, inside)
                .crescent(0, 0, r * 0.7, r, 0, 0, r * 0.7 + r * 0.55, r * 0.72, shell);
        for (int side = -1; side <= 1; side += 2) {
            double y = side * r * (0.7 + 0.8 * off);
            double z = r * (0.5 + 1.1 * (1 - off));
            b.crescent(0.1 * side, y, z, r * 0.5, 0.1 * side, y - side * r * 0.32, z + r * 0.2, r * 0.42, shell);
        }
    }
}
