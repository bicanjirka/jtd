package td.ui.enemy;

import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.HauntingBossDraw;
import td.ui.render.HauntingClothDraw;
import td.ui.render.HauntingDraw;
import td.ui.render.HauntingLeavesDraw;
import td.ui.render.HauntingMistDraw;
import td.ui.render.HauntingScrapsDraw;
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
    private static final Color CLOTH_SHADE = new Color(0xA9BFB3);
    private static final Color NOTHING = BossLooks.of(EnemyLook.HAUNTING).dark();
    private static final Color CLOTH_FOLD = new Color(0x718F83);
    /** A torn scrap, and its darker half, which is folded over. */
    private static final double[][] RAG = {{-1, -0.5}, {0.1, -0.7}, {1.3, -0.2}, {0.6, 0.1}, {1, 0.6}, {-0.3, 0.5}, {-0.9, 0.7}};
    private static final double[][] RAG_FOLD = {{-1, -0.5}, {0.1, -0.7}, {0.5, -0.5}, {-0.1, 0.05}, {-0.8, 0.1}};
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

    static void paintOf(Graphics2D g2, HauntingBossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case HauntingSeamsDraw seams -> seams(g2, seams);
            case HauntingMistDraw mist -> HauntingMistArt.paint(g2, mist, scale);
            case HauntingTrackDraw track -> HauntingTrackArt.paint(g2, track, scale);
            case HauntingClothDraw cloth -> HauntingClothArt.paint(g2, cloth, light);
            case HauntingLeavesDraw leaves -> leaves(g2, leaves, light);
            case HauntingScrapsDraw shed -> BossDebrisArt.paint(g2, shed.scraps());
            case HauntingDraw piece -> {
                switch (piece.piece()) {
                    case NEXT -> slit(g2, piece, piece.share());
                    case RETURNS -> returns(g2, piece);
                    case SHUTS -> shuts(g2, piece);
                    case WISP -> wisp(g2, piece);
                    case FLASH -> flash(g2, piece);
                    case RAG -> rag(g2, piece);
                    case FEEDS -> feeds(g2, piece);
                    case TRAIL -> trail(g2, piece);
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

    /** Its cloth pulled up thin and away, with nobody in it to stay. */
    private static void leaves(Graphics2D g2, HauntingLeavesDraw draw, SceneLight light) {
        double gone = Easing.inOut(draw.gone());
        EnemySprites.paintSlumped(g2, draw.body(), 1 - 0.85 * gone, 1 + 0.35 * gone, draw.body().scale() * gone, 0, light, 1 - gone * gone);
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
                    draw.y() + dy * tail - Math.sin(Math.PI * tail) * bow, draw.reach() * (0.22 - 0.03 * i) * (1 + 1.6 * Easing.clamp01(1 - 3 * draw.share()))));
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

    /** A scrap of what was killed flutters home and lies there, dull all the way. */
    private static void rag(Graphics2D g2, HauntingDraw draw) {
        double t = Easing.inOut(draw.share());
        double flies = Math.sin(Math.PI * t);
        double flutter = flies * Math.sin(draw.share() * 17 + draw.count());
        double x = draw.x() + (draw.toX() - draw.x()) * t + flutter * draw.reach() * 0.25;
        double y = draw.y() + (draw.toY() - draw.y()) * t - flies * draw.reach() * 1.1;
        double r = draw.reach() * (0.28 + 0.07 * Noise.of(draw.count() + 2)) * Easing.clamp01(draw.share() * 6);
        double turn = Noise.of(draw.count()) * EnemyEffects.TAU + 5 * t;
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        // Seen edge on now and then as it turns over in the air, and flat on the ground in the end.
        double flat = 0.6 + 0.4 * flutter;
        for (int side = 0; side < 2; side++) {
            double[][] corners = side == 0 ? RAG : RAG_FOLD;
            double[][] placed = new double[corners.length][];
            for (int i = 0; i < corners.length; i++) {
                double along = corners[i][0] * r;
                double across = corners[i][1] * r;
                placed[i] = new double[] {x + along * cos - across * sin, y + (along * sin + across * cos) * flat};
            }
            g2.setColor(side == 0 ? CLOTH_SHADE : CLOTH_FOLD);
            g2.fill(FlatShapes.polygon(placed));
        }
    }

    /** What one that got through brings: the ground flares where it left, and its light runs to the hood, all of it bright. */
    private static void feeds(Graphics2D g2, HauntingDraw draw) {
        double t = draw.share();
        Color light = BossLooks.of(EnemyLook.HAUNTING).lastLight();
        double head = Easing.inOut(0.12, 1, t);
        double tail = Easing.inOut(0.3, 1.18, t);
        double dx = draw.toX() - draw.x();
        double dy = draw.toY() - draw.y();
        double x = draw.x() + dx * head;
        double y = draw.y() + dy * head;
        double r = draw.reach() * 0.34 * Easing.clamp01(t * 6) * (1 - 0.6 * Easing.inOut(0.8, 1, t));
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * 2, light, 0.9 * (1 - Easing.clamp01(t * 2.5)));
        Glows.paint(g2, x, y, r * 3, light, 0.45);
        // A flame blown flat by its own way: its foot runs ahead and its tongue trails.
        double back = Math.max(r * 1.6, Math.hypot(dx, dy) * (head - tail) * 0.7);
        AffineTransform flown = AffineTransform.getTranslateInstance(x, y);
        flown.rotate(Math.atan2(dy, dx) - Math.PI / 2);
        flown.scale(1, back / (r * 2.9));
        double lean = 0.4 * Math.sin(t * 22);
        AuraShapes.fill(g2, light, 1, flame(flown, r * 0.8, lean));
        flown.translate(0, r * 0.2);
        AuraShapes.fill(g2, PALE, 1, flame(flown, r * 0.42, lean));
    }

    private static Path2D.Double flame(AffineTransform at, double r, double lean) {
        Path2D.Double path = AuraShapes.path();
        AuraShapes.addTongues(path, 0, 0, r, lean);
        path.transform(at);
        return path;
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
