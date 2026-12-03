package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;
import td.ui.render.StandingMotif;
import td.ui.render.TowerDepartDraw;

import java.awt.Graphics2D;

/** Paints a tower leaving its cell, sold or replaced: it sinks into its footing as a soft being dies, and leaves a puff. */
final class TowerDepartureArt {

    /** The puff it leaves rises out of its footing over this first share of its going. */
    private static final float PUFF_SHARE = 0.7f;
    private static final float PUFF_CELLS = 0.3f;
    private static final float PUFF_ALPHA = 0.6f;

    private TowerDepartureArt() {
    }

    static void paint(Graphics2D g2, TowerDepartDraw depart, int scale, SceneLight light) {
        TowerSprites.paintSinking(g2, depart.look(), depart.tier(), depart.x(), depart.y(), TowerSprites.STILL_HEADING,
                depart.progress(), scale, light);
        if (depart.progress() < PUFF_SHARE) {
            float puffed = depart.progress() / PUFF_SHARE;
            BeingStamps.paint(g2, StandingMotif.PUFF, EffectLook.STONE, 0, depart.x(), depart.y(),
                    PUFF_CELLS * (0.6f + 0.4f * puffed), scale, light, PUFF_ALPHA * (1f - puffed));
        }
    }
}
