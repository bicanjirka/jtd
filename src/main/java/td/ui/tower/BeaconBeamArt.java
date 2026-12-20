package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Glows;
import td.ui.paint.Hud;
import td.ui.render.BeamDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;

/** A Beacon's beams of held light: its Spotlight's onto the enemy it holds, its Watchman's onto the tower it watches. */
final class BeaconBeamArt {

    /** The Spotlight's band, in its stroke's width at the lantern and at the enemy; where its brighter part starts. */
    private static final float SPOTLIGHT_NEAR = 0.17f;
    private static final float SPOTLIGHT_FAR = 0.57f;
    private static final float SPOTLIGHT_ALPHA = 0.14f;
    private static final float SPOTLIGHT_BRIGHT_FROM = 0.45f;
    private static final float SPOTLIGHT_THREAD_ALPHA = 0.4f;
    private static final float SPOTLIGHT_POOL = 2.5f;
    private static final float SPOTLIGHT_POOL_ALPHA = 0.45f;

    private BeaconBeamArt() {
    }

    /**
     * The Spotlight's beam: a soft band from the lantern widening onto the enemy, brighter in its far part, a paler
     * thread down its middle and a lit pool round the enemy; steady while it holds.
     */
    static void paint(Graphics2D g2, BeamDraw beam, Color color) {
        float dx = beam.toX() - beam.fromX();
        float dy = beam.toY() - beam.fromY();
        float length = (float) Math.hypot(dx, dy);
        if (length < 1f) {
            return;
        }
        float nx = -dy / length;
        float ny = dx / length;
        float near = beam.strokeWidth() * SPOTLIGHT_NEAR;
        float far = beam.strokeWidth() * SPOTLIGHT_FAR;
        Color opaque = new Color(color.getRGB() & 0xffffff);
        g2.setColor(ColorAlpha.scaleAlpha(opaque, SPOTLIGHT_ALPHA));
        g2.fill(TowerStrokePainter.band(beam.fromX(), beam.fromY(), beam.toX(), beam.toY(), nx, ny, near, far));
        float midX = beam.fromX() + dx * SPOTLIGHT_BRIGHT_FROM;
        float midY = beam.fromY() + dy * SPOTLIGHT_BRIGHT_FROM;
        float midWidth = near + (far - near) * SPOTLIGHT_BRIGHT_FROM;
        g2.fill(TowerStrokePainter.band(midX, midY, beam.toX(), beam.toY(), nx, ny, midWidth, far));
        g2.setColor(ColorAlpha.scaleAlpha(Hud.mix(opaque, Color.WHITE, 0.5f), SPOTLIGHT_THREAD_ALPHA));
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Float(beam.fromX(), beam.fromY(), beam.toX(), beam.toY()));
        Glows.paint(g2, beam.toX(), beam.toY(), far * SPOTLIGHT_POOL, opaque, SPOTLIGHT_POOL_ALPHA);
    }
}
