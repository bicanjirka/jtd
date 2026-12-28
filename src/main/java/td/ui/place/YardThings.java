package td.ui.place;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.Tones;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * What people keep about a house, small, low and flat on the ground, each in cells round the middle of its foot: as they use it, or as it
 * lies once they have fled.
 */
final class YardThings {

    private static final Tones WOOD = new Tones(new Color(0x21160D), new Color(0x32241A), new Color(0x40301F));
    private static final Tones WOOD_GREY = new Tones(new Color(0x1D1612), new Color(0x2B231D), new Color(0x362C25));
    private static final Tones TURF = new Tones(new Color(0x221C0E), new Color(0x2B2A12), new Color(0x323317));
    private static final Color DEEP = new Color(0x110B07);
    private static final Color IRON = new Color(0x35342F);
    private static final Color PAD = new Color(0x213020);
    private static final Color PAD_LIT = new Color(0x293A24);

    private YardThings() {
    }

    private static Tones wood(boolean lives) {
        return lives ? WOOD : WOOD_GREY;
    }

    /** A low fence {@code posts} posts long to the right; one that nobody keeps has lost a length of its rails. */
    static LaidPieces fence(int posts, boolean lives) {
        LaidPieces fence = new LaidPieces();
        Tones wood = wood(lives);
        double apart = 0.27;
        int lost = lives ? posts : posts / 2;
        for (int i = 0; i < posts; i++) {
            double x = i * apart;
            fence.cut(StandingPieces.CAST, x, 0.01, x + 0.13, -0.03, x + 0.17, 0, x + 0.03, 0.04);
            if (i < posts - 1 && i != lost) {
                StandingPieces.beam(fence, wood.shade(), 0.035, x, -0.055, x + apart, -0.055);
                StandingPieces.beam(fence, wood.body(), 0.04, x, -0.135, x + apart, -0.13);
            }
        }
        for (int i = 0; i < posts; i++) {
            double x = i * apart;
            double lean = i == lost ? 0.07 : 0;
            fence.cut(wood.highlight(), x - 0.028, 0.02, x - 0.028 + lean, -0.19, x + lean, -0.21, x + 0.028 + lean, -0.19, x + 0.028, 0.02);
        }
        if (!lives) {
            StandingPieces.beam(fence, StandingPieces.CAST, 0.05, lost * apart + 0.04, 0.12, lost * apart + 0.34, 0.2);
            StandingPieces.beam(fence, wood.body(), 0.045, lost * apart + 0.03, 0.09, lost * apart + 0.33, 0.17);
        }
        return fence;
    }

    /** Logs cut to one length, laid up side by side; the upper ones have rolled off where nobody minds them. */
    static LaidPieces woodpile(boolean lives) {
        LaidPieces pile = new LaidPieces();
        Tones wood = wood(lives);
        pile.lay(SoftShapes.mass(0.05, -0.12, 0.4, 0.2, 0.05, 3), StandingPieces.CAST);
        double[][] logs = lives
                ? new double[][] {{-0.3, -0.24, 0.55, 0}, {-0.33, -0.15, 0.58, 0}, {-0.29, -0.06, 0.55, 0}, {-0.27, 0.03, 0.56, 0}, {-0.25, -0.17, 0.46, 0},
                        {-0.23, -0.08, 0.49, 0}}
                : new double[][] {{-0.3, -0.24, 0.55, 0}, {-0.33, -0.15, 0.58, 0}, {-0.2, -0.03, 0.55, 0.28}, {-0.42, 0.16, 0.5, -0.16}};
        for (double[] log : logs) {
            AffineTransform at = AffineTransform.getTranslateInstance(log[0], log[1]);
            at.rotate(log[3]);
            pile.lay(log(log[2], 0.1, wood), at);
        }
        return pile;
    }

    /** A log from its cut end at 0, 0 to the right. */
    static LaidPieces log(double tall, double wide, Tones wood) {
        LaidPieces log = new LaidPieces();
        log.lay(new Rectangle2D.Double(0, -wide / 2, tall, wide), wood.shade());
        log.lay(new Rectangle2D.Double(0, -wide / 2, tall, wide * 0.55), wood.body());
        log.lay(new Ellipse2D.Double(-wide * 0.35, -wide / 2, wide * 0.7, wide), wood.highlight());
        return log;
    }

    /** A block to split wood on, the axe left in it, or in the grass beside it. */
    static LaidPieces choppingBlock(boolean lives) {
        LaidPieces block = new LaidPieces();
        Tones wood = wood(lives);
        block.lay(new Ellipse2D.Double(-0.12, -0.1, 0.36, 0.17), StandingPieces.CAST);
        block.lay(SoftShapes.oval(0, -0.02, 0.13, 0.085), wood.shade());
        block.lay(new Rectangle2D.Double(-0.13, -0.12, 0.26, 0.1), wood.shade());
        block.lay(new Rectangle2D.Double(-0.13, -0.12, 0.12, 0.13), wood.body());
        block.lay(SoftShapes.oval(0, -0.12, 0.13, 0.08), wood.highlight());
        LaidPieces axe = new LaidPieces();
        StandingPieces.beam(axe, wood.body(), 0.045, 0, 0, 0.3, 0);
        axe.cut(IRON, 0.02, -0.04, 0.12, -0.04, 0.14, 0.12, 0.07, 0.15, 0, 0.12);
        AffineTransform at = AffineTransform.getTranslateInstance(lives ? -0.06 : 0.27, lives ? -0.26 : 0.06);
        at.rotate(lives ? -0.6 : 0.3);
        block.lay(axe, at);
        for (double[] chip : new double[][] {{-0.24, 0.06, 0.5}, {-0.19, 0.13, -0.2}, {0.2, 0.05, 0.9}}) {
            block.lay(FlatShapes.sliver(chip[0], chip[1], chip[0] + 0.1, chip[1] + 0.05 * chip[2], 0.05), wood.body());
        }
        return block;
    }

    /** A barrel on its foot, or on its side with its last water run out. */
    static LaidPieces barrel(boolean lives) {
        LaidPieces barrel = new LaidPieces();
        Tones wood = wood(lives);
        LaidPieces staves = new LaidPieces();
        Path2D.Double body = FlatShapes.smooth(new double[][] {{-0.1, 0}, {-0.14, -0.15}, {-0.1, -0.3}, {0.1, -0.3}, {0.14, -0.15}, {0.1, 0}, {0, 0.035}});
        staves.lay(body, wood.body());
        staves.layWithin(body, new Rectangle2D.Double(0.02, -0.4, 0.2, 0.5), wood.shade());
        staves.layWithin(body, new Rectangle2D.Double(-0.2, -0.09, 0.4, 0.03), DEEP);
        staves.layWithin(body, new Rectangle2D.Double(-0.2, -0.24, 0.4, 0.03), DEEP);
        staves.lay(SoftShapes.oval(0, -0.3, 0.11, 0.055), wood.highlight());
        staves.lay(SoftShapes.oval(0, -0.295, 0.08, 0.036), DEEP);
        if (lives) {
            barrel.lay(new Ellipse2D.Double(-0.1, -0.09, 0.38, 0.16), StandingPieces.CAST);
            barrel.lay(staves, 0, 0);
        } else {
            barrel.lay(SoftShapes.mass(0.36, -0.03, 0.22, 0.09, 0.14, 5), new Color(0x17100A));
            barrel.lay(new Ellipse2D.Double(-0.18, -0.06, 0.42, 0.14), StandingPieces.CAST);
            AffineTransform tipped = AffineTransform.getTranslateInstance(-0.12, -0.05);
            tipped.rotate(1.75);
            barrel.lay(staves, tipped);
        }
        return barrel;
    }

    /** A wicker basket with what was picked in it, or dropped on its side with all of it run out. */
    static LaidPieces basket(boolean lives) {
        LaidPieces basket = new LaidPieces();
        Tones wood = wood(lives);
        Color fruit = new Color(lives ? 0x4B2A1A : 0x3A231A);
        LaidPieces wicker = new LaidPieces();
        wicker.cut(wood.body(), -0.13, -0.13, 0.13, -0.13, 0.09, 0.02, -0.09, 0.02);
        wicker.cut(wood.shade(), 0.03, -0.13, 0.13, -0.13, 0.09, 0.02, 0.02, 0.02);
        wicker.lay(SoftShapes.oval(0, -0.13, 0.14, 0.055), wood.highlight());
        wicker.lay(SoftShapes.oval(0, -0.125, 0.11, 0.036), DEEP);
        basket.lay(new Ellipse2D.Double(-0.1, -0.06, 0.32, 0.12), StandingPieces.CAST);
        if (lives) {
            basket.lay(wicker, 0, 0);
            basket.lay(SoftShapes.mass(0, -0.15, 0.1, 0.05, 0.12, 8), fruit);
        } else {
            AffineTransform tipped = AffineTransform.getTranslateInstance(-0.03, -0.03);
            tipped.rotate(1.35);
            basket.lay(wicker, tipped);
            for (double[] at : new double[][] {{0.21, 0.02}, {0.3, -0.05}, {0.27, 0.08}, {0.43, 0.03}}) {
                basket.lay(SoftShapes.oval(at[0], at[1], 0.035, 0.032), fruit);
            }
        }
        return basket;
    }

    /** Washing on a line between two low posts, {@code wide} apart; left out, it has come down at one end. */
    static LaidPieces washing(double wide, boolean lives) {
        LaidPieces washing = new LaidPieces();
        Tones wood = wood(lives);
        double top = -0.42;
        double slack = lives ? 0.05 : 0.1;
        washing.cut(StandingPieces.CAST, 0, 0.02, 0.2, -0.05, 0.24, -0.02, 0.04, 0.05);
        washing.cut(StandingPieces.CAST, wide, 0.02, wide + 0.2, -0.05, wide + 0.24, -0.02, wide + 0.04, 0.05);
        washing.lay(SoftShapes.mass(wide / 2 + 0.12, 0.04, wide * 0.36, 0.06, 0.1, 12), StandingPieces.CAST);
        double far = lives ? top : -0.06;
        StandingPieces.beam(washing, wood.shade(), 0.02, 0, top, wide * 0.5, (top + far) / 2 + slack);
        StandingPieces.beam(washing, wood.shade(), 0.02, wide * 0.5, (top + far) / 2 + slack, wide, far);
        Color[] cloths = {new Color(lives ? 0x322C26 : 0x2A241F), new Color(lives ? 0x392119 : 0x281D18), new Color(lives ? 0x283130 : 0x212524)};
        double[][] hung = lives ? new double[][] {{0.16, 0.26, 0.3}, {0.47, 0.17, 0.22}, {0.7, 0.24, 0.27}} : new double[][] {{0.1, 0.24, 0.27}};
        for (int i = 0; i < hung.length; i++) {
            double x = hung[i][0] * wide;
            double across = hung[i][1] * wide;
            double y = top + slack * (1 - Math.abs(2 * hung[i][0] + hung[i][1] - 1)) + (far - top) * (hung[i][0] + hung[i][1] / 2);
            washing.cut(cloths[i], x, y, x + across, y, x + across * 0.95, y + hung[i][2], x + across * 0.6, y + hung[i][2] * 0.93, x + across * 0.04,
                    y + hung[i][2] * 1.03);
            washing.cut(Tones.toward(cloths[i], DEEP, 0.35f), x + across * 0.68, y, x + across, y, x + across * 0.95, y + hung[i][2], x + across * 0.76,
                    y + hung[i][2] * 0.96);
        }
        if (!lives) {
            washing.lay(SoftShapes.mass(wide * 0.62, 0.06, 0.17, 0.085, 0.2, 14), cloths[1]);
            washing.lay(SoftShapes.mass(wide * 0.58, 0.04, 0.08, 0.04, 0.2, 15), Tones.toward(cloths[1], DEEP, 0.4f));
        }
        post(washing, wood, 0, top);
        if (lives) {
            post(washing, wood, wide, top);
        } else {
            StandingPieces.beam(washing, wood.body(), 0.055, wide - 0.05, 0, wide + 0.3, 0.1);
        }
        return washing;
    }

    private static void post(LaidPieces onto, Tones wood, double x, double top) {
        onto.cut(wood.body(), x - 0.03, 0.02, x - 0.03, top - 0.04, x + 0.03, top - 0.04, x + 0.03, 0.02);
        onto.cut(wood.highlight(), x - 0.03, 0.02, x - 0.03, top - 0.04, x, top - 0.04, x, 0.02);
    }

    /** A rowing boat seen from above, its bow to the left. */
    static LaidPieces boat(boolean lives) {
        LaidPieces boat = new LaidPieces();
        Tones wood = wood(lives);
        boat.lay(hull(0.03, 0.05, 0.44, 0.17), StandingPieces.CAST);
        boat.lay(hull(0, 0, 0.42, 0.16), wood.highlight());
        Path2D.Double inside = hull(0.02, 0.01, 0.35, 0.115);
        boat.lay(inside, wood.shade());
        boat.layWithin(inside, hull(0.02, 0.05, 0.33, 0.09), wood.body());
        boat.layWithin(inside, new Rectangle2D.Double(-0.1, -0.2, 0.07, 0.4), wood.highlight());
        boat.layWithin(inside, new Rectangle2D.Double(0.16, -0.2, 0.07, 0.4), wood.highlight());
        if (lives) {
            StandingPieces.beam(boat, wood.body(), 0.03, -0.2, -0.06, 0.3, -0.03);
        }
        return boat;
    }

    /** A barrow with a load of cut turf, or tipped over with its load before it. */
    static LaidPieces barrow(boolean lives) {
        LaidPieces barrow = new LaidPieces();
        Tones wood = wood(lives);
        LaidPieces cart = new LaidPieces();
        StandingPieces.beam(cart, wood.shade(), 0.045, 0.02, -0.1, 0.5, -0.2);
        StandingPieces.beam(cart, wood.shade(), 0.045, 0.16, -0.1, 0.2, 0.03);
        cart.cut(wood.body(), -0.26, -0.27, 0.24, -0.25, 0.17, -0.08, -0.13, -0.08);
        cart.cut(wood.highlight(), -0.26, -0.27, 0.24, -0.25, 0.225, -0.215, -0.245, -0.235);
        cart.lay(SoftShapes.oval(-0.24, -0.06, 0.09, 0.09), DEEP);
        cart.lay(SoftShapes.oval(-0.24, -0.06, 0.05, 0.05), wood.body());
        barrow.lay(SoftShapes.oval(0.08, 0.03, 0.36, 0.07), StandingPieces.CAST);
        if (lives) {
            barrow.lay(SoftShapes.mass(-0.02, -0.28, 0.19, 0.09, 0.12, 21), TURF.body());
            barrow.lay(SoftShapes.mass(-0.06, -0.32, 0.1, 0.045, 0.12, 22), TURF.highlight());
            barrow.lay(cart, 0, 0);
        } else {
            barrow.lay(SoftShapes.mass(-0.4, 0.02, 0.2, 0.09, 0.2, 23), TURF.shade());
            AffineTransform tipped = AffineTransform.getTranslateInstance(-0.05, -0.1);
            tipped.rotate(-1.25);
            barrow.lay(cart, tipped);
        }
        return barrow;
    }

    /** An oar from its grip at 0, 0 to the right. */
    static LaidPieces oar(boolean lives) {
        LaidPieces oar = new LaidPieces();
        StandingPieces.beam(oar, wood(lives).body(), 0.03, 0, 0, 0.32, 0);
        oar.lay(FlatShapes.sliver(0.26, 0, 0.5, 0, 0.09), wood(lives).highlight());
        return oar;
    }

    private static Path2D.Double hull(double x, double y, double half, double beam) {
        return FlatShapes.smooth(new double[][] {{x - half, y}, {x - half * 0.55, y - beam * 0.8}, {x + half * 0.2, y - beam}, {x + half * 0.92, y - beam * 0.62},
            {x + half, y}, {x + half * 0.92, y + beam * 0.62}, {x + half * 0.2, y + beam}, {x - half * 0.55, y + beam * 0.8}});
    }

    /** Leaves of water lilies, one large and others beside it. */
    static LaidPieces lilies(int seed) {
        LaidPieces lilies = new LaidPieces();
        double[][] pads = {{0, 0, 0.13}, {0.2, -0.07, 0.085}, {0.15, 0.1, 0.1}, {-0.17, 0.09, 0.07}};
        for (int i = 0; i < pads.length - seed % 2; i++) {
            double r = pads[i][2];
            Area pad = new Area(SoftShapes.oval(pads[i][0], pads[i][1], r, r * 0.68));
            double turn = 2 * Math.PI * Noise.of(seed, i);
            pad.subtract(new Area(FlatShapes.polygon(new double[] {pads[i][0], pads[i][1]},
                    new double[] {pads[i][0] + 2 * r * Math.cos(turn), pads[i][1] + 2 * r * Math.sin(turn)},
                    new double[] {pads[i][0] + 2 * r * Math.cos(turn + 0.5), pads[i][1] + 2 * r * Math.sin(turn + 0.5)})));
            lilies.lay(AffineTransform.getTranslateInstance(0.015, 0.03).createTransformedShape(pad), DEEP);
            lilies.lay(pad, i == 0 ? PAD_LIT : PAD);
        }
        return lilies;
    }
}
