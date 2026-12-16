package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.CalderaCrustDraw;
import td.ui.render.CalderaCrustDraw.Layer;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * Paints the plates of crust round the Caldera: slabs of black rock hinged at their foot, molten on the side they turn to
 * it. Closed they are a bud of rock; folded out flat they are a flower of fire.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CalderaCrustArt {

    private static final Color ROCK_DARK = new Color(0x1E171C);
    private static final Color PLATE_LIT = new Color(0x75646A);
    private static final Color ICE_DARK = new Color(0x47627F);
    private static final Color ICE_LIT = new Color(0xD2E8F6);
    private static final Color FIRE = CalderaArt.FIRE;
    private static final Color GOLD = CalderaArt.GOLD;

    /** The slots round it the plates stand in; the one it faces stays empty. */
    private static final int SLOTS = 7;
    private static final double TURN = EnemyEffects.TAU / SLOTS;
    /** The lean of a plate out of the ground, closed and folded out. */
    private static final double CLOSED = Math.toRadians(101);
    private static final double FLAT = Math.toRadians(6);
    /** How far out they are hinged, in radii, and how much farther once they are out. */
    private static final double HINGE = 1.45;
    private static final double HINGE_OUT = 0.15;
    /** The ground's far side is this much flatter than it is wide, and this much of a height shows. */
    private static final double TILT = 0.82;
    private static final double LIFT = 0.62;
    /**
     * A plate's outline from its foot up the right of its ridge, then up the left, both to its tip: how far along it, as
     * a share of its length, and how far aside, in radii.
     */
    private static final double[][][] PLATE = {{{0, 0.54}, {0.5, 0.68}, {0.86, 0.6}, {1, 0.1}},
        {{0, -0.52}, {0.44, -0.62}, {0.78, -0.72}, {0.84, -0.2}, {1, 0.1}}};
    private static final double[][][] FANG = {{{0, 0.52}, {0.4, 0.54}, {0.72, 0.2}, {1, -0.06}},
        {{0, -0.5}, {0.34, -0.58}, {0.62, -0.34}, {1, -0.06}}};
    private static final double PLATE_LENGTH = 1.95;
    private static final double FANG_LENGTH = 2.5;
    /** How far up its inside a plate is molten. */
    private static final double MOLTEN = 0.72;
    /** The vein of lava down its outside: how far up it, and how wide beside the plate. */
    private static final double VEIN = 0.8;
    private static final double VEIN_WIDTH = 0.13;
    /** How brightly the lava under them glows while they are closed. */
    private static final double BANKED = 0.4;

    private CalderaCrustArt() {
    }

    static void paint(Graphics2D g2, CalderaCrustDraw crust) {
        if (crust.layer() != Layer.BEFORE) {
            paintBed(g2, crust);
        }
        // The farthest first: from due north round both ways.
        double north = (-Math.PI / 2 - crust.heading()) / TURN;
        int nearest = (int) Math.round(north);
        int way = north > nearest ? 1 : -1;
        for (int n = 0; n < SLOTS; n++) {
            int slot = Math.floorMod(nearest + (n + 1) / 2 * (n % 2 == 0 ? -way : way), SLOTS);
            double angle = crust.heading() + slot * TURN;
            boolean behind = Math.sin(angle) < 0;
            if (slot != 0 && (crust.layer() == Layer.LYING || behind == (crust.layer() == Layer.BEHIND))) {
                paintPlate(g2, new Plate(crust, slot, angle));
            }
        }
    }

    /** The lava they open on, between them and the boss. */
    private static void paintBed(Graphics2D g2, CalderaCrustDraw crust) {
        double open = Easing.clamp01(crust.open());
        Path2D.Double path = new Path2D.Double();
        for (int slot = 0; slot < SLOTS; slot++) {
            Plate plate = new Plate(crust, slot, crust.heading() + slot * TURN);
            plate.to(path, 0.06, plate.mirrored ? 0.56 : -0.56);
            plate.to(path, 0.06, plate.mirrored ? -0.56 : 0.56);
        }
        path.closePath();
        fill(g2, EnemyEffects.faded(BeingPainter.mix(CalderaArt.EMBER, FIRE, open), (BANKED + (1 - BANKED) * open) * crust.risen() * crust.alpha()), path);
    }

    private static void paintPlate(Graphics2D g2, Plate plate) {
        CalderaCrustDraw crust = plate.crust;
        double open = Easing.clamp01(crust.open());
        Color dark = BeingPainter.mix(ROCK_DARK, ICE_DARK, crust.cold() * 0.7);
        Color lit = BeingPainter.mix(PLATE_LIT, ICE_LIT, crust.cold() * 0.7);
        boolean isMolten = plate.showsInside();
        if (!isMolten) {
            fill(g2, BeingPainter.mix(CalderaArt.EMBER, FIRE, crust.erupted() ? 0.8 : 0.1 + 0.5 * open), plate.whole(1.1));
        }
        for (int half = 0; half < 2; half++) {
            fill(g2, BeingPainter.mix(dark, lit, plate.light(half, isMolten)), plate.half(half, 1, 1));
            if (isMolten) {
                boolean away = half == 0 == Math.cos(plate.angle) > 0;
                fill(g2, away ? BeingPainter.mix(CalderaArt.EMBER, FIRE, 0.3 + 0.7 * open) : BeingPainter.mix(FIRE, GOLD, 0.8 * open), plate.half(half, MOLTEN, 0.84));
            } else {
                fill(g2, half == 0 ? CalderaArt.EMBER : crust.erupted() ? FIRE : dark, plate.half(half, VEIN, VEIN_WIDTH));
            }
        }
    }

    private static void fill(Graphics2D g2, Color color, Path2D path) {
        g2.setColor(color);
        g2.fill(path);
    }

    /** One plate, which faces {@code angle}. */
    private static final class Plate {

        private final CalderaCrustDraw crust;
        private final double angle;
        private final boolean mirrored;
        private final double lean;
        private final double length;
        private final double hinge;

        Plate(CalderaCrustDraw crust, int slot, double angle) {
            this.crust = crust;
            this.angle = angle;
            this.mirrored = slot % 2 == 1;
            double uneven = Math.sin(slot * 2.4);
            this.lean = CLOSED + (FLAT - CLOSED) * crust.open() + 0.07 * uneven;
            this.length = crust.radius() * (crust.erupted() ? FANG_LENGTH : PLATE_LENGTH) * (1 + 0.18 * uneven) * crust.risen();
            this.hinge = crust.radius() * (HINGE + HINGE_OUT * crust.open());
        }

        /** Whether the eye sees the side it turns to the boss. */
        boolean showsInside() {
            return Math.cos(this.lean) * 0.8 - Math.sin(this.lean) * Math.sin(this.angle) * 0.6 > 0;
        }

        /** How brightly a half of it is lit from over the eye's left, 0 to 1. */
        double light(int half, boolean inside) {
            int side = half == 0 == this.mirrored ? -1 : 1;
            double out = (inside ? -1 : 1) * Math.sin(this.lean);
            double up = (inside ? 1 : -1) * Math.cos(this.lean);
            double x = Math.cos(this.angle) * out - Math.sin(this.angle) * side * 0.45;
            double y = Math.sin(this.angle) * out + Math.cos(this.angle) * side * 0.45;
            return Easing.clamp01(0.42 - 0.5 * x + 0.1 * y + 0.35 * up);
        }

        /** Its outline, {@code by} as large as it is. */
        Path2D.Double whole(double by) {
            Path2D.Double path = new Path2D.Double();
            double[][] right = this.outline(0);
            double[][] left = this.outline(1);
            for (double[] corner : right) {
                this.to(path, 0.5 + (corner[0] - 0.5) * by, corner[1] * by);
            }
            for (int i = left.length - 2; i >= 0; i--) {
                this.to(path, 0.5 + (left[i][0] - 0.5) * by, left[i][1] * by);
            }
            path.closePath();
            return path;
        }

        /** The right half of it, 0, or the left, 1, {@code tall} and {@code wide} as large as it is. */
        Path2D.Double half(int half, double tall, double wide) {
            Path2D.Double path = new Path2D.Double();
            this.to(path, 0, 0);
            for (double[] corner : this.outline(half)) {
                this.to(path, corner[0] * tall, corner[1] * wide);
            }
            path.closePath();
            return path;
        }

        private double[][] outline(int half) {
            return (this.crust.erupted() ? FANG : PLATE)[half];
        }

        /** On to the point {@code along} it, as a share of its length, and {@code across} it, in radii. */
        void to(Path2D path, double along, double across) {
            double out = this.hinge + along * this.length * Math.cos(this.lean);
            double up = along * this.length * Math.sin(this.lean);
            double aside = (this.mirrored ? -across : across) * this.crust.radius() * this.crust.risen();
            FlatShapes.to(path, this.crust.x() + Math.cos(this.angle) * out - Math.sin(this.angle) * aside,
                    this.crust.y() + (Math.sin(this.angle) * out + Math.cos(this.angle) * aside) * TILT - up * LIFT);
        }
    }
}
