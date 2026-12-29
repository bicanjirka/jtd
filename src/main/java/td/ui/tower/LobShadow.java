package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.render.EffectLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/** What every lobbed shot casts on the ground under it, so the player sees where it comes down. */
public final class LobShadow {

    private static final double FLATTENING = 0.55;

    private LobShadow() {
    }

    /** A veil round {@code x, y}, {@code half} pixels to each side, {@code strength} of a whole one. */
    public static void paint(Graphics2D g2, double x, double y, double half, double strength) {
        if (strength <= 0) {
            return;
        }
        Color veil = EffectLooks.color(EffectLook.LOB_SHADOW);
        g2.setColor(ColorAlpha.withAlpha(veil, (int) Math.round(veil.getAlpha() * Math.min(1, strength))));
        g2.fill(new Ellipse2D.Double(x - half, y - half * FLATTENING, half * 2, half * 2 * FLATTENING));
    }
}
