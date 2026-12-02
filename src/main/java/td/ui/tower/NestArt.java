package td.ui.tower;

import td.ui.paint.SceneLight;
import td.ui.render.MissileRingDraw;
import td.ui.render.NestDraw;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/** The nest of an Aerie: its missiles circling the tower's top, painted live in board pixels. */
final class NestArt {

    /** A missile on the near side of the ring is drawn up to this much longer than one on the far side. */
    private static final double NEST_NEAR_GROWTH = 0.18;

    private NestArt() {
    }

    /** The nest at an Aerie's foot, its places and what each holds; none is drawn yet. */
    static void paint(Graphics2D g2, NestDraw nest, int scale, SceneLight light) {
    }

    /**
     * The nest's missiles spread evenly on a flattened level ring round the tower's top, the first at the draw's phase,
     * each turned along the ring and drawn a little longer on its near side.
     */
    static void missileRing(Graphics2D g2, MissileRingDraw nest) {
        AffineTransform save = g2.getTransform();
        float r = nest.ringRadius();
        int count = nest.missiles().size();
        for (int i = 0; i < count; i++) {
            double a = nest.phaseRadians() + Math.PI * 2 * i / count;
            g2.translate(nest.centerX() + Math.cos(a) * r, nest.centerY() + Math.sin(a) * r * TowerLifeArt.ORBIT_SQUASH);
            g2.rotate(Math.atan2(Math.cos(a) * TowerLifeArt.ORBIT_SQUASH, -Math.sin(a)));
            MissileArt.paint(g2, nest.missiles().get(i),
                    (float) (nest.missileLength() * (1 - NEST_NEAR_GROWTH + NEST_NEAR_GROWTH * Math.sin(a))),
                    nest.releaseReady());
            g2.setTransform(save);
        }
    }
}
