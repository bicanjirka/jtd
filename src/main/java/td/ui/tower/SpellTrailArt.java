package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.EffectLooks;
import td.ui.paint.SceneLight;
import td.ui.render.SpellTrail;
import td.ui.render.StandingMotif;

import java.awt.Graphics2D;
import java.util.List;

/**
 * A spell's or a curse's tail in flight: a few beads of its light strung back along the tail's points, each further
 * down its tone's ramp, smaller and fainter than the one before it. Every bead is a kept stamp placed whole, a
 * function of the tail's points; nothing is stored.
 */
final class SpellTrailArt {

    /**
     * How many beads a tail has, how far back along it they reach, how large the first is in head radii and how
     * strong.
     */
    private static final int BEADS = 3;
    private static final float BEADS_REACH = 0.45f;
    private static final float BEAD_SIZE = 0.3f;
    private static final float BEAD_ALPHA = 0.85f;
    /** A tail is this much of its head wide. */
    private static final float HEAD_SHARE = 0.55f;

    private SpellTrailArt() {
    }

    /** A tail behind a head of {@code radius}, in pixels. */
    static void paint(Graphics2D g2, SpellTrail trail, double radius, int scale, SceneLight light) {
        List<SpellTrail.Point> points = trail.points();
        if (points.size() < 2) {
            return;
        }
        float head = (float) (radius * HEAD_SHARE);
        for (int k = BEADS; k >= 1; k--) {
            float age = (float) k / (BEADS + 1);
            SpellTrail.Point point = points.get(Math.round(k * (points.size() - 1) * BEADS_REACH / BEADS));
            // A bead walks only the fresh half of its ramp: a tail lingers pale, it does not burn out.
            BeingStamps.paint(g2, StandingMotif.BEAD, trail.tone(), Math.round(age * (EffectLooks.TONE_STEPS / 2 - 1)), point.x(), point.y(),
                    head * BEAD_SIZE * (1f - 0.5f * age) / scale, scale, light, BEAD_ALPHA * (1f - age), BeingStamps.POSES / 2);
        }
    }
}
