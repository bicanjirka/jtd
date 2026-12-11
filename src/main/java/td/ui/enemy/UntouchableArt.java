package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.UntouchableBossDraw;
import td.ui.render.UntouchableDraw;
import td.ui.render.UntouchableFallDraw;
import td.ui.render.UntouchableScoresDraw;
import td.ui.render.UntouchableSecondsDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** Paints what the Untouchable does with its blades and its doubles, all of it in strokes that taper to a point. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class UntouchableArt {

    private static final Color PIT = BossLooks.of(EnemyLook.UNTOUCHABLE).dark();
    private static final Color GRIP = UntouchableBeing.HAT;
    private static final Color STEEL = BossLooks.BLADE;
    private static final double SQUASH = 0.74;
    /** A stroke of its blade: how far round it goes, how deep it is and how many sides it is drawn in. */
    private static final double SWEEP = 2.5;
    private static final double DEPTH = 0.3;
    private static final int SIDES = 14;
    /** How far from upright the blades of its guard stand, a pair of each. */
    private static final double[] PAIRS = {0.72, 1.16};
    private static final float SECOND_PICTURE = 0.72f;
    private static final float AFTER_PICTURE = 0.35f;
    private static final int HALO_STEPS = 2;
    /** In cells: a step of a double's halo and the room round it, the room a double half drawn has aside and its line, the lines of a cut. */
    private static final float HALO_WIDE = 0.05625f;
    private static final double HALO_ROOM = 0.15625;
    private static final double CLIP_ROOM = 0.125;
    private static final double DRAWN_LINE = 0.05;
    private static final float LINE_WIDE = 0.0375f;
    private static final double LEAST_CUT = 0.025;

    /** A cut in the ground colder than this shows no light in it. */
    private static final double HOT_ENOUGH = 0.2;

    private record Outline(long picture, boolean last, int scale) {
    }

    private UntouchableArt() {
    }

    static void paintOf(Graphics2D g2, UntouchableBossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case UntouchableDraw body -> paint(g2, body, scale);
            case UntouchableScoresDraw scores -> paintScores(g2, scores);
            case UntouchableSecondsDraw seconds -> paintSeconds(g2, seconds, scale, light);
            case UntouchableFallDraw fall -> UntouchableFallArt.paint(g2, fall, light);
        }
    }

    private static Color lightOf(boolean last) {
        return BossArt.lightOf(EnemyLook.UNTOUCHABLE, last);
    }

    static void paint(Graphics2D g2, UntouchableDraw draw, int scale) {
        switch (draw.piece()) {
            case STROKE -> stroke(g2, draw);
            case GUARD -> guard(g2, draw);
            case GUARD_BROKEN -> guardBroken(g2, draw);
            case LINE -> line(g2, draw, scale);
            case CLEAVE -> cleave(g2, draw, scale);
        }
    }

    // Its blade

    private static void stroke(Graphics2D g2, UntouchableDraw draw) {
        double side = draw.seed() % 2 == 0 ? 1 : -1;
        double turn = draw.heading() + (Noise.of(draw.seed()) - 0.5) * 2.2;
        double head = turn + side * SWEEP * (Easing.out(draw.share() * 1.4) - 0.5);
        double tail = turn + side * SWEEP * (Easing.inOut(0.25, 1, draw.share()) - 0.5);
        double alpha = draw.alpha() * (1 - Easing.inOut(0.5, 1, draw.share()));
        g2.setColor(EnemyEffects.faded(lightOf(draw.last()), 0.55 * alpha));
        g2.fill(crescent(draw, tail, head, DEPTH));
        g2.setColor(EnemyEffects.faded(STEEL, 0.95 * alpha));
        g2.fill(crescent(draw, tail, head, DEPTH * 0.35));
    }

    /** An arc on the ground round it, thickest just behind its head. */
    private static Path2D.Double crescent(UntouchableDraw draw, double tail, double head, double depth) {
        double[][] corners = new double[SIDES * 2][];
        for (int i = 0; i < SIDES; i++) {
            double k = (double) i / (SIDES - 1);
            double angle = tail + (head - tail) * k;
            double thick = depth * Math.sin(Math.PI * Math.pow(k, 1.8));
            corners[i] = out(draw, angle, 1);
            corners[corners.length - 1 - i] = out(draw, angle, 1 - thick);
        }
        return FlatShapes.polygon(corners);
    }

    private static double[] out(UntouchableDraw draw, double angle, double far) {
        return new double[] {draw.x() + Math.cos(angle) * draw.reach() * far, draw.y() + Math.sin(angle) * draw.reach() * far * SQUASH};
    }

    private static void line(Graphics2D g2, UntouchableDraw draw, int scale) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(LINE_WIDE * scale));
        g2.setColor(EnemyEffects.faded(lightOf(draw.last()), 0.4 * draw.alpha()));
        g2.draw(new Line2D.Double(draw.x(), draw.y(), draw.x() + Math.cos(draw.heading()) * draw.reach(),
                draw.y() + Math.sin(draw.heading()) * draw.reach()));
        g2.setStroke(stroke);
    }

    /** It runs out both ways in no time, and closes slowly. */
    private static void cleave(Graphics2D g2, UntouchableDraw draw, int scale) {
        double far = draw.reach() * Easing.out(draw.share() * 5);
        double dx = Math.cos(draw.heading()) * far;
        double dy = Math.sin(draw.heading()) * far;
        double closing = 1 - Easing.inOut(0.1, 1, draw.share());
        double wide = draw.reach() * 0.007 * closing;
        g2.setColor(EnemyEffects.faded(lightOf(draw.last()), 0.35 * closing * draw.alpha()));
        g2.fill(FlatShapes.sliver(draw.x() - dx, draw.y() - dy, draw.x() + dx, draw.y() + dy, wide * 3));
        g2.setColor(EnemyEffects.faded(STEEL, Math.min(1, closing * 1.6) * draw.alpha()));
        g2.fill(FlatShapes.sliver(draw.x() - dx, draw.y() - dy, draw.x() + dx, draw.y() + dy, Math.max(LEAST_CUT * scale, wide)));
    }

    static void paintScores(Graphics2D g2, UntouchableScoresDraw draw) {
        Color light = lightOf(draw.last());
        for (UntouchableScoresDraw.Score score : draw.scores()) {
            double left = (1 - score.gone()) * draw.alpha();
            double hot = Math.pow(1 - score.gone(), 3);
            double dx = Math.cos(score.angle()) * score.reach();
            double dy = Math.sin(score.angle()) * score.reach() * SQUASH;
            double ex = score.x() - dx + 2 * dx * score.drawn();
            double ey = score.y() - dy + 2 * dy * score.drawn();
            double wide = score.reach() * 0.16;
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(PIT, light, 0.65 + 0.35 * hot), 0.85 * left));
            g2.fill(FlatShapes.sliver(score.x() - dx, score.y() - dy, ex, ey, wide));
            if (hot > HOT_ENOUGH) {
                g2.setColor(EnemyEffects.faded(BeingPainter.mix(PIT, STEEL, hot), 0.9 * left));
                g2.fill(FlatShapes.sliver(score.x() - dx * 0.9, score.y() - dy * 0.9, ex, ey, wide * 0.5));
            }
        }
    }

    // Its guard

    private static void guard(Graphics2D g2, UntouchableDraw draw) {
        Color light = lightOf(draw.last());
        Glows.paint(g2, draw.x(), draw.y(), draw.reach(), light, 0.25 * draw.alpha());
        double held = draw.share() * PAIRS.length;
        for (int i = PAIRS.length - 1; i >= 0; i--) {
            double whole = Easing.clamp01(held - i);
            if (whole > 0) {
                double alpha = (0.35 + 0.65 * whole) * draw.alpha();
                blade(g2, draw.x(), draw.y() + draw.reach() * 0.25, PAIRS[i], draw.reach(), light, alpha);
                blade(g2, draw.x(), draw.y() + draw.reach() * 0.25, -PAIRS[i], draw.reach(), light, alpha);
            }
        }
    }

    private static void guardBroken(Graphics2D g2, UntouchableDraw draw) {
        double flown = Easing.out(draw.share());
        for (int i = 0; i < PAIRS.length * 2; i++) {
            double side = i % 2 == 0 ? 1 : -1;
            double to = -Math.PI / 2 + side * PAIRS[i / 2];
            double x = draw.x() + Math.cos(to) * draw.reach() * flown * 1.4;
            double y = draw.y() + Math.sin(to) * draw.reach() * flown;
            blade(g2, x, y, side * (PAIRS[i / 2] + flown * 4), draw.reach() * 0.9, lightOf(draw.last()),
                    (1 - draw.share()) * draw.alpha());
        }
    }

    /** A blade through a point, {@code lean} from upright, reaching {@code reach} to its point. */
    private static void blade(Graphics2D g2, double x, double y, double lean, double reach, Color light, double alpha) {
        AffineTransform board = g2.getTransform();
        g2.translate(x, y);
        g2.rotate(lean);
        double wide = reach * 0.065;
        g2.setColor(EnemyEffects.faded(light, 0.5 * alpha));
        g2.fill(FlatShapes.sliver(0, reach * 0.75, 0, -reach * 1.08, wide * 2.2));
        g2.setColor(EnemyEffects.faded(STEEL, alpha));
        g2.fill(FlatShapes.polygon(new double[] {-wide / 2, reach * 0.5}, new double[] {-wide / 2, -reach * 0.8}, new double[] {0, -reach},
                new double[] {wide / 2, -reach * 0.8}, new double[] {wide / 2, reach * 0.5}));
        g2.setColor(EnemyEffects.faded(GRIP, alpha));
        g2.fill(new Rectangle2D.Double(-wide * 0.4, reach * 0.5, wide * 0.8, reach * 0.24));
        g2.setColor(EnemyEffects.faded(light, alpha));
        g2.fill(new Rectangle2D.Double(-wide * 1.8, reach * 0.46, wide * 3.6, wide * 0.8));
        g2.setTransform(board);
    }

    // Its doubles

    static void paintSeconds(Graphics2D g2, UntouchableSecondsDraw draw, int scale, SceneLight light) {
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.SrcOver.derive(draw.alpha()));
        for (UntouchableSecondsDraw.Second second : draw.seconds()) {
            EnemyBodyDraw body = second.body();
            if (second.lunges() > 0f) {
                // It leaves a fainter one of itself where it came from.
                float back = -body.scale() * 1.6f * second.lunges();
                EnemySprites.paintEcho(g2, body, (float) Math.cos(body.headingRadians()) * back,
                        (float) Math.sin(body.headingRadians()) * back, light, AFTER_PICTURE);
            }
            if (second.drawn() < 1f) {
                partSecond(g2, body, second.drawn(), draw.last(), scale, light);
            } else {
                figure(g2, body, draw.last(), scale, light);
            }
        }
        g2.setComposite(composite);
    }

    /** A double drawn from its feet up as far as it is, under the line that draws it. */
    private static void partSecond(Graphics2D g2, EnemyBodyDraw body, double drawn, boolean last, int scale, SceneLight light) {
        Rectangle2D box = EnemySprites.silhouette(body).getBounds2D();
        double top = box.getMaxY() - box.getHeight() * drawn;
        Shape clip = g2.getClip();
        double aside = CLIP_ROOM * scale;
        g2.clip(new Rectangle2D.Double(box.getMinX() - aside, top, box.getWidth() + 2 * aside, box.getHeight()));
        figure(g2, body, last, scale, light);
        g2.setClip(clip);
        g2.setColor(STEEL);
        g2.fill(FlatShapes.sliver(body.x() - body.scale(), top, body.x() + body.scale(), top, DRAWN_LINE * scale));
    }

    /** A double: a picture of it, a little fainter than it, in a glow of its light. */
    private static void figure(Graphics2D g2, EnemyBodyDraw body, boolean last, int scale, SceneLight light) {
        outline(g2, body, last, scale);
        EnemySprites.paintEcho(g2, body, 0f, 0f, light, SECOND_PICTURE);
    }

    private static void outline(Graphics2D g2, EnemyBodyDraw body, boolean last, int scale) {
        Stamps.paint(g2, new Outline(EnemySprites.pictureId(body), last, scale), body.x(), body.y(), () -> {
            Rectangle2D box = EnemySprites.silhouette(body).getBounds2D();
            double room = HALO_ROOM * scale;
            return new Rectangle2D.Double(box.getX() - body.x() - room, box.getY() - body.y() - room, box.getWidth() + 2 * room, box.getHeight() + 2 * room);
        }, g -> {
            Shape shape = AffineTransform.getTranslateInstance(-body.x(), -body.y()).createTransformedShape(EnemySprites.silhouette(body));
            Color light = lightOf(last);
            for (int i = HALO_STEPS; i >= 1; i--) {
                g.setStroke(new BasicStroke(i * HALO_WIDE * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(EnemyEffects.faded(light, 0.12));
                g.draw(shape);
            }
        });
    }
}
