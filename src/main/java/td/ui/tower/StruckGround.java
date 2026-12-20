package td.ui.tower;

import td.ui.paint.Stamps;
import td.ui.render.EffectLook;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;

/**
 * The ground a Burst's blast hits, in three tones: to its edge, its core, and the line round it. Once the blast has reached
 * its edge the ground is alike in every frame, and goes as one kept picture.
 */
record StruckGround(EffectLook reach, EffectLook core, EffectLook rim) {

    private static final double RIM = 0.045;
    private static final double MARGIN = 0.05;

    private record Look(StruckGround ground, double core, double edge) {
    }

    /** Paints it hit {@code front} out, {@code left} of it still there. */
    void paint(ShellBlast b, double front, double left) {
        Graphics2D g = b.pen().g();
        if (front < b.edge()) {
            this.lay(b, front);
        } else if (left > 0) {
            Composite under = g.getComposite();
            g.setComposite(AlphaComposite.SrcOver.derive((float) left));
            Stamps.paint(g, new Look(this, b.core(), b.edge()), 0, 0, b.edge() + MARGIN,
                    kept -> this.lay(new ShellBlast(new BlastPen(kept), b.f(), b.core(), b.edge(), b.seed()), b.edge()));
            g.setComposite(under);
        }
    }

    private void lay(ShellBlast b, double front) {
        b.struck(front, this.reach, 0.8, this.core, 0.85);
        b.pen().ring(front, RIM, BlastPen.color(this.rim), 0.95);
    }
}
