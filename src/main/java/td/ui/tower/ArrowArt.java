package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.ArrowDraw;
import td.ui.render.EffectLook;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** Paints a bowman's arrow: a pale shaft with its feathers and a short thin tail in flight, its shadow under it, and a moment stuck where it struck. */
final class ArrowArt {

    /** In cells. */
    private static final double LONG = 0.44;
    private static final double THICK = 0.04;
    private static final double TAIL = 0.45;
    private static final double FEATHER_HALF = 0.055;
    /** The least of its length that shows as it flies along the eye's line. */
    private static final double LEAST = 0.35;
    /** How much of it is in what it struck, and from when on it is gone. */
    private static final double SUNK = 0.3;
    private static final double GOES_FROM = 0.6;

    private ArrowArt() {
    }

    static void paint(Graphics2D g2, ArrowDraw arrow) {
        if (arrow.stuck() < 0) {
            LobShadow.paint(g2, arrow.x(), arrow.y(), arrow.cell() * 0.13, arrow.shade());
        }
        BlastPen.round(g2, arrow.x(), arrow.y() - arrow.lift(), arrow.cell(), pen -> {
            pen.g().rotate(arrow.heading());
            double shown = LONG * (LEAST + (1 - LEAST) * arrow.seen());
            if (arrow.stuck() < 0) {
                pen.fill(FlatShapes.polygon(new double[] {-shown * 0.6, -THICK * 0.7}, new double[] {-shown - TAIL * arrow.seen() * arrow.shade(), 0},
                        new double[] {-shown * 0.6, THICK * 0.7}), EffectLook.BOW_STRING, 0.4);
                shaft(pen, shown, 0);
            } else {
                double quiver = 0.12 * Math.sin(arrow.stuck() * 40) * Math.max(0, 1 - arrow.stuck() * 3);
                pen.g().rotate(quiver);
                shaft(pen, shown * (1 - SUNK) * (1 - Easing.inOut(GOES_FROM, 1, arrow.stuck())), SUNK);
            }
        });
    }

    /** The arrow, its tip or what it is stuck in at the origin, {@code shown} cells of it to see behind that. */
    private static void shaft(BlastPen pen, double shown, double sunk) {
        pen.fill(new Rectangle2D.Double(-shown, -THICK / 2, shown, THICK), EffectLook.ARROW_SHAFT, 1);
        double feather = Math.min(0.13, shown * 0.4);
        pen.fill(FlatShapes.polygon(new double[] {-shown - 0.04, -FEATHER_HALF}, new double[] {-shown + feather * 0.6, -FEATHER_HALF},
                new double[] {-shown + feather, 0}, new double[] {-shown + feather * 0.6, FEATHER_HALF},
                new double[] {-shown - 0.04, FEATHER_HALF}, new double[] {-shown + 0.03, 0}), EffectLook.ARROW_FEATHER, 1);
        if (sunk <= 0) {
            pen.fill(FlatShapes.polygon(new double[] {0.03, 0}, new double[] {-0.1, -0.05}, new double[] {-0.1, 0.05}), EffectLook.ARROW_HEAD, 1);
        }
    }
}
