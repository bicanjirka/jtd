package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.enemy.RegrowthTailShape.Build;
import td.ui.enemy.RegrowthTailShape.Way;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.EnemyLook;
import td.ui.render.RegrowthBossDraw;
import td.ui.render.RegrowthCordDraw;
import td.ui.render.RegrowthDraw;
import td.ui.render.RegrowthLaneDraw;
import td.ui.render.RegrowthTailsDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Paints what the Regrowth has round it: its tails, and its moments. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RegrowthArt {

    static final Color NEW = new Color(0xC6EC3A);
    static final Color RAW = new Color(0x7FA022);
    static final Color DRY = new Color(0x5C4A2C);
    static final Color LIGHT = new Color(0xF6FFB0);
    private static final Color DEEP = new Color(0x4C6414);
    private static final Color HIDE = new Color(0xEA7A3C);
    private static final Color DARK = BossLooks.of(EnemyLook.REGROWTH).material().dark();
    private static final Color RING = new Color(0xB9551F);
    private static final Color STRIPE = RegrowthBeing.STRIPE;
    private static final Color COLD = new Color(0x8FA6B4);
    private static final Color SOIL = BossLooks.of(EnemyLook.REGROWTH).dark();
    private static final int JOINTS = 12;
    /** A tail no more grown than this is not seen. */
    private static final double STUB = 0.03;
    private static final double FAN = Math.toRadians(21);
    private static final int GREAT_TAILS = 9;
    private static final int SCRAPS = 4;
    private static final int SNAP_SCRAPS = 14;
    private static final int SLIPS = 5;
    /** How near its middle, as a share of their reach, the slips come before they are gone into its flanks. */
    private static final double CLOSED = 0.34;

    private RegrowthArt() {
    }

    static void paintOf(Graphics2D g2, RegrowthBossDraw draw, int scale) {
        switch (draw) {
            case RegrowthTailsDraw tails -> paintTails(g2, tails, scale);
            case RegrowthLaneDraw lane -> RegrowthLaneArt.paint(g2, lane, scale);
            case RegrowthCordDraw cord -> RegrowthLaneArt.paintCord(g2, cord, scale);
            case RegrowthDraw moment -> paint(g2, moment);
        }
    }

    private static void paint(Graphics2D g2, RegrowthDraw draw) {
        switch (draw.piece()) {
            case OUTBREAK, THROES -> paintOutbreak(g2, draw);
            case HIDE -> paintHide(g2, draw, SCRAPS);
            case SNAP -> {
                Glows.paint(g2, draw.x(), draw.y(), draw.reach(), NEW, 0.6 * (1 - draw.share()));
                paintHide(g2, draw, SNAP_SCRAPS);
            }
            case FED -> paintFed(g2, draw);
            case BUD -> paintBud(g2, draw);
        }
    }

    private static void paintTails(Graphics2D g2, RegrowthTailsDraw tails, int scale) {
        double left = 1 - Easing.inOut(tails.gone());
        // The outermost first, so each next lies over the one before.
        for (int k = (int) Math.ceil(tails.grown()) - 1; k >= 0; k--) {
            double grown = Math.min(1, tails.grown() - k);
            int side = k % 2 == 0 ? 1 : -1;
            double off = side * FAN * (k / 2 + 1);
            paintTail(g2, tails, off, grown * left, 0.8, NEW, RAW, k + 1, scale);
            if (grown < 1 && left >= 1) {
                RegrowthTailShape tail = tail(tails, off, grown, 0.8, k + 1, scale);
                Glows.paint(g2, tail.tipX(), tail.tipY(), scale * 0.32, NEW, 0.7 * tails.alpha());
                dot(g2, tail.tipX(), tail.tipY(), scale * 0.07, EnemyEffects.faded(LIGHT, tails.alpha()));
            }
        }
        paintTail(g2, tails, 0, tails.own() * left, 1, HIDE, DARK, 0, scale);
        if (tails.own() * left > STUB) {
            paintHideOf(g2, tails, tail(tails, 0, tails.own() * left, 1, 0, scale));
        }
        if (tails.own() < 1) {
            RegrowthTailShape own = tail(tails, 0, tails.own() * left, 1, 0, scale);
            Path2D.Double tip = new Path2D.Double();
            own.addTo(tip, -1, 1, 0.5);
            g2.setColor(tone(tails, NEW));
            g2.fill(tip);
        }
    }

    private static void paintTail(Graphics2D g2, RegrowthTailsDraw tails, double off, double grown, double size, Color lit, Color dark, int k, int scale) {
        if (grown <= STUB) {
            return;
        }
        RegrowthTailShape tail = tail(tails, off, grown, size, k, scale);
        Path2D.Double whole = new Path2D.Double();
        tail.addTo(whole, -1, 1, 0);
        Path2D.Double bright = new Path2D.Double();
        // Its upper side, whichever way it points.
        boolean right = Math.cos(tails.heading() + Math.PI + off) > 0;
        tail.addTo(bright, right ? -0.95 : 0.95, right ? 0.15 : -0.15, 0);
        g2.setColor(tone(tails, dark));
        g2.fill(whole);
        g2.setColor(tone(tails, lit));
        g2.fill(bright);
    }

    /** The thorns, the rings and the stripe of old hide down its own {@code tail}: those it grows anew are bare. */
    private static void paintHideOf(Graphics2D g2, RegrowthTailsDraw tails, RegrowthTailShape tail) {
        Path2D.Double rings = new Path2D.Double();
        tail.addThorns(rings);
        tail.addRings(rings, -0.95, 0.95);
        g2.setColor(tone(tails, RING));
        g2.fill(rings);
        Path2D.Double stripe = new Path2D.Double();
        tail.addRings(stripe, -0.22, 0.22);
        g2.setColor(tone(tails, STRIPE));
        g2.fill(stripe);
    }

    private static RegrowthTailShape tail(RegrowthTailsDraw tails, double off, double grown, double size, int k, int scale) {
        double at = tails.held() ? k : tails.seconds() * 2.1 + k * 1.7;
        double back = tails.heading() + Math.PI;
        double root = scale * 0.42;
        return new RegrowthTailShape(tails.x() + Math.cos(back + off * 0.7) * root, tails.y() + Math.sin(back + off * 0.7) * root * 0.8 - scale * 0.12,
                new Way(back + off, -off * 0.5, 0.75 + 0.8 * tails.lash(), at),
                new Build(tails.reach() * size * (0.15 + 0.85 * grown) * (1 + 0.25 * tails.lash()), scale * 0.46 * size * (0.5 + 0.5 * grown), 0.85, JOINTS));
    }

    private static Color tone(RegrowthTailsDraw tails, Color color) {
        Color held = tails.held() ? BeingPainter.mix(color, COLD, 0.6) : color;
        return EnemyEffects.faded(BeingPainter.mix(held, DRY, Math.min(1, tails.gone() * 2)), tails.alpha());
    }

    /** Great tails rear out of the ground all round, whip over and sink back; the cracks they came by glow. */
    private static void paintOutbreak(Graphics2D g2, RegrowthDraw draw) {
        double t = draw.share();
        double left = 1 - Easing.inOut(0.55, 1, t);
        double dry = draw.piece() == RegrowthDraw.Piece.THROES ? Easing.inOut(0.3, 0.75, t) : 0;
        Glows.paint(g2, draw.x(), draw.y(), draw.reach(), NEW, 0.3 * left);
        Path2D.Double soil = new Path2D.Double();
        Path2D.Double rims = new Path2D.Double();
        Path2D.Double dark = new Path2D.Double();
        Path2D.Double bright = new Path2D.Double();
        for (int i = 0; i < GREAT_TAILS; i++) {
            double turn = (i + 0.6 * Noise.of(i + draw.seed() * 7)) * EnemyEffects.TAU / GREAT_TAILS;
            double far = draw.reach() * (0.4 + 0.45 * Noise.of(i + draw.seed() * 7 + 21));
            double x = draw.x() + Math.cos(turn) * far;
            double y = draw.y() + Math.sin(turn) * far * 0.75;
            double up = Easing.out((t - 0.12 * far / draw.reach()) * 3.5) * left;
            if (up <= 0.02) {
                continue;
            }
            double wide = draw.reach() * 0.13 * Math.sqrt(up);
            rims.append(new Ellipse2D.Double(x - wide, y - wide * 0.42, wide * 2, wide * 0.84), false);
            soil.append(new Ellipse2D.Double(x - wide * 0.8, y - wide * 0.3, wide * 1.6, wide * 0.6), false);
            int side = Math.cos(turn) < 0 ? -1 : 1;
            RegrowthTailShape tail = new RegrowthTailShape(x, y,
                    new Way(-Math.PI / 2 + side * 0.15, side * (0.5 + 1.5 * t + 1.6 * dry), 0.7, t * 14 + i * 2),
                    new Build(draw.reach() * (0.4 + 0.15 * Noise.of(i + 3)) * up, draw.reach() * 0.12 * Math.sqrt(up), 1, JOINTS));
            tail.addTo(dark, -1, 1, 0);
            tail.addTo(bright, -0.95, 0.1, 0);
        }
        g2.setColor(EnemyEffects.faded(RAW, left));
        g2.fill(rims);
        g2.setColor(EnemyEffects.faded(SOIL, left));
        g2.fill(soil);
        g2.setColor(BeingPainter.mix(DEEP, DRY.darker(), dry));
        g2.fill(dark);
        g2.setColor(BeingPainter.mix(NEW, DRY, dry));
        g2.fill(bright);
    }

    /** Scraps of hide torn off and falling, each turning as it goes. */
    private static void paintHide(Graphics2D g2, RegrowthDraw draw, int scraps) {
        double t = draw.share();
        for (int i = 0; i < scraps; i++) {
            int seed = draw.seed() * scraps + i;
            double angle = Noise.of(seed) * EnemyEffects.TAU;
            double far = draw.reach() * (0.3 + 0.7 * Noise.of(seed + 17)) * Easing.out(t);
            double x = draw.x() + Math.cos(angle) * far;
            double y = draw.y() + Math.sin(angle) * far * 0.7 - draw.reach() * 0.9 * t * (1 - t);
            double r = draw.reach() * 0.09 * (1 - t * t);
            double turn = angle + t * 8;
            double c = Math.cos(turn) * r;
            double s = Math.sin(turn) * r;
            g2.setColor(i % 4 == 0 ? NEW : i % 2 == 0 ? DARK : HIDE);
            g2.fill(FlatShapes.polygon(new double[] {x + c * 1.6, y + s * 1.6}, new double[] {x - s, y + c},
                    new double[] {x - c * 1.2, y - s * 1.2}, new double[] {x + s * 0.8, y - c * 0.8}));
        }
    }

    /** Slips of new flesh curling in and closing on it like the lips of a cut, and its whole body alight with them for a moment. */
    private static void paintFed(Graphics2D g2, RegrowthDraw draw) {
        double left = 1 - draw.share();
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * 1.1, NEW, 0.4 * left);
        Path2D.Double whole = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double core = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < SLIPS; i++) {
            double angle = (i + 0.4) * EnemyEffects.TAU / SLIPS + draw.share();
            double far = draw.reach() * (CLOSED + (1 - CLOSED) * left * left);
            RegrowthTailShape slip = new RegrowthTailShape(draw.x() + Math.cos(angle) * far, draw.y() + Math.sin(angle) * far * 0.8,
                    new Way(angle + 0.9, 1.3, 0, 0), new Build(draw.reach() * 0.42 * Math.sqrt(left), draw.reach() * 0.22 * left, 0.8, JOINTS));
            slip.addTo(whole, -1, 1, 0);
            slip.addTo(core, -0.35, 0.35, 0);
        }
        g2.setColor(NEW);
        g2.fill(whole);
        g2.setColor(LIGHT);
        g2.fill(core);
    }

    private static void paintBud(Graphics2D g2, RegrowthDraw draw) {
        double grown = Easing.stepped(Easing.out(draw.share()));
        Glows.paint(g2, draw.x(), draw.y() - draw.reach() * 0.5, draw.reach() * 1.5, NEW, 0.35 * grown);
        for (int side = -1; side <= 1; side += 2) {
            RegrowthTailShape sprig = new RegrowthTailShape(draw.x(), draw.y(), new Way(-Math.PI / 2 + side * 0.25, side * 2.4, 0, 0),
                    new Build(draw.reach() * 1.5 * grown * (side < 0 ? 1 : 0.7), draw.reach() * 0.34, 1, JOINTS));
            Path2D.Double whole = new Path2D.Double();
            sprig.addTo(whole, -1, 1, 0);
            g2.setColor(side < 0 ? NEW : RAW);
            g2.fill(whole);
        }
    }

    static void dot(Graphics2D g2, double x, double y, double r, Color color) {
        g2.setColor(color);
        g2.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }
}
