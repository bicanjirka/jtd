package td.ui.tower;

import td.ui.paint.EffectLooks;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.ExecutionDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;

/**
 * Where the Sniper's shot lands: an execution's blade, a crescent of light that sweeps down over the body; the body then
 * breaks as its material dies, as every death does.
 */
final class SniperHitArt {

    /** The blade sweeps over this share of the execution, then fades out by this one. */
    private static final double SWEEP_SHARE = 0.35;
    private static final double GONE_SHARE = 0.55;
    /** How many places of its sweep the blade is kept in. */
    private static final int SWEEP_STEPS = 12;
    /** The circle the blade runs along, its arc, where it starts and how far it sweeps, in cells and degrees. */
    private static final float RADIUS_CELLS = 0.42f;
    private static final float ARC_DEGREES = 70;
    private static final float START_DEGREES = 160;
    private static final float SWEEP_DEGREES = 150;
    private static final float GLOW_CELLS = 0.07f;
    private static final float EDGE_CELLS = 0.025f;
    private static final float GLOW_ALPHA = 0.25f;
    private static final float EDGE_ALPHA = 0.95f;

    private record Blade(int sweep, int scale) {
    }

    private SniperHitArt() {
    }

    /** The blade's crescent, round the body's middle, while it sweeps and fades. */
    static void execution(Graphics2D g2, ExecutionDraw execution) {
        double p = execution.progress();
        if (p < 0 || p >= GONE_SHARE) {
            return;
        }
        int scale = Math.max(1, Math.round(execution.cellPixels()));
        int sweep = (int) Math.round(Math.min(1, p / SWEEP_SHARE) * SWEEP_STEPS);
        float alpha = (float) (1 - Math.max(0, (p - SWEEP_SHARE) / (GONE_SHARE - SWEEP_SHARE)));
        float radius = RADIUS_CELLS * scale;
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(alpha, 0f, 1f)));
        Stamps.paint(g2, new Blade(sweep, scale), execution.x(), execution.groundY() - execution.bodyLift(),
                radius + GLOW_CELLS * scale, g -> {
                    Arc2D.Float blade = new Arc2D.Float(-radius, -radius, radius * 2, radius * 2,
                            START_DEGREES - SWEEP_DEGREES * sweep / SWEEP_STEPS, ARC_DEGREES, Arc2D.OPEN);
                    g.setStroke(new BasicStroke(GLOW_CELLS * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.setColor(TowerLifeArt.faded(EffectLooks.color(EffectLook.EXECUTION_GLOW), GLOW_ALPHA));
                    g.draw(blade);
                    g.setStroke(new BasicStroke(EDGE_CELLS * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.setColor(TowerLifeArt.faded(EffectLooks.color(EffectLook.EXECUTION_EDGE), EDGE_ALPHA));
                    g.draw(blade);
                });
        g2.setComposite(composite);
    }
}
