package td.ui.place;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.Tones;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** What lies on the open land: hay, flowers, stones, what soldiers and those who fled left by a road; in cells round the middle of its foot. */
final class FieldThings {

    private static final Tones STRAW = new Tones(new Color(0x271D0D), new Color(0x382B12), new Color(0x403216));
    private static final Tones STRAW_GREY = new Tones(new Color(0x211A12), new Color(0x2B241A), new Color(0x332B20));
    private static final Tones CLOTH = new Tones(new Color(0x211A17), new Color(0x342A24), new Color(0x3D322B));
    private static final Tones WOOD = new Tones(new Color(0x1D140D), new Color(0x2F2318), new Color(0x3A2C1F));
    private static final Tones GRAIN = new Tones(new Color(0x31280D), new Color(0x43360F), new Color(0x4A3D13));
    private static final Tones ROCK = new Tones(new Color(0x181717), new Color(0x292827), new Color(0x302F2E));
    private static final Color DARK = new Color(0x130D08);
    private static final Color ASH = new Color(0x2E2A26);
    private static final Color STALK = new Color(0x272D12);
    private static final Color STALK_DRY = new Color(0x27241A);

    private FieldThings() {
    }

    /** A cock of hay, or what the rain has left of it. */
    static LaidPieces haycock(double size, boolean lives, int seed) {
        LaidPieces hay = new LaidPieces();
        Tones straw = lives ? STRAW : STRAW_GREY;
        double tall = lives ? size * 1.15 : size * 0.6;
        double wide = lives ? size : size * 1.2;
        hay.lay(SoftShapes.oval(wide * 0.35, 0, wide * 1.1, size * 0.33), StandingPieces.CAST);
        Path2D.Double body = LaidPieces.outline(-wide * 1.08, 0.04, -wide * 0.86, -tall * 0.42, -wide * 0.5, -tall * 0.86, -wide * 0.08, -tall * 1.05, wide * 0.4,
                -tall * 0.86, wide * 0.82, -tall * 0.4, wide * 1.06, 0.03, wide * 0.7, 0.01, wide * 0.45, wide * 0.2, wide * 0.1, wide * 0.1, -wide * 0.3, wide * 0.22, -wide * 0.62,
                wide * 0.08);
        hay.lay(body, straw.body());
        hay.layWithin(body, LaidPieces.outline(-wide * 0.08, -tall * 1.1, wide * 1.2, -tall, wide * 1.2, wide * 0.3, wide * 0.3, wide * 0.3, wide * 0.42, -tall * 0.35), straw.shade());
        hay.layWithin(body, LaidPieces.outline(-wide * 0.5, -tall * 0.86, -wide * 0.08, -tall * 1.05, -wide * 0.22, -tall * 0.45, -wide * 0.62, -tall * 0.12, -wide * 0.8,
                -tall * 0.4), straw.highlight());
        if (seed % 2 == 0) {
            StandingPieces.beam(hay, WOOD.highlight(), 0.035, wide * 0.5, -tall * 0.95, wide * 1.15, 0.1);
        }
        return hay;
    }

    /** One stand of flowers, all of a kind: a cushion of leaves that bloom has spread over from one side, in one mass or in two; {@code lives}, or withered. */
    static LaidPieces flowers(double size, Color fresh, boolean lives, int seed) {
        LaidPieces flowers = new LaidPieces();
        Color leaves = lives ? STALK : STALK_DRY;
        Color bloom = lives ? fresh : Tones.toward(fresh, STALK_DRY, 0.6f);
        double side = seed % 2 == 0 ? size : -size;
        flowers.lay(SoftShapes.oval(size * 0.12, size * 0.1, size * 1.05, size * 0.34), StandingPieces.CAST);
        flowers.lay(SoftShapes.mass(0, -size * 0.1, size, size * 0.46, 0.18, seed), leaves);
        flowers.lay(SoftShapes.mass(side * 0.2, -size * 0.22, size * 0.62, size * 0.27, 0.26, seed + 1), Tones.toward(bloom, leaves, 0.45f));
        flowers.lay(SoftShapes.mass(side * 0.28, -size * 0.32, size * 0.4, size * 0.17, 0.26, seed + 2), bloom);
        if (seed % 3 != 0) {
            flowers.lay(SoftShapes.mass(-side * 0.55, -size * 0.12, size * 0.24, size * 0.13, 0.2, seed + 3), Tones.toward(bloom, leaves, 0.2f));
        }
        return flowers;
    }

    /** A small skep on a bench of its own, or knocked off it. */
    static LaidPieces smallHive(boolean lives) {
        LaidPieces stand = new LaidPieces();
        Tones straw = lives ? STRAW : STRAW_GREY;
        stand.lay(SoftShapes.oval(0.08, 0.02, 0.32, 0.09), StandingPieces.CAST);
        StandingPieces.beam(stand, WOOD.shade(), 0.05, -0.17, -0.08, -0.17, 0.05);
        StandingPieces.beam(stand, WOOD.shade(), 0.05, 0.17, -0.08, 0.17, 0.05);
        StandingPieces.beam(stand, WOOD.highlight(), 0.065, -0.25, -0.1, 0.25, -0.1);
        LaidPieces skep = new LaidPieces();
        Path2D.Double dome = FlatShapes.smooth(new double[][] {{-0.18, 0}, {-0.17, -0.16}, {-0.09, -0.29}, {0.09, -0.29}, {0.17, -0.16}, {0.18, 0}, {0, 0.025}});
        skep.lay(dome, straw.body());
        skep.layWithin(dome, new Rectangle2D.Double(0.05, -0.4, 0.3, 0.5), straw.shade());
        skep.layWithin(dome, new Rectangle2D.Double(-0.3, -0.12, 0.6, 0.025), straw.shade());
        skep.layWithin(dome, new Rectangle2D.Double(-0.3, -0.21, 0.6, 0.025), straw.shade());
        skep.cut(DARK, -0.08, 0.02, -0.08, -0.04, -0.05, -0.065, -0.01, -0.04, -0.01, 0.02);
        AffineTransform at = AffineTransform.getTranslateInstance(lives ? 0 : 0.42, lives ? -0.13 : 0.03);
        at.rotate(lives ? 0 : 1.9);
        stand.lay(skep, at);
        return stand;
    }

    /** Where soldiers have rested: a dead fire between two logs to sit on, and a blanket rolled up; {@code fresh}, or trodden apart. */
    static LaidPieces campsite(boolean fresh) {
        LaidPieces camp = new LaidPieces();
        camp.lay(SoftShapes.mass(0, 0, 0.25, 0.16, 0.3, 71), DARK);
        camp.lay(SoftShapes.mass(-0.02, 0.01, 0.17, 0.1, 0.2, 72), ASH);
        StandingPieces.beam(camp, WOOD.shade(), 0.06, -0.24, 0.07, 0.02, -0.01);
        StandingPieces.beam(camp, WOOD.body(), 0.05, 0.03, -0.17, 0.09, 0.02);
        StandingPieces.beam(camp, WOOD.shade(), 0.05, 0.08, 0.03, 0.27, 0.1);
        double[][] logs = fresh ? new double[][] {{-0.42, -0.24, 0.52, -0.2}, {-0.28, 0.34, 0.6, 0.08}} : new double[][] {{-0.6, -0.16, 0.52, -0.9}, {-0.2, 0.37, 0.6, 0.3}};
        for (double[] log : logs) {
            AffineTransform at = AffineTransform.getTranslateInstance(log[0], log[1]);
            at.rotate(log[3]);
            camp.lay(FlatShapes.polygon(new double[] {log[0] + 0.05, log[1] + 0.04}, new double[] {log[0] + log[2] + 0.06, log[1] + 0.04 + log[2] * Math.sin(log[3])},
                    new double[] {log[0] + log[2] + 0.04, log[1] + 0.13 + log[2] * Math.sin(log[3])}, new double[] {log[0] + 0.05, log[1] + 0.12}), StandingPieces.CAST);
            camp.lay(YardThings.log(log[2], 0.13, WOOD), at);
        }
        if (fresh) {
            camp.lay(bundle(false), 0.52, 0.02);
        }
        return camp;
    }

    /** A bundle tied up to be carried, or a blanket rolled up. */
    static LaidPieces bundle(boolean tied) {
        LaidPieces bundle = new LaidPieces();
        bundle.lay(SoftShapes.oval(0.05, 0.01, 0.2, 0.07), StandingPieces.CAST);
        if (tied) {
            Path2D.Double sack = FlatShapes.smooth(new double[][] {{-0.16, -0.02}, {-0.13, -0.14}, {-0.03, -0.2}, {0.05, -0.2}, {0.14, -0.13}, {0.16, -0.01}, {0, 0.04}});
            bundle.lay(sack, CLOTH.body());
            bundle.layWithin(sack, LaidPieces.outline(0.03, -0.3, 0.3, -0.3, 0.3, 0.1, 0.02, 0.1, 0.07, -0.08), CLOTH.shade());
            bundle.cut(CLOTH.highlight(), -0.04, -0.18, -0.09, -0.27, 0.02, -0.3, 0.1, -0.24, 0.05, -0.18);
            bundle.cut(CLOTH.shade(), -0.06, -0.205, 0.065, -0.205, 0.055, -0.175, -0.05, -0.175);
        } else {
            bundle.lay(new RoundRectangle2D.Double(-0.17, -0.12, 0.34, 0.15, 0.1, 0.1), CLOTH.body());
            bundle.lay(new Rectangle2D.Double(-0.13, -0.045, 0.26, 0.055), CLOTH.shade());
            bundle.lay(SoftShapes.oval(-0.15, -0.045, 0.045, 0.075), CLOTH.highlight());
            bundle.lay(new Rectangle2D.Double(0.03, -0.12, 0.035, 0.15), DARK);
        }
        return bundle;
    }

    /** A cartwheel lost on the way, two of its spokes gone. */
    static LaidPieces wheel() {
        LaidPieces wheel = new LaidPieces();
        double wide = 0.2;
        double tall = 0.13;
        Area rim = new Area(SoftShapes.oval(0, 0, wide, tall));
        rim.subtract(new Area(SoftShapes.oval(0, 0, wide - 0.05, tall - 0.04)));
        rim.subtract(new Area(FlatShapes.polygon(new double[] {0, 0}, new double[] {0.3, 0.02}, new double[] {0.3, 0.2}, new double[] {0.12, 0.2})));
        wheel.lay(AffineTransform.getTranslateInstance(0.03, 0.045).createTransformedShape(rim), StandingPieces.CAST);
        for (double angle : new double[] {0.35, 1.75, 2.8, 3.9, 5}) {
            StandingPieces.beam(wheel, WOOD.body(), 0.035, 0, 0, Math.cos(angle) * wide * 0.85, Math.sin(angle) * tall * 0.85);
        }
        wheel.lay(rim, WOOD.highlight());
        wheel.lay(SoftShapes.oval(0, 0, 0.045, 0.034), WOOD.shade());
        return wheel;
    }

    /** Stones that have rolled down from a peak, the largest nearest to it. */
    static LaidPieces scree(int count, int seed) {
        LaidPieces scree = new LaidPieces();
        double[][] each = {{0, 0, 0.24}, {0.36, 0.1, 0.13}, {-0.32, 0.14, 0.1}, {0.13, 0.27, 0.085}, {0.62, 0.02, 0.07}};
        for (int i = 0; i < count; i++) {
            scree.lay(WoodThings.boulder(each[i][2], false, seed + i), each[i][0], each[i][1]);
        }
        return scree;
    }

    /** A flat piece of rock that shows through the grass, {@code wide} to its sides. */
    static LaidPieces slab(double wide, int seed) {
        LaidPieces slab = new LaidPieces();
        double skew = wide * 0.4 * (Noise.of(seed, 1) - 0.5);
        double[] top = {-wide, -wide * 0.1, -wide * 0.55 + skew, -wide * 0.42, wide * 0.35 + skew, -wide * 0.46, wide, -wide * 0.16, wide * 0.72, wide * 0.18, -wide * 0.3,
            wide * 0.26};
        slab.lay(AffineTransform.getTranslateInstance(0.02, wide * 0.17).createTransformedShape(LaidPieces.outline(top)), ROCK.shade());
        slab.cut(ROCK.body(), top);
        slab.cut(ROCK.highlight(), -wide, -wide * 0.1, -wide * 0.55 + skew, -wide * 0.42, wide * 0.35 + skew, -wide * 0.46, -wide * 0.1, -wide * 0.12);
        return slab;
    }

    /** A handcart fallen over on its side, one wheel off, its shafts on the ground. */
    static LaidPieces handcart() {
        LaidPieces cart = new LaidPieces();
        cart.lay(SoftShapes.mass(0.08, 0.07, 0.46, 0.13, 0.06, 74), StandingPieces.CAST);
        StandingPieces.beam(cart, WOOD.highlight(), 0.04, -0.2, -0.24, -0.62, -0.42);
        StandingPieces.beam(cart, WOOD.body(), 0.04, -0.24, -0.04, -0.68, -0.18);
        cart.cut(WOOD.shade(), -0.28, 0.03, -0.24, -0.3, 0.3, -0.36, 0.36, 0.0, 0.3, 0.07);
        cart.cut(WOOD.body(), -0.28, 0.03, -0.24, -0.3, 0.3, -0.36, 0.34, -0.04);
        cart.cut(WOOD.shade(), -0.27, -0.09, -0.265, -0.115, 0.325, -0.165, 0.33, -0.14);
        cart.cut(WOOD.shade(), -0.255, -0.2, -0.25, -0.225, 0.31, -0.28, 0.315, -0.255);
        cart.cut(WOOD.highlight(), -0.24, -0.3, 0.3, -0.36, 0.305, -0.32, -0.235, -0.26);
        StandingPieces.beam(cart, WOOD.shade(), 0.045, 0.04, -0.16, 0.12, -0.5);
        cart.lay(SoftShapes.oval(0.12, -0.5, 0.15, 0.06), WOOD.highlight());
        cart.lay(SoftShapes.oval(0.12, -0.495, 0.11, 0.035), WOOD.shade());
        return cart;
    }

    /** Two sheaves of cut grain, leaning together or one of them fallen. */
    static LaidPieces sheaves(boolean lives) {
        LaidPieces sheaves = new LaidPieces();
        Tones straw = lives ? GRAIN : STRAW_GREY;
        sheaves.lay(SoftShapes.oval(0.08, 0.01, 0.26, 0.07), StandingPieces.CAST);
        double[][] each = lives ? new double[][] {{-0.1, 0, 0.16}, {0.12, 0.03, -0.14}} : new double[][] {{-0.12, 0, 0.1}, {0.36, -0.02, -1.4}};
        for (double[] one : each) {
            LaidPieces sheaf = new LaidPieces();
            sheaf.cut(straw.body(), -0.1, 0.01, -0.035, -0.16, -0.1, -0.3, -0.02, -0.34, 0.1, -0.29, 0.035, -0.16, 0.1, 0.01, 0, 0.03);
            sheaf.cut(straw.shade(), 0.01, -0.33, 0.1, -0.29, 0.035, -0.16, 0.1, 0.01, 0.02, 0.025, 0.012, -0.16);
            sheaf.cut(straw.highlight(), -0.1, -0.3, -0.02, -0.34, 0.02, -0.33, -0.012, -0.18);
            sheaf.cut(WOOD.shade(), -0.042, -0.18, 0.042, -0.18, 0.04, -0.145, -0.04, -0.145);
            AffineTransform at = AffineTransform.getTranslateInstance(one[0], one[1]);
            at.rotate(one[2]);
            sheaves.lay(sheaf, at);
        }
        return sheaves;
    }
}
