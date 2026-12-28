package td.ui.place;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.QueenAmber;
import td.ui.paint.Tones;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The queen's chamber: the Warden's own amber, as large as her cell, with her in it until the last round. Sealed, it is a
 * wall somebody comes up to and stands before; open, the brood comes out of the hole in its near side.
 */
final class HiveAmber {

    /** In cells: how far it reaches, how far up the screen its height shows, and where the middle of its foot lies over its near edge. */
    private static final double REACH = 0.97;
    private static final double LIFT = 0.56;
    private static final double MIDDLE = -1.02;
    private static final double QUEEN = 0.94;
    private static final double ASLANT = 0.5;
    /** Her legs on one side, down along her from where each begins: how far out and down its knee lies, and its foot. */
    private static final double[][] LEGS = {{-0.05, 0.42, -0.22, 0.56, -0.44}, {0.02, 0.5, 0.0, 0.72, -0.1}};
    /** How much of her the amber before her hides. */
    private static final double CLOUDED = 0.42;
    private static final Look SEALED = new Look(new Planes(new Color(0x544934), new Color(0x483B24), new Color(0x372817), new Color(0x23160C)),
            new Color(0x260C08), new Color(0x877043), new Hole(new Color(0x483B24), new Color(0x0D0703)));
    private static final Look WOKEN = new Look(new Planes(new Color(0x8A6A2C), new Color(0x7A5419), new Color(0x633B06), new Color(0x3E1F03)),
            new Color(0x4A1408), new Color(0xB08A40), new Hole(new Color(0x7A5419), new Color(0x271304)));
    private static final Look BURNING = new Look(new Planes(new Color(0xB48F42), new Color(0x9E6F20), new Color(0x804E08), new Color(0x522A04)),
            new Color(0x5E170B), new Color(0xD9B25C), new Hole(new Color(0x9E6F20), new Color(0x341A05)));
    private static final Look SPENT = new Look(new Planes(new Color(0x4A3A22), new Color(0x3B2A14), new Color(0x2C1C0C), new Color(0x1B0F06)),
            new Color(0x1B0F06), new Color(0x1B0F06), new Hole(new Color(0x8A6426), new Color(0x221308)));
    /** The hole, as corners across and up from the middle of the lump's foot, in cells. */
    private static final double[] MOUTH = {0.27, 0.95, 0.2, 0.5, 0.3, 0.12, 0.52, -0.1, 0.8, -0.14, 1.2, -0.2, 1.2, 0.95};
    /** The same of the shell she has broken out of. */
    private static final double[] BROKEN = {0.27, 0.95, 0.14, 0.5, -0.12, 0.34, -0.3, 0.02, -0.12, -0.24, -0.2, -0.52, 0.14, -0.66, 0.36, -0.46, 1.2, -0.4, 1.2, 0.95};

    /** The hole of the woken amber, whole. */
    private static final LaidPieces OPENED = hollow(cut(hole(MOUTH)), WOKEN);
    /** Where in the hole its plug bursts from, in cells from the middle of the foot. */
    private static final double BURST_X = 0.62;
    private static final double BURST_Y = MIDDLE + 0.36;
    /** In seconds: how long the splinters of the plug fly and lie. */
    private static final double FLY = 0.55;
    private static final double LIE = 0.9;
    private static final int SPLINTERS = 5;

    private HiveAmber() {
    }

    private static Area hole(double[] corners) {
        Area hole = new Area(LaidPieces.outline(corners));
        hole.transform(AffineTransform.getTranslateInstance(0, MIDDLE));
        return hole;
    }

    /** What {@code hole} takes of the lump. */
    private static Area cut(Area hole) {
        Area cut = new Area(hole);
        cut.intersect(whole());
        return cut;
    }

    /** What is seen in {@code cut}: how thick the amber is, in the far side of the hole, and the dark behind. */
    private static LaidPieces hollow(Area cut, Look look) {
        LaidPieces hollow = new LaidPieces();
        hollow.lay(cut, look.hole().edge());
        hollow.layWithin(cut, cut.createTransformedArea(AffineTransform.getTranslateInstance(0.09, 0.07)), look.planes().shade());
        hollow.layWithin(cut, cut.createTransformedArea(AffineTransform.getTranslateInstance(0.19, 0.16)), look.hole().dark());
        return hollow;
    }

    /**
     * Paints the hole {@code open} of the way over the plug of dull wax still in it, and the splinters of that which burst
     * out {@code since} seconds ago; {@code g} draws from the middle of the lump's foot.
     */
    static void burst(Graphics2D g, double open, double since) {
        if (since < 0) {
            return;
        }
        double[][] corners = new double[12][];
        for (int i = 0; i < corners.length; i++) {
            double angle = 2 * Math.PI * i / corners.length;
            double out = 1.1 * open * (i % 2 == 0 ? 1 : 0.6 + 0.4 * open);
            corners[i] = new double[] {BURST_X + Math.cos(angle) * out, BURST_Y + Math.sin(angle) * out};
        }
        LaidPieces hole = new LaidPieces();
        hole.layWithin(FlatShapes.polygon(corners), OPENED);
        hole.paint(g);
        for (int i = 0; i < SPLINTERS; i++) {
            splinter(g, i, since);
        }
    }

    /** One flat splinter, thrown out before the hole, that turns as it flies, lies a moment and sinks into the ground. */
    private static void splinter(Graphics2D g, int i, double since) {
        double way = Math.min(1, since / FLY);
        double size = (0.1 + 0.07 * Noise.of(i, 811)) * (1 - Easing.inOut((since - LIE) / 0.7));
        if (size <= 0.005) {
            return;
        }
        double angle = -0.5 + 1.9 * (i + 0.6 * Noise.of(i, 812)) / SPLINTERS;
        double out = (0.45 + 0.7 * Noise.of(i, 813)) * Easing.out(way);
        double x = BURST_X + Math.cos(angle) * out;
        double y = BURST_Y + 0.2 + Math.sin(angle) * out * 0.8 - (0.3 + 0.35 * Noise.of(i, 814)) * 4 * way * (1 - way) * 0.8;
        double turn = 5 * Noise.of(i, 815) + 4 * Easing.out(way);
        double[][] corners = new double[4][];
        for (int k = 0; k < corners.length; k++) {
            double round = turn + k * Math.PI / 2;
            corners[k] = new double[] {x + Math.cos(round) * size * (k % 2 == 0 ? 1.3 : 0.7), y + Math.sin(round) * size * 0.8};
        }
        g.setColor(i % 3 == 0 ? SEALED.planes().light() : WOKEN.planes().body());
        g.fill(FlatShapes.polygon(corners));
        g.setColor(WOKEN.planes().top());
        g.fill(FlatShapes.polygon(corners[0], corners[1], new double[] {x, y}));
    }

    /** The tones of the lump: of its flat top, its lit planes, its others and those in shade. */
    private record Planes(Color top, Color light, Color body, Color shade) {

        Planes toward(Planes other, float share) {
            return new Planes(Tones.toward(this.top, other.top, share), Tones.toward(this.light, other.light, share),
                    Tones.toward(this.body, other.body, share), Tones.toward(this.shade, other.shade, share));
        }
    }

    /** The hole in it: the edge, which shows how thick the amber is, and the dark behind. */
    private record Hole(Color edge, Color dark) {

        Hole toward(Hole other, float share) {
            return new Hole(Tones.toward(this.edge, other.edge, share), Tones.toward(this.dark, other.dark, share));
        }
    }

    /** The lump, in it her body and her crown, and its hole. */
    private record Look(Planes planes, Color queen, Color crown, Hole hole) {

        Look toward(Look other, float share) {
            return new Look(this.planes.toward(other.planes, share), Tones.toward(this.queen, other.queen, share),
                    Tones.toward(this.crown, other.crown, share), this.hole.toward(other.hole, share));
        }
    }

    /** What has become of it: whether {@code she} is in it, and how far it {@code glows} of the most it does. */
    record State(Shell shell, boolean she, float glows) {

        static final State SEALED = new State(Shell.SEALED, true, 0);
        static final State SPENT = new State(Shell.BROKEN, false, 0);

        /** Open with her in it, glowing as far as {@code glows} says. */
        static State glowing(float glows) {
            return new State(Shell.OPEN, true, glows);
        }

        /** The same as she has just stepped out of it. */
        State withoutHer() {
            return new State(this.shell, false, this.glows);
        }

        private Look look() {
            return switch (this.shell) {
                case SEALED -> HiveAmber.SEALED;
                case OPEN -> WOKEN.toward(BURNING, this.glows);
                case BROKEN -> HiveAmber.SPENT;
            };
        }
    }

    /** The lump whole, with the hole in its near side, or dull and broken open. */
    private enum Shell {
        SEALED,
        OPEN,
        BROKEN
    }

    static StandingPieces of(State state) {
        StandingPieces amber = new StandingPieces();
        amber.castRound(0.12, MIDDLE + 0.34, 1.04, 0.62);
        Look look = state.look();
        LaidPieces lump = lump(look, state);
        if (state.shell() == Shell.SEALED) {
            amber.back().lay(lump, 0, 0);
            return amber;
        }
        Area hole = hole(state.shell() == Shell.BROKEN ? BROKEN : MOUTH);
        amber.back().lay(hollow(cut(hole), look), 0, 0);
        lump.layInto(amber.front(), hole);
        return amber;
    }

    private static LaidPieces lump(Look look, State state) {
        LaidPieces lump = new LaidPieces();
        Area whole = whole();
        lump.lay(whole, look.planes().body());
        boolean dull = state.shell() == Shell.BROKEN;
        double clouded = dull ? 1 : CLOUDED;
        if (state.she()) {
            queen(lump, look);
        }
        for (int band = 0; band < QueenAmber.BANDS; band++) {
            // The three sides toward the viewer, the left of them in the light.
            for (int side = 0; side < QueenAmber.SIDES / 2; side++) {
                lump.lay(plane(band, side), ColorAlpha.faded(tone(look.planes(), band, side), clouded));
            }
        }
        lump.layWithin(whole, plane(1, 3), ColorAlpha.faded(look.planes().light(), clouded));
        lump.layWithin(whole, plane(2, 3), ColorAlpha.faded(look.planes().top(), clouded));
        lump.layWithin(whole, plane(2, 5), ColorAlpha.faded(look.planes().shade(), clouded));
        lump.lay(top(), ColorAlpha.faded(look.planes().top(), dull ? 1 : 0.5));
        return lump;
    }

    /** All the lump hides. */
    private static Area whole() {
        Area whole = new Area(top());
        for (int band = 0; band < QueenAmber.BANDS; band++) {
            for (int side = 0; side < QueenAmber.SIDES; side++) {
                whole.add(new Area(plane(band, side)));
            }
        }
        return whole;
    }

    /** The planes are lighter the higher they lie and the further to the left. */
    private static Color tone(Planes planes, int band, int side) {
        return switch (side + band) {
            case 0, 1 -> planes.shade();
            case 2 -> planes.body();
            case 3 -> planes.light();
            default -> planes.top();
        };
    }

    private static Shape plane(int band, int side) {
        double[][] corners = {at(band, side), at(band, side + 1), at(band + 1, side + 1), at(band + 1, side)};
        return LaidPieces.outline(corners[0][0], corners[0][1], corners[1][0], corners[1][1], corners[2][0], corners[2][1], corners[3][0], corners[3][1]);
    }

    private static Shape top() {
        double[] corners = new double[2 * QueenAmber.SIDES];
        for (int side = 0; side < QueenAmber.SIDES; side++) {
            System.arraycopy(at(QueenAmber.BANDS, side), 0, corners, 2 * side, 2);
        }
        return LaidPieces.outline(corners);
    }

    private static double[] at(int level, int side) {
        double[] corner = QueenAmber.corner(level, side);
        return new double[] {corner[0] * REACH, MIDDLE + (corner[1] - LIFT * corner[2]) * REACH};
    }

    /** She as she lies in it, aslant, her head away from the viewer: all in one tone but her crown, so she is told by her shape. */
    private static void queen(LaidPieces onto, Look look) {
        LaidPieces her = new LaidPieces();
        Color wing = Tones.toward(look.queen(), look.planes().body(), 0.45f);
        Color band = Tones.toward(look.queen(), look.planes().shade(), 0.6f);
        for (int side = -1; side <= 1; side += 2) {
            for (double[] leg : LEGS) {
                StandingPieces.beam(her, look.queen(), 0.045, 0, leg[0], side * leg[1], leg[2]);
                StandingPieces.beam(her, look.queen(), 0.035, side * leg[1], leg[2], side * leg[3], leg[4]);
            }
            her.lay(half(QueenAmber.wing(), side * 0.95, false), wing);
        }
        Shape body = half(QueenAmber.body(), 1, true);
        her.lay(body, look.queen());
        for (double at : new double[] {0.34, 0.54}) {
            her.layWithin(body, LaidPieces.outline(-1, at, 1, at, 1, at + 0.06, -1, at + 0.06), band);
        }
        her.lay(half(QueenAmber.crown(), 1, true), look.crown());
        AffineTransform lying = AffineTransform.getTranslateInstance(-0.1, MIDDLE - 0.36);
        lying.rotate(ASLANT);
        lying.scale(QUEEN, QUEEN);
        onto.lay(her, lying);
    }

    /** The shape whose one side is {@code outline}, {@code out} times as far out from the middle of her, on both sides if it is {@code whole}. */
    private static Shape half(List<double[]> outline, double out, boolean whole) {
        List<double[]> round = new ArrayList<>(outline);
        if (whole) {
            outline.reversed().forEach(p -> round.add(new double[] {p[0], -p[1]}));
        }
        Path2D.Double shape = new Path2D.Double();
        for (double[] p : round) {
            FlatShapes.to(shape, out * p[1], -p[0]);
        }
        shape.closePath();
        return shape;
    }
}
