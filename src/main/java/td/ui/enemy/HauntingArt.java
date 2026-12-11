package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.HauntingBossDraw;
import td.ui.render.HauntingDraw;
import td.ui.render.HauntingMistDraw;
import td.ui.render.HauntingSeamsDraw;
import td.ui.render.HauntingTrackDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.List;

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
    private static final double[][] PUDDLE = {{-1.25, 0.12}, {-0.95, -0.2}, {-0.45, -0.34}, {0.3, -0.4}, {0.85, -0.28}, {1.5, -0.12}, {1.2, 0.08},
        {1.75, 0.3}, {0.95, 0.36}, {0.35, 0.52}, {-0.35, 0.46}, {-0.8, 0.34}};
    private static final int SHARDS = 9;
    private static final int PUFFS = 7;

    private HauntingArt() {
    }

    static void paintOf(Graphics2D g2, HauntingBossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case HauntingSeamsDraw seams -> seams(g2, seams);
            case HauntingMistDraw mist -> HauntingMistArt.paint(g2, mist, scale);
            case HauntingTrackDraw track -> track(g2, track, scale);
            case HauntingDraw piece -> {
                switch (piece.piece()) {
                    case NEXT -> next(g2, piece);
                    case RETURNS -> returns(g2, piece);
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

    /** The stretch as a pane of glass along the lane that fills with light; whole, it snaps shut. */
    private static void track(Graphics2D g2, HauntingTrackDraw draw, int scale) {
        double shut = Easing.out(draw.closed()) / 2;
        double to = draw.closed() > 0f ? 1 - shut : draw.covered();
        boolean isWhole = draw.whole() >= 0f;
        Stroke stroke = g2.getStroke();
        if (!isWhole) {
            frame(g2, draw, scale);
        }
        if (to > shut) {
            double fresh = isWhole ? 1 - draw.whole() : 0;
            Path2D.Double filled = part(draw.course(), shut, to);
            g2.setStroke(band(scale * 0.78));
            g2.setColor(EnemyEffects.faded(GLASS, Math.min(0.85, 0.34 + 0.5 * fresh)));
            g2.draw(filled);
            g2.setStroke(band(scale * (isWhole ? 0.3 : 0.16)));
            g2.setColor(EnemyEffects.faded(PALE, isWhole ? 0.95 : 0.8));
            g2.draw(filled);
            if (!isWhole) {
                across(g2, draw, to, PALE, 1, scale);
            }
        }
        g2.setStroke(stroke);
        if (isWhole && draw.whole() < 1f) {
            shards(g2, draw, draw.whole(), scale);
        }
    }

    private static void frame(Graphics2D g2, HauntingTrackDraw draw, int scale) {
        g2.setColor(EnemyEffects.faded(GLASS, 0.5));
        g2.setStroke(band(scale * 0.045));
        for (int side = -1; side <= 1; side += 2) {
            g2.draw(aside(draw.course(), side * scale * 0.4));
        }
        across(g2, draw, 0, PALE, 0.8, scale);
        across(g2, draw, 1, PALE, 0.8, scale);
        if (!draw.half()) {
            across(g2, draw, 0.5, GLASS, 0.45, scale);
        }
    }

    private static BasicStroke band(double wide) {
        return new BasicStroke((float) wide, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND);
    }

    /** What the seams at both its ends burst into. */
    private static void shards(Graphics2D g2, HauntingTrackDraw draw, double t, int scale) {
        double out = Easing.out(t) * scale * 1.5;
        double length = scale * 0.45 * (1 - t);
        g2.setColor(EnemyEffects.faded(PALE, 1 - t));
        for (int end = 0; end < 2; end++) {
            Vec2 at = at(draw.course(), end);
            for (int i = 0; i < SHARDS; i++) {
                double a = EnemyEffects.TAU * (i + 0.6 * Noise.of(i + 20 * end)) / SHARDS;
                double far = out * (0.5 + 0.5 * Noise.of(i + 7));
                double x = at.x() + Math.cos(a) * far;
                double y = at.y() + Math.sin(a) * far;
                g2.fill(FlatShapes.sliver(x, y, x + Math.cos(a) * length, y + Math.sin(a) * length, scale * 0.12));
            }
        }
    }

    private static void across(Graphics2D g2, HauntingTrackDraw draw, double share, Color color, double alpha, int scale) {
        Vec2 at = at(draw.course(), share);
        Vec2 off = normal(draw.course(), (int) Math.round(share * (draw.course().size() - 1)));
        double r = scale * 0.44;
        g2.setColor(EnemyEffects.faded(color, alpha));
        g2.fill(FlatShapes.sliver(at.x() - off.x() * r, at.y() - off.y() * r, at.x() + off.x() * r, at.y() + off.y() * r, scale * 0.16));
    }

    /** {@code share} of the way along {@code course}. */
    static Vec2 at(List<Vec2> course, double share) {
        double along = Easing.clamp01(share) * (course.size() - 1);
        int i = Math.min(course.size() - 2, (int) along);
        Vec2 a = course.get(i);
        Vec2 b = course.get(i + 1);
        return new Vec2(a.x() + (b.x() - a.x()) * (along - i), a.y() + (b.y() - a.y()) * (along - i));
    }

    /** One pixel aside of {@code course} at its point {@code i}. */
    static Vec2 normal(List<Vec2> course, int i) {
        Vec2 a = course.get(Math.max(0, i - 1));
        Vec2 b = course.get(Math.min(course.size() - 1, i + 1));
        double far = Math.max(1e-6, Math.hypot(b.x() - a.x(), b.y() - a.y()));
        return new Vec2(-(b.y() - a.y()) / far, (b.x() - a.x()) / far);
    }

    private static Path2D.Double aside(List<Vec2> course, double out) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < course.size(); i++) {
            Vec2 off = normal(course, i);
            goOn(path, new Vec2(course.get(i).x() + off.x() * out, course.get(i).y() + off.y() * out));
        }
        return path;
    }

    private static Path2D.Double part(List<Vec2> course, double from, double to) {
        Path2D.Double path = new Path2D.Double();
        goOn(path, at(course, from));
        for (int i = 0; i < course.size(); i++) {
            double share = i / (double) (course.size() - 1);
            if (share > from && share < to) {
                goOn(path, course.get(i));
            }
        }
        goOn(path, at(course, to));
        return path;
    }

    private static void goOn(Path2D.Double path, Vec2 to) {
        if (path.getCurrentPoint() == null) {
            path.moveTo(to.x(), to.y());
        } else {
            path.lineTo(to.x(), to.y());
        }
    }

    private static void next(Graphics2D g2, HauntingDraw draw) {
        ring(g2, draw, draw.reach(), 0.55, 0.12);
        ring(g2, draw, draw.reach() * 0.5, 0.35, 0.08);
    }

    /** The ring closes as mist is drawn in to it from all round. */
    private static void returns(Graphics2D g2, HauntingDraw draw) {
        double t = draw.share();
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * 2.2, GLASS, 0.6 * t);
        ring(g2, draw, draw.reach() * (2.4 - 1.4 * Easing.inOut(t)), 0.3 + 0.7 * t, 0.12 + 0.12 * t);
        ring(g2, draw, draw.reach(), 0.55, 0.12);
        for (int i = 0; i < PUFFS; i++) {
            double in = Easing.inOut(0.1 * (i % 3), 0.7 + 0.1 * (i % 3), t);
            double a = EnemyEffects.TAU * i / PUFFS + 1.6 * in;
            double far = draw.reach() * (3.4 * (1 - in) + 0.35);
            HauntingMistArt.puff(g2, draw.x() + Math.cos(a) * far, draw.y() + Math.sin(a) * far * 0.75, draw.reach() * 0.62, i, 0.75 * Math.min(1, t * 4));
        }
    }

    private static void ring(Graphics2D g2, HauntingDraw draw, double r, double alpha, double wide) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (wide * draw.reach())));
        g2.setColor(EnemyEffects.faded(PALE, alpha));
        g2.draw(new Ellipse2D.Double(draw.x() - r, draw.y() - r * 0.8, r * 2, r * 1.6));
        g2.setStroke(stroke);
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
        AffineTransform board = g2.getTransform();
        g2.rotate(-0.5 * fell, draw.x(), draw.y());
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

    /** {@code corners} placed where {@code draw} is, {@code r} big and {@code down} of its reach nearer. */
}
