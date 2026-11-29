package td.ui.tower;

import td.ui.paint.Tones;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.tower.TowerFoundations.Build;
import td.ui.tower.TowerFoundations.Life;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

import static td.ui.tower.TowerFoundations.LIFT;
import static td.ui.tower.TowerFoundations.PLINTH_STEP;
import static td.ui.tower.TowerFoundations.STEP_HEIGHT;
import static td.ui.tower.TowerFoundations.alpha;
import static td.ui.tower.TowerFoundations.at;
import static td.ui.tower.TowerFoundations.box;
import static td.ui.tower.TowerFoundations.circ;
import static td.ui.tower.TowerFoundations.colour;
import static td.ui.tower.TowerFoundations.cos;
import static td.ui.tower.TowerFoundations.mix;
import static td.ui.tower.TowerFoundations.mv;
import static td.ui.tower.TowerFoundations.ngon;
import static td.ui.tower.TowerFoundations.open;
import static td.ui.tower.TowerFoundations.plinth;
import static td.ui.tower.TowerFoundations.poly;
import static td.ui.tower.TowerFoundations.sin;

/** The Obelisk's foundation: a menhir with the runes of its look cut into its face. */
final class ObeliskFoundation {

    /** The plane of the menhir's rune face, south of the stone's centre, in cells. */
    private static final double MENHIR_FACE = 0.085;
    /** How far the menhir is thrown sideways at each step of a knell's recoil, from at rest to just rung, in cells. */
    private static final double[] KNELL_SHAKE = {0, -0.005, 0.009, -0.013, 0.016};
    /**
     * How tall a rune is drawn on the face against its width: the face is seen from above, and a rune foreshortened as
     * its wall is would not read.
     */
    private static final double RUNE_SQUASH = 0.75;
    /** The menhir's slices from its foot up: each one's share of the stone's height, its width and its lean. */
    private static final double[] MENHIR_SHARE = {0.34, 0.28, 0.20, 0.11, 0.07};
    private static final double[] MENHIR_TAPER = {1.0, 0.97, 0.92, 0.80, 0.50};
    private static final double[] MENHIR_LEAN = {0, 0.003, 0.007, 0.012, -0.028};

    /** The great rune a menhir carries: one per look of the tower. */
    enum Rune {
        OBELISK,
        BURDEN,
        GRAVITY,
        UMBRA
    }

    private ObeliskFoundation() {
    }

    /** {@code s} scaled by {@code sx, sy} about {@code ax, ay}. */
    private static Shape scaled(Shape s, double sx, double sy, double ax, double ay) {
        AffineTransform t = AffineTransform.getTranslateInstance(ax, ay);
        t.scale(sx, sy);
        t.translate(-ax, -ay);
        return t.createTransformedShape(s);
    }

    /** The menhir's plan at its foot: a rough slab, its south edge straight along the rune face. */
    private static Shape menhirPlan() {
        return poly(-0.110, MENHIR_FACE, -0.125, -0.010, -0.075, -0.080, 0.025, -0.095, 0.100, -0.055, 0.125, 0.020,
                0.105, MENHIR_FACE);
    }

    static double menhirHeight(int tier) {
        return 0.72 + 0.20 * tier;
    }

    /**
     * A menhir: a rough standing stone that narrows and leans as it rises to an uneven top, runes cut into its south
     * face. {@code rune} picks the great rune; lesser ones come with the tiers. A knell throws the stone from side to
     * side as its recoil runs out, more at its top than at its foot.
     */
    static Build obelisk(int tier, TowerPose pose, Rune rune) {
        Tones dark = new Tones(new Color(0x48446c), new Color(0x6a6490), new Color(0xa39ad0));
        Build b = plinth(tier, colour(TowerLook.OBELISK), r -> box(0, 0, r * 1.72, r * 1.72));
        double z = b.top;
        double reach = (b.footprint - PLINTH_STEP * 0.5) * 0.86 - 0.035;
        if (tier == 2) {
            int mark = b.mark();
            for (int i = 0; i < 3; i++) {
                b.solid(at(ngon(0, 0, 5, 0.045, 20 + i * 37), -90 + i * 120, reach * 0.9), STEP_HEIGHT, 0.2, dark);
            }
            b.around(mark);
        }
        if (tier == 3) {
            int mark = b.mark();
            for (int i = 0; i < 8; i++) {
                double a = 22.5 + i * 45;
                double d = reach / Math.max(Math.abs(cos(a)), Math.abs(sin(a))) * 0.93;
                b.solid(mv(ngon(0, 0, 5, 0.042, i * 37), cos(a) * d, sin(a) * d), STEP_HEIGHT, 0.20 + 0.04 * (i % 2),
                        dark);
            }
            b.around(mark);
        }
        double height = menhirHeight(tier);
        double grow = tier == 3 ? 1.12 : 1.0;
        double shake = KNELL_SHAKE[Math.clamp(Math.round(pose.recoil() * 4), 0, 4)];
        double foot = z;
        for (int i = 0; i < MENHIR_SHARE.length; i++) {
            double sway = shake * (i + 1) / MENHIR_SHARE.length;
            Shape slice = scaled(menhirPlan(), MENHIR_TAPER[i] * grow, MENHIR_TAPER[i] * grow, 0, MENHIR_FACE);
            b.solid(mv(slice, MENHIR_LEAN[i] + sway, 0), z, height * MENHIR_SHARE[i], dark);
            z += height * MENHIR_SHARE[i];
        }
        b.top = z;
        runes(b, rune, foot, height, tier, pose, shake);
        return b;
    }

    /** Where the face's middle stands at {@code share} of the menhir's height: it leans as the slices do. */
    private static double faceLean(double share) {
        double from = 0;
        for (int i = 0; i < MENHIR_SHARE.length; i++) {
            if (share <= from + MENHIR_SHARE[i]) {
                return MENHIR_LEAN[Math.min(i, 3)];
            }
            from += MENHIR_SHARE[i];
        }
        return 0;
    }

    /**
     * The runes on the face, from the foot up: a lesser rune from Tier I, the great rune of {@code rune} at mid
     * height, a lesser rune above it from Tier II, a mark near the top at Tier III. Each is cut in screen measures on
     * the face (a line part at height 0), glows, and carries a light that climbs the stone while it idles. A full
     * store brightens every rune; a knell turns them white.
     */
    private static void runes(Build b, Rune rune, double foot, double height, int tier, TowerPose pose,
                              double shake) {
        boolean charged = pose.has(TowerCue.CHARGED);
        Color c = switch (rune) {
            case BURDEN -> new Color(0xc9a56c);
            case GRAVITY -> new Color(0x7d9be6);
            case UMBRA -> new Color(0xbcaaf0);
            case OBELISK -> TowerLooks.tierColor(TowerLook.OBELISK, tier);
        };
        Color ink = mix(c, Color.WHITE, pose.flash() ? 0.85 : charged ? 0.5 : 0.1);
        double[] at = {0.17, 0.42, 0.66, 0.84};
        boolean[] shown = {tier >= 1, true, tier >= 2, tier >= 3};
        for (int i = 0; i < at.length; i++) {
            if (!shown[i]) {
                continue;
            }
            double sway = shake * at[i];
            double x = faceLean(at[i]) + sway;
            double y = MENHIR_FACE - LIFT * (foot + height * at[i]);
            double size = i == 1 ? 1.0 : 0.62;
            double w = 0.020 * size;
            b.glow(x, y, 0.085 * size, 0, alpha(c, pose.flash() ? 1.0 : charged ? 0.9 : 0.45));
            if (!charged && !pose.flash()) {
                b.light(Life.RUNE, x, y, 0, 0.11 * size, c);
            }
            int first = b.mark();
            if (i == 1) {
                greatRune(b, rune, ink, w);
            } else if (i == 0) {
                b.line(open(-0.035, -0.04, 0.02, 0, -0.035, 0.04), 0, ink, w);
            } else if (i == 2) {
                b.line(open(0, -0.045, 0, 0.045), 0, ink, w);
                b.line(open(-0.035, -0.045, 0, -0.005, 0.035, -0.045), 0, ink, w);
            } else {
                b.line(open(-0.03, 0, 0.03, 0), 0, ink, w);
                b.flat(circ(0, -0.035, 0.012), 0, ink);
            }
            AffineTransform place = AffineTransform.getTranslateInstance(x, y);
            place.scale(size, size * RUNE_SQUASH);
            b.place(first, place);
        }
    }

    /** The great rune, drawn about 0,0 before it is placed: the shapes the stone's top carried, a little larger. */
    private static void greatRune(Build b, Rune rune, Color ink, double w) {
        switch (rune) {
            case BURDEN -> {
                b.line(open(-0.06, -0.052, 0.06, -0.052), 0, ink, w);
                b.line(open(-0.052, -0.006, 0, 0.052, 0.052, -0.006), 0, ink, w);
            }
            case GRAVITY -> {
                Path2D.Double spiral = new Path2D.Double();
                for (int i = 0; i <= 24; i++) {
                    double a = i * 30;
                    double r = 0.066 - 0.058 * i / 24.0;
                    if (i == 0) {
                        spiral.moveTo(cos(a) * r, sin(a) * r);
                    } else {
                        spiral.lineTo(cos(a) * r, sin(a) * r);
                    }
                }
                b.line(spiral, 0, ink, w * 0.8);
            }
            case UMBRA -> {
                b.line(circ(0, 0, 0.054), 0, ink, w);
                b.flat(circ(0.016, 0.016, 0.046), 0, new Color(0x2a2540));
            }
            case OBELISK -> {
                b.line(open(0, -0.06, 0, 0.06), 0, ink, w);
                b.line(open(-0.04, -0.016, 0.04, -0.016), 0, ink, w);
            }
        }
    }
}
