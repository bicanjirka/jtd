package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Glows;
import td.ui.paint.Stamps;
import td.ui.render.BossDraw;
import td.ui.render.BossLightDraw;
import td.ui.render.BossSlabsDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.Map;

/** Paints what a boss's fight shows round it, each boss in a light of its own. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BossArt {

    /** A boss's light, and the light of its last phase. */
    private record Light(Color light, Color last) {

        Color of(boolean isLast) {
            return isLast ? this.last : this.light;
        }
    }

    private static final Light HOST_LIGHT = new Light(new Color(0xFFDC78), new Color(0xFFB347));
    private static final Map<EnemyLook, Light> LIGHTS = Map.of(
            EnemyLook.MONOLITH, new Light(new Color(0xAF78FF), new Color(0xFFD468)));

    /** The wave's front: a soft band trailing a crisp line, widths in board pixels. */
    private static final float[] WAVE_WIDTHS = {22f, 11f, 4f, 1.6f};
    private static final float[] WAVE_ALPHAS = {0.05f, 0.08f, 0.2f, 0.85f};
    /** The far side of the ring of slabs is this much flatter than it is wide. */
    private static final double RING_TILT = 0.4;
    private static final Color STONE = new Color(0x6E6A92);
    private static final Color STONE_LIT = new Color(0xA39EC6);
    private static final Color STONE_DARK = new Color(0x3C3856);
    private static final int SLAB_SHAPES = 4;

    private record SlabPicture(int shape, int size, int rgb) {
    }

    private BossArt() {
    }

    static void paint(Graphics2D g2, BossDraw draw) {
        switch (draw) {
            case BossLightDraw light -> paintLight(g2, light);
            case BossWaveDraw wave -> paintWave(g2, wave);
            case BossSlabsDraw slabs -> paintSlabs(g2, slabs);
        }
    }

    private static Color lightOf(EnemyLook look, boolean last) {
        return LIGHTS.getOrDefault(look, HOST_LIGHT).of(last);
    }

    /** A pool on the ground, brighter close under the boss. */
    private static void paintLight(Graphics2D g2, BossLightDraw light) {
        Color color = lightOf(light.look(), light.last());
        Glows.paint(g2, light.x(), light.y(), light.radius(), color, light.strength() * 0.6);
        Glows.paint(g2, light.x(), light.y(), light.radius() * 0.5, color, light.strength() * 0.6);
    }

    private static void paintWave(Graphics2D g2, BossWaveDraw wave) {
        Color color = lightOf(wave.look(), wave.last());
        Stroke stroke = g2.getStroke();
        for (int i = 0; i < WAVE_WIDTHS.length; i++) {
            // The band trails inside the line.
            float r = Math.max(1f, wave.radius() - (WAVE_WIDTHS[i] - WAVE_WIDTHS[WAVE_WIDTHS.length - 1]) / 2);
            g2.setStroke(new BasicStroke(WAVE_WIDTHS[i]));
            g2.setColor(EnemyEffects.faded(i == WAVE_WIDTHS.length - 1 ? BeingPainter.mix(color, Color.WHITE, 0.4) : color,
                    WAVE_ALPHAS[i] * wave.strength()));
            g2.draw(new Ellipse2D.Float(wave.x() - r, wave.y() - r, r * 2, r * 2));
        }
        g2.setStroke(stroke);
    }

    private static void paintSlabs(Graphics2D g2, BossSlabsDraw slabs) {
        Composite composite = g2.getComposite();
        Color light = lightOf(slabs.look(), slabs.last());
        for (int i = 0; i < slabs.count(); i++) {
            double angle = slabs.turn() + i * EnemyEffects.TAU / BossSlabsDraw.MOST;
            boolean behind = Math.sin(angle) < 0;
            if (behind != (slabs.half() == BossSlabsDraw.Half.BEHIND)) {
                continue;
            }
            float x = slabs.x() + (float) Math.cos(angle) * slabs.radius();
            float y = slabs.y() + (float) (Math.sin(angle) * slabs.radius() * RING_TILT);
            // Nearer is a little larger.
            int size = Math.max(2, Math.round(slabs.size() * (float) (1 + 0.16 * Math.sin(angle)) * 2));
            int shape = i % SLAB_SHAPES;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(slabs.alpha(), 0f, 1f)));
            Stamps.paint(g2, new SlabPicture(shape, size, light.getRGB()), x, y, size / 2f + 2,
                    g -> drawSlab(g, shape, size / 2.0, light));
        }
        g2.setComposite(composite);
    }

    /** A tall splinter of stone {@code h} high, lit from the left and, along its foot, by the boss's own light. */
    private static void drawSlab(Graphics2D g, int shape, double h, Color light) {
        double w = h * (0.34 + 0.05 * (shape % 3));
        double lean = h * 0.07 * (shape % 2 == 0 ? 1 : -1);
        double ridge = w * (shape < 2 ? -0.1 : 0.15);
        double[][] outline = {{lean, -h / 2}, {w / 2 + lean, -h * 0.28}, {w / 2, h * 0.26}, {-lean * 0.5, h / 2}, {-w / 2, h * 0.3},
            {-w / 2 + lean, -h * 0.22}};
        g.setColor(STONE_DARK);
        g.fill(polygon(outline));
        g.setColor(STONE);
        g.fill(polygon(new double[][] {outline[0], {ridge + lean, -h * 0.2}, {ridge, h * 0.3}, outline[3], outline[4], outline[5]}));
        g.setColor(STONE_LIT);
        g.fill(polygon(new double[][] {outline[0], {ridge + lean, -h * 0.2}, outline[5]}));
        g.setStroke(new BasicStroke((float) Math.max(0.6, h * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(EnemyEffects.faded(light, 0.95));
        g.draw(new java.awt.geom.Line2D.Double(ridge + lean * 0.4, -h * 0.1, ridge, h * 0.2));
        g.setStroke(new BasicStroke((float) Math.max(0.4, h * 0.035), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(EnemyEffects.faded(light, 0.6));
        g.draw(polygon(outline));
    }

    private static Path2D.Double polygon(double[][] points) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(points[0][0], points[0][1]);
        for (int i = 1; i < points.length; i++) {
            path.lineTo(points[i][0], points[i][1]);
        }
        path.closePath();
        return path;
    }
}
