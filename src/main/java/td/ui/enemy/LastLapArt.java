package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.LastLapBossDraw;
import td.ui.render.LastLapBurstDraw;
import td.ui.render.LastLapFallDraw;
import td.ui.render.LastLapLineDraw;
import td.ui.render.LastLapShadowDraw;
import td.ui.render.LastLapTailDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints what the Last Lap has round it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LastLapArt {

    private static final Color LINE = LastLapBeing.LIT;
    private static final Color CORE = LastLapBeing.HOT;
    private static final Color CLOTH = BossLooks.of(EnemyLook.LAST_LAP).material().lit();
    private static final Color CLOTH_DARK = new Color(0x97832C);
    private static final Color GHOST = new Color(0xDDEFE6);
    private static final Color HEAL = new Color(0x6CE08A);
    /** By the heat of the line, each stroke of it from the widest: how wide, as a share of a cell, how strong, and whether it is white. */
    private static final float[][] WIDTHS = {{0.34375f, 0.10625f}, {0.6875f, 0.3125f, 0.125f}, {1.375f, 0.46875f, 0.15f}, {0.8125f, 0.4375f, 0.21875f}};
    private static final float[][] ALPHAS = {{0.24f, 0.9f}, {0.13f, 0.34f, 1f}, {0.17f, 0.6f, 1f}, {0.3f, 0.6f, 1f}};
    /** In cells: how far a cut across the line reaches, how wide it and a ring are drawn, and a sliver of light is. */
    private static final double CUT = 0.21875;
    private static final float CUT_WIDE = 0.08125f;
    private static final float RING_WIDE = 0.10625f;
    private static final float EDGE_WIDE = 0.04375f;
    private static final double SLIVER_WIDE = 0.125;
    private static final int STRIPS = 7;
    private static final int RAYS = 12;

    /** By the share of the fall: it has come to lie, its line reaches it, its light is gone. */
    private static final double LIES = 0.3;
    private static final double FLASHES = 0.66;
    private static final double GONE = 0.78;

    private LastLapArt() {
    }

    static void paintOf(Graphics2D g2, LastLapBossDraw draw, int scale, SceneLight light) {
        Stroke stroke = g2.getStroke();
        switch (draw) {
            case LastLapLineDraw line -> line(g2, line, scale);
            case LastLapTailDraw tail -> tail(g2, tail);
            case LastLapShadowDraw shadow -> shadow(g2, shadow, scale, light);
            case LastLapBurstDraw burst -> burst(g2, burst, scale);
            case LastLapFallDraw fall -> fall(g2, fall, scale, light);
        }
        g2.setStroke(stroke);
    }

    private static void line(Graphics2D g2, LastLapLineDraw draw, int scale) {
        Path2D.Double line = new Path2D.Double();
        for (List<Vec2> stretch : draw.stretches()) {
            line.moveTo(stretch.getFirst().x(), stretch.getFirst().y());
            for (Vec2 at : stretch.subList(1, stretch.size())) {
                line.lineTo(at.x(), at.y());
            }
        }
        Vec2 first = draw.stretches().getFirst().getFirst();
        Vec2 last = draw.stretches().getLast().getLast();
        float[] widths = WIDTHS[draw.heat()];
        Object smooth = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        for (int i = 0; i < widths.length; i++) {
            g2.setStroke(new BasicStroke(widths[i] * scale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            Color color = EnemyEffects.faded(i == widths.length - 1 ? CORE : LINE, ALPHAS[draw.heat()][i]);
            g2.setPaint(draw.isCut() ? color : new GradientPaint((float) first.x(), (float) first.y(), EnemyEffects.faded(color, 0),
                    (float) last.x(), (float) last.y(), color));
            // So faint an edge shows no steps, and a smooth one as long as the lane costs most of what the line does.
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, i == 0 && widths.length > 2 ? RenderingHints.VALUE_ANTIALIAS_OFF : smooth);
            g2.draw(line);
        }
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, smooth);
        if (draw.isCut()) {
            Path2D.Double cuts = new Path2D.Double();
            for (List<Vec2> stretch : draw.stretches()) {
                cut(cuts, stretch.getFirst(), stretch.get(1), CUT * scale);
                cut(cuts, stretch.getLast(), stretch.get(stretch.size() - 2), CUT * scale);
            }
            g2.setStroke(new BasicStroke(CUT_WIDE * scale));
            g2.draw(cuts);
        }
    }

    /** A bar across where the line ends at {@code end}, the line coming from {@code from}. */
    private static void cut(Path2D.Double cuts, Vec2 end, Vec2 from, double reach) {
        double length = Math.max(1e-6, Math.hypot(end.x() - from.x(), end.y() - from.y()));
        double nx = -(end.y() - from.y()) / length * reach;
        double ny = (end.x() - from.x()) / length * reach;
        cuts.moveTo(end.x() - nx, end.y() - ny);
        cuts.lineTo(end.x() + nx, end.y() + ny);
    }

    private static void tail(Graphics2D g2, LastLapTailDraw draw) {
        for (int i = draw.echoes().size(); i > 0; i--) {
            g2.setColor(EnemyEffects.faded(LINE, 0.42 / i * draw.alpha()));
            g2.fill(EnemySprites.silhouette(draw.echoes().get(i - 1)));
        }
        double wide = draw.scale() * 0.2;
        g2.setColor(EnemyEffects.faded(draw.last() ? LINE : CLOTH_DARK, draw.alpha()));
        g2.fill(ribbon(draw.scarf(), -wide, wide));
        g2.setColor(EnemyEffects.faded(draw.last() ? CORE : CLOTH, draw.alpha()));
        g2.fill(ribbon(draw.scarf(), -wide, wide * 0.2));
    }

    /** A band along {@code middle} that tapers to its end, from {@code one} to {@code other} aside of it where it is widest. */
    private static Path2D.Double ribbon(List<Vec2> middle, double one, double other) {
        int n = middle.size();
        double[][] corners = new double[n * 2][];
        for (int i = 0; i < n; i++) {
            Vec2 at = middle.get(i);
            Vec2 next = middle.get(Math.min(n - 1, i + 1));
            Vec2 last = middle.get(Math.max(0, i - 1));
            double length = Math.max(1e-6, Math.hypot(next.x() - last.x(), next.y() - last.y()));
            double nx = -(next.y() - last.y()) / length;
            double ny = (next.x() - last.x()) / length;
            double taper = 1 - 0.8 * i / (n - 1);
            corners[i] = new double[] {at.x() + nx * one * taper, at.y() + ny * one * taper};
            corners[2 * n - 1 - i] = new double[] {at.x() + nx * other * taper, at.y() + ny * other * taper};
        }
        return FlatShapes.polygon(corners);
    }

    private static void shadow(Graphics2D g2, LastLapShadowDraw draw, int scale, SceneLight light) {
        EnemyBodyDraw body = draw.body();
        double r = body.scale();
        double beat = draw.near() * (0.5 + 0.5 * Math.sin(draw.seconds() * 14));
        Glows.paint(g2, body.x(), body.y() - r * 0.4, r * (2.2 + beat), HEAL, 0.25 + 0.35 * draw.worth() + 0.2 * beat);
        double wide = r * (1.35 + 0.15 * beat);
        Ellipse2D.Double ring = new Ellipse2D.Double(body.x() - wide, body.y() - wide * 0.72, wide * 2, wide * 1.44);
        g2.setStroke(new BasicStroke(RING_WIDE * scale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(Color.BLACK, 0.5));
        g2.draw(ring);
        g2.setColor(HEAL);
        g2.draw(new Arc2D.Double(ring.getBounds2D(), 90, 360 * draw.worth(), Arc2D.OPEN));
        for (int i = draw.echoes().size(); i > 0; i--) {
            g2.setColor(EnemyEffects.faded(GHOST, 0.2 / i));
            g2.fill(EnemySprites.silhouette(draw.echoes().get(i - 1)));
        }
        Shape cut = EnemySprites.silhouette(body);
        EnemySprites.paintEcho(g2, body, 0f, 0f, light, 0.75f);
        g2.setColor(EnemyEffects.faded(GHOST, 0.55));
        g2.fill(cut);
        g2.setStroke(new BasicStroke(EDGE_WIDE * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Color.WHITE);
        g2.draw(cut);
    }

    private static void burst(Graphics2D g2, LastLapBurstDraw draw, int scale) {
        double gone = 1 - draw.share();
        double out = Easing.out(draw.share());
        EnemyBodyDraw body = draw.body();
        double y = body.y() - body.scale() * 0.5;
        switch (draw.piece()) {
            case CAUGHT -> {
                g2.setColor(EnemyEffects.faded(HEAL, gone));
                g2.fill(EnemySprites.silhouette(body));
                rays(g2, body.x(), y, draw.reach() * (1.2 - out * 0.9), draw.reach() * 0.5 * gone, SLIVER_WIDE * scale, HEAL, 0.95 * Math.min(1, gone * 2));
                ring(g2, body.x(), y, draw.reach() * (1.4 - 1.2 * out), (0.15625 * gone + 0.03125) * scale, HEAL, Math.min(1, gone * 2));
            }
            case LOST -> {
                rays(g2, body.x(), y, draw.reach() * 0.8 * out, draw.reach() * 0.35 * gone, SLIVER_WIDE * scale, GHOST, gone);
                ring(g2, body.x(), y, draw.reach() * out, 0.09375 * gone * scale, HEAL, gone * 0.8);
            }
            case HURT -> {
                ring(g2, body.x(), y, draw.reach() * 0.75 * out, 0.125 * gone * scale, draw.last() ? LINE : CLOTH, gone);
                strips(g2, body.x(), y, draw.reach(), draw.share(), draw.last());
            }
        }
    }

    /** Strips of its scarf that whirl out round ({@code x, y}) and come down. */
    private static void strips(Graphics2D g2, double x, double y, double reach, double share, boolean last) {
        AffineTransform board = g2.getTransform();
        double out = Easing.out(share);
        for (int i = 0; i < STRIPS; i++) {
            double angle = (i + 0.6 * Noise.of(i + 3)) * EnemyEffects.TAU / STRIPS;
            double far = reach * (0.5 + 0.5 * Noise.of(i + 17)) * out;
            double long_ = reach * (0.16 + 0.12 * Noise.of(i + 29));
            g2.translate(x + Math.cos(angle) * far, y + Math.sin(angle) * far * 0.75 - reach * 0.7 * out * (1 - out));
            g2.rotate(angle + 5 * out * (Noise.of(i + 41) - 0.5));
            g2.setColor(EnemyEffects.faded(last ? LINE : i % 2 == 0 ? CLOTH : CLOTH_DARK, Math.min(1, 2 * (1 - share))));
            g2.fill(FlatShapes.polygon(new double[] {-long_, 0}, new double[] {0, -long_ * 0.3}, new double[] {long_, 0},
                    new double[] {0, long_ * 0.12}));
            g2.setTransform(board);
        }
    }

    /** Slivers pointing away from ({@code x, y}), from {@code from} out to {@code by} farther. */
    private static void rays(Graphics2D g2, double x, double y, double from, double by, double wide, Color color, double alpha) {
        g2.setColor(EnemyEffects.faded(color, alpha));
        for (int i = 0; i < RAYS; i++) {
            double angle = (i + 0.5 * Noise.of(i + 7)) * EnemyEffects.TAU / RAYS;
            double far = from + by * (0.5 + 0.5 * Noise.of(i + 19));
            g2.fill(FlatShapes.sliver(x + Math.cos(angle) * from, y + Math.sin(angle) * from * 0.8, x + Math.cos(angle) * far,
                    y + Math.sin(angle) * far * 0.8, wide));
        }
    }

    private static void ring(Graphics2D g2, double x, double y, double r, double wide, Color color, double alpha) {
        g2.setStroke(new BasicStroke((float) wide));
        g2.setColor(EnemyEffects.faded(color, alpha));
        g2.draw(new Ellipse2D.Double(x - r, y - r * 0.8, r * 2, r * 1.6));
    }

    private static void fall(Graphics2D g2, LastLapFallDraw draw, int scale, SceneLight light) {
        EnemyBodyDraw body = draw.body();
        double t = draw.share();
        double r = body.scale();
        for (Vec2 at : draw.burning()) {
            Glows.paint(g2, at.x(), at.y(), r * 2.6, LINE, 0.9);
            Glows.paint(g2, at.x(), at.y(), r * 1.2, Color.WHITE, 1);
            rays(g2, at.x(), at.y(), r * 0.4, r * (0.9 + 0.3 * Math.sin(t * 400)), SLIVER_WIDE * scale, CORE, 0.9);
        }
        double rolled = Easing.out(t / LIES);
        double y = body.y() - r * 0.5;
        if (t < FLASHES + 0.02) {
            double side = Math.cos(body.headingRadians()) < 0 ? -1 : 1;
            double hop = r * 1.6 * Math.abs(Math.sin(rolled * Math.PI * 3)) * (1 - rolled);
            AffineTransform board = g2.getTransform();
            g2.translate(0, -hop);
            g2.rotate(side * (rolled * 2.5 * Math.PI), body.x(), y);
            EnemySprites.paint(g2, body, light);
            g2.setColor(EnemyEffects.faded(CORE, Math.pow(Easing.clamp01((t - LIES) / (FLASHES - LIES)), 3)));
            g2.fill(EnemySprites.silhouette(body));
            g2.setTransform(board);
        }
        if (t >= FLASHES) {
            double out = Easing.out((t - FLASHES) / (1 - FLASHES));
            double fade = 1 - Easing.inOut(GONE, 1, t);
            Glows.paint(g2, body.x(), y, r * (3 + 6 * out), LINE, (1 - out) * 0.9);
            rays(g2, body.x(), y, r * 5 * out, r * 4 * (1 - out), SLIVER_WIDE * scale, CORE, 1 - out);
            ring(g2, body.x(), y, r * 7 * out, 0.28125 * (1 - out) * scale, LINE, 1 - out);
            strips(g2, body.x(), y, r * 4, Math.min(0.6, out), true);
            g2.setColor(EnemyEffects.faded(Color.BLACK, 0.5 * fade * out));
            g2.fill(new Ellipse2D.Double(body.x() - r, body.y() - r * 0.5, r * 2, r));
        }
    }
}
