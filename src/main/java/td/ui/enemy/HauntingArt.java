package td.ui.enemy;

import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.EnemyLook;
import td.ui.render.HauntingBossDraw;
import td.ui.render.HauntingDraw;
import td.ui.render.HauntingMistDraw;
import td.ui.render.HauntingSeamsDraw;
import td.ui.render.HauntingTrackDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/** Paints the lanes the Haunting haunts and what it leaves on them. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class HauntingArt {

    private static final Color PALE = new Color(0xE2F5EA);
    private static final Color GLASS = BossLooks.of(EnemyLook.HAUNTING).light();
    private static final Color CLOTH = HauntingShroud.HOOD;
    private static final Color CLOTH_SHADE = new Color(0xA9BFB3);
    private static final Color CLOTH_DARK = BossLooks.of(EnemyLook.HAUNTING).material().dark();
    private static final Color NOTHING = BossLooks.of(EnemyLook.HAUNTING).dark();
    private static final double[][] HOOD_RIM = {{-0.62, 0.35}, {-0.78, -0.25}, {-0.5, -0.85}, {0.05, -1.25}, {0.55, -0.8}, {0.74, -0.2}, {0.6, 0.35}};
    private static final double[][] HOOD_LIT = {{-0.62, 0.35}, {-0.78, -0.25}, {-0.5, -0.85}, {0.05, -1.25}, {-0.2, -0.4}, {-0.35, 0.35}};
    private static final double[][] HOOD_MOUTH = {{-0.36, 0.3}, {-0.44, -0.2}, {-0.26, -0.62}, {0.04, -0.86}, {0.34, -0.58}, {0.46, -0.16}, {0.38, 0.3}};
    /** How far up from where it lies the hood was worn. */
    private static final double WORN_UP = 1;
    private static final double[][] PUDDLE = {{-1.25, 0.12}, {-0.95, -0.2}, {-0.45, -0.34}, {0.3, -0.4}, {0.85, -0.28}, {1.5, -0.12}, {1.2, 0.08},
        {1.75, 0.3}, {0.95, 0.36}, {0.35, 0.52}, {-0.35, 0.46}, {-0.8, 0.34}};
    /** The rock the ground is torn down through, seen on the far side of the tear. */
    private static final Color ROCK = new Color(0x2F7A67);
    /** The tear where it comes back: along it and across it, its near side below; one end is blunt, the other runs out long. */
    private static final double[][] TEAR = {{-1, 0.1}, {-0.72, -0.6}, {-0.5, -0.5}, {-0.22, -1}, {0.06, -0.62}, {0.3, -0.68}, {0.56, -0.25},
        {1.12, -0.1}, {0.62, 0.22}, {0.4, 0.62}, {0.16, 0.5}, {-0.08, 0.95}, {-0.42, 0.7}, {-0.66, 0.85}};
    /** How far the tear lies aslant, its rise to its run. */
    private static final double SLANT = 0.34;
    private static final double LIP = 0.13;
    /** How far down into the tear its dark begins, of how wide it is. */
    private static final double SUNK = 0.3;
    /** How far from the tear what is drawn in to it comes from. */
    private static final double DRAWN_FROM = 3.2;
    /** How far on they have come up to their size. */
    private static final double GATHERED = 0.22;
    private static final int LUMPS = 5;
    private static final double[][] LUMP = {{-0.95, 0.1}, {0, 0.65}, {0.7, 0.4}, {0.8, -0.25}, {0.2, -0.7}, {-0.5, -0.6}};

    private HauntingArt() {
    }

    static void paintOf(Graphics2D g2, HauntingBossDraw draw, int scale) {
        switch (draw) {
            case HauntingSeamsDraw seams -> seams(g2, seams);
            case HauntingMistDraw mist -> HauntingMistArt.paint(g2, mist, scale);
            case HauntingTrackDraw track -> HauntingTrackArt.paint(g2, track, scale);
            case HauntingDraw piece -> {
                switch (piece.piece()) {
                    case NEXT -> slit(g2, piece, piece.share());
                    case RETURNS -> returns(g2, piece);
                    case SHUTS -> shuts(g2, piece);
                    case WISP -> wisp(g2, piece);
                    case FLASH -> flash(g2, piece);
                    case HOOD -> hood(g2, piece);
                    case TRAIL -> trail(g2, piece);
                    case SHROUD -> shroud(g2, piece);
                }
            }
        }
    }

    /** A crack of pale light across the lane. */
    private static void seams(Graphics2D g2, HauntingSeamsDraw draw) {
        for (HauntingSeamsDraw.Seam seam : draw.seams()) {
            boolean burns = seam.light() > 0.6f;
            double dx = seam.acrossX() * draw.reach();
            double dy = seam.acrossY() * draw.reach();
            g2.setColor(EnemyEffects.faded(burns ? PALE : GLASS, seam.light()));
            g2.fill(FlatShapes.sliver(seam.x() - dx, seam.y() - dy, seam.x() + dx, seam.y() + dy, draw.reach() * (burns ? 0.5 : 0.24)));
        }
    }

    /** The ground torn across the lane where it comes back, {@code open} of the way: a pale lip, the rock under it and the dark. */
    private static void slit(Graphics2D g2, HauntingDraw draw, double open) {
        double wide = draw.reach() * 0.72 * open;
        double lip = draw.reach() * LIP * Math.min(1, open / HauntingFrameBuilder.CRACKS_OPEN);
        double along = draw.reach() * (0.9 + 0.4 * open);
        g2.setColor(PALE);
        g2.fill(tear(draw, along + lip, wide + lip, 0));
        g2.setColor(ROCK);
        g2.fill(tear(draw, along, wide, 0));
        g2.setColor(NOTHING);
        g2.fill(tear(draw, along * 0.86, wide * (1 - SUNK), wide * SUNK));
    }

    /** The tear, {@code along} to its ends and {@code wide} to its sides, {@code sunk} down the screen. */
    private static Path2D.Double tear(HauntingDraw draw, double along, double wide, double sunk) {
        // Along it from left to right, so that its near side is below.
        double way = draw.toX() < 0 || draw.toX() == 0 && draw.toY() < 0 ? -1 : 1;
        double length = Math.hypot(1, SLANT);
        double alongX = way * (draw.toX() + SLANT * draw.toY()) / length;
        double alongY = way * (draw.toY() - SLANT * draw.toX()) / length;
        double[][] corners = new double[TEAR.length][];
        for (int i = 0; i < TEAR.length; i++) {
            corners[i] = new double[] {draw.x() + TEAR[i][0] * along * alongX - TEAR[i][1] * wide * alongY,
                draw.y() + TEAR[i][0] * along * alongY + TEAR[i][1] * wide * alongX + sunk};
        }
        return FlatShapes.polygon(corners);
    }

    /** The tear opens the rest of the way as lumps of mist close in on it in one ring, all of it evenly in time. */
    private static void returns(Graphics2D g2, HauntingDraw draw) {
        double t = draw.share();
        light(g2, draw, t);
        slit(g2, draw, HauntingFrameBuilder.WAITS_OPEN + (1 - HauntingFrameBuilder.WAITS_OPEN) * t);
        // They go into it, so that the open tear is what is seen last.
        double come = Easing.inOut(0, GATHERED, t);
        double left = Math.min(come, 2 * (1 - t));
        Path2D.Double lumps = new Path2D.Double();
        for (int i = 0; i < LUMPS; i++) {
            double[] head = drawnIn(draw, i, t);
            double[] tail = drawnIn(draw, i, t - 0.22 * come);
            double r = draw.reach() * (0.42 + 0.14 * Noise.of(i + 11)) * left;
            lumps.append(FlatShapes.polygonAt(LUMP, head[0], head[1], r, 1), false);
            if (t > 0) {
                lumps.append(FlatShapes.sliver(head[0], head[1], tail[0], tail[1], r * 1.1), false);
            }
        }
        g2.setColor(HauntingMistArt.MIST_LIT);
        g2.fill(lumps);
    }

    private static void shuts(Graphics2D g2, HauntingDraw draw) {
        light(g2, draw, draw.share());
        slit(g2, draw, draw.share());
    }

    private static void light(Graphics2D g2, HauntingDraw draw, double strong) {
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * 2.2, GLASS, 0.6 * strong);
    }

    /** Where the lump numbered {@code i} is, {@code in} of its way into the tear. */
    private static double[] drawnIn(HauntingDraw draw, int i, double in) {
        double angle = EnemyEffects.TAU * (i + 0.4 * Noise.of(i)) / LUMPS + 1.2 * in;
        double far = draw.reach() * DRAWN_FROM * (1 - Easing.clamp01(in));
        return new double[] {draw.x() + Math.cos(angle) * far, draw.y() + Math.sin(angle) * far * 0.8};
    }

    /** A streak of pale cloth from where it left to where it comes back. */
    private static void wisp(Graphics2D g2, HauntingDraw draw) {
        double dx = draw.toX() - draw.x();
        double dy = draw.toY() - draw.y();
        double bow = Math.min(draw.reach() * 2, Math.hypot(dx, dy) * 0.25);
        for (int i = 0; i < 5; i++) {
            double head = Easing.inOut(draw.share() * 1.2 - 0.05 * i);
            double tail = Easing.inOut(draw.share() * 1.2 - 0.05 * i - 0.1);
            g2.setColor(EnemyEffects.faded(i == 0 ? PALE : CLOTH_SHADE, 0.9 - 0.14 * i));
            g2.fill(FlatShapes.sliver(draw.x() + dx * head, draw.y() + dy * head - Math.sin(Math.PI * head) * bow, draw.x() + dx * tail,
                    draw.y() + dy * tail - Math.sin(Math.PI * tail) * bow, draw.reach() * (0.22 - 0.03 * i)));
        }
    }

    /** Its lamp lights everything it will blind. */
    private static void flash(Graphics2D g2, HauntingDraw draw) {
        double t = draw.share();
        double r = draw.reach() * (0.35 + 0.65 * Easing.out(t));
        Glows.paint(g2, draw.x(), draw.y(), r, PALE, 0.9 * (1 - t));
        g2.setColor(EnemyEffects.faded(PALE, 0.85 * (1 - t)));
        for (int i = 0; i < 8; i++) {
            double a = EnemyEffects.TAU * (i + 0.5) / 8;
            double far = i % 2 == 0 ? r : r * 0.6;
            g2.fill(FlatShapes.sliver(draw.x() + Math.cos(a) * far * 0.2, draw.y() + Math.sin(a) * far * 0.2, draw.x() + Math.cos(a) * far,
                    draw.y() + Math.sin(a) * far, draw.reach() * 0.09));
        }
    }

    private static void hood(Graphics2D g2, HauntingDraw draw) {
        double alpha = 1 - Easing.inOut(0.85, 1, draw.share());
        double fell = Easing.out(draw.share() * 12);
        double r = draw.reach() * (0.8 - 0.14 * fell);
        // It drops from where it was worn, narrower there than it lies.
        double worn = draw.share() > 0 ? 1 - fell : 0;
        AffineTransform board = g2.getTransform();
        g2.translate(0, -draw.reach() * WORN_UP * worn);
        g2.rotate(-0.5 * fell, draw.x(), draw.y());
        g2.translate(draw.x() * 0.2 * worn, 0);
        g2.scale(1 - 0.2 * worn, 1);
        g2.setColor(EnemyEffects.faded(CLOTH_SHADE, alpha));
        g2.fill(FlatShapes.polygonAt(HOOD_RIM, draw.x(), draw.y(), r, 1));
        g2.setColor(EnemyEffects.faded(CLOTH, alpha));
        g2.fill(FlatShapes.polygonAt(HOOD_LIT, draw.x(), draw.y(), r, 1));
        g2.setColor(EnemyEffects.faded(NOTHING, alpha));
        g2.fill(FlatShapes.polygonAt(HOOD_MOUTH, draw.x(), draw.y(), r, 1));
        g2.setTransform(board);
    }

    /** The cloth it was, flat round the hood. */
    private static void shroud(Graphics2D g2, HauntingDraw draw) {
        double alpha = 1 - Easing.inOut(0.85, 1, draw.share());
        double spread = draw.reach() * (0.4 + 0.75 * Easing.out(draw.share() * 5));
        g2.setColor(EnemyEffects.faded(CLOTH_DARK, alpha));
        g2.fill(FlatShapes.polygonAt(PUDDLE, draw.x(), draw.y() + 0.26 * draw.reach(), spread * 0.92, 1));
        g2.setColor(EnemyEffects.faded(CLOTH_SHADE, alpha));
        g2.fill(FlatShapes.polygonAt(PUDDLE, draw.x(), draw.y() + 0.18 * draw.reach(), spread * 0.84, 1));
        g2.setColor(EnemyEffects.faded(CLOTH, alpha));
        g2.fill(FlatShapes.polygonAt(PUDDLE, draw.x(), draw.y() + 0.1 * draw.reach(), spread * 0.5, 1));
    }

    /** A streak behind it for each that got through. */
    private static void trail(Graphics2D g2, HauntingDraw draw) {
        double dx = draw.toX() - draw.x();
        double dy = draw.toY() - draw.y();
        Path2D.Double wisps = new Path2D.Double();
        for (int i = 0; i < draw.count(); i++) {
            double aside = draw.reach() * ((Noise.of(i) - 0.5) * 1.5 + Math.sin(draw.seconds() * 2 + i) * 0.1);
            double from = draw.reach() * (0.2 + 0.4 * Noise.of(i + 90));
            double far = from + draw.reach() * (0.7 + 1.1 * Noise.of(i + 40));
            wisps.append(FlatShapes.sliver(draw.x() + dx * from - dy * aside * 0.5, draw.y() + dy * from + dx * aside * 0.5,
                    draw.x() + dx * far - dy * aside, draw.y() + dy * far + dx * aside, draw.reach() * 0.12), false);
        }
        g2.setColor(EnemyEffects.faded(PALE, 0.65 * draw.share()));
        g2.fill(wisps);
    }
}
