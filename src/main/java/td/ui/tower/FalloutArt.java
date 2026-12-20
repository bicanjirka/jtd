package td.ui.tower;

import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;
import td.ui.render.ZoneDraw;
import td.ui.render.ZonePatchDraw;

import java.awt.Graphics2D;

/**
 * What lies on a fallout's ground: hazard tape along the inside of its edge, which shows how far it reaches and leaves
 * the middle to the enemies. It lies still, so whatever rises on fallout is an enemy's own sign.
 */
final class FalloutArt {

    /** The tape in cells: how far inside the edge it runs, and how wide it is. */
    private static final double INSIDE = 0.05;
    private static final double WIDE = 0.15;
    /** One dash to about this many cells of the edge, half of it left bare, and never fewer dashes than this. */
    private static final double CELLS_A_DASH = 0.57;
    private static final int FEWEST = 8;
    /** How far a dash's outer side runs ahead of its inner one, in cells. */
    private static final double SLANT = 0.12;

    private FalloutArt() {
    }

    /** The tape round {@code patch}, none where one disc's edge lies on another disc; its dashes shrink away as a disc ends. */
    static void tape(Graphics2D g2, ZonePatchDraw patch, int unit) {
        g2.setColor(EffectLooks.color(EffectLook.FALLOUT_TAPE));
        for (ZoneDraw disc : patch.discs()) {
            double radius = disc.radius();
            double outer = radius - INSIDE * unit;
            double inner = outer - WIDE * unit * disc.fade();
            int dashes = Math.max(FEWEST, (int) Math.round(Math.TAU * radius / (CELLS_A_DASH * unit)));
            double run = Math.PI / dashes * disc.fade();
            double slant = SLANT * unit / radius * disc.fade();
            for (int i = 0; i < dashes; i++) {
                double from = i * Math.TAU / dashes;
                if (inner > 0 && disc.fade() > 0 && !isCovered(patch, disc, from + run / 2)) {
                    g2.fill(FlatShapes.polygon(at(disc, from, inner), at(disc, from + run, inner),
                            at(disc, from + run + slant, outer), at(disc, from + slant, outer)));
                }
            }
        }
    }

    /** Whether {@code disc}'s edge at {@code angle} lies on another disc of {@code patch}. */
    private static boolean isCovered(ZonePatchDraw patch, ZoneDraw disc, double angle) {
        double[] edge = at(disc, angle, disc.radius());
        for (ZoneDraw other : patch.discs()) {
            if (other != disc && Math.hypot(edge[0] - other.centerX(), edge[1] - other.centerY()) < other.radius()) {
                return true;
            }
        }
        return false;
    }

    private static double[] at(ZoneDraw disc, double angle, double out) {
        return new double[] {disc.centerX() + Math.cos(angle) * out, disc.centerY() + Math.sin(angle) * out};
    }
}
