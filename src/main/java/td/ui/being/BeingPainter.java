package td.ui.being;

import td.ui.paint.BoardProjection;
import td.ui.paint.ColorAlpha;
import td.ui.paint.SceneLight;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Paints a being in the board's projection, by the hand it chose: {@link GouachePainter}'s or {@link SmoothPainter}'s. Every
 * measure is in board pixels round the being's ground centre; whatever varies between masses is a function of a seed, so a
 * picture is the same every time it is drawn.
 */
public final class BeingPainter {

    /** How far up the screen a height shows, as a share of itself. */
    public static final double LIFT = BoardProjection.LIFT;
    static final double VIEW_LENGTH = Math.hypot(LIFT, 1);

    private BeingPainter() {
    }

    /** Paints {@code being} facing {@code facing} on its ground centre at the origin, a body radius {@code radius}. */
    public static void paint(Graphics2D g, Being being, double facing, double radius, SceneLight light, long seed) {
        List<PlacedMass> placed = PlacedMass.of(being, facing, radius, seed);
        switch (being.style()) {
            case PAINTED -> {
                GouachePainter.shadow(g, being, radius, light);
                GouachePainter.paint(g, placed, facing, radius, light);
            }
            case SMOOTH -> {
                SmoothPainter.shadow(g, being, radius, light);
                SmoothPainter.paint(g, placed, facing, radius, light);
            }
        }
        for (PlacedMass mass : placed) {
            switch (mass.part()) {
                case BeingPart.Halo halo -> glow(g, halo.at().x() * radius, halo.at().screenY() * radius, halo.radius() * radius,
                        halo.color(), halo.alpha());
                case BeingPart.Ball _, BeingPart.Limb _, BeingPart.Plate _, BeingPart.Veil _, BeingPart.Mark _,
                     BeingPart.Facet _, BeingPart.Band _, BeingPart.Bend _ -> {
                }
            }
        }
    }

    /** Everything {@code being} covers facing {@code facing}, as one path through all its masses: to be measured. */
    public static Shape silhouette(Being being, double facing, double radius, long seed) {
        return PlacedMass.silhouette(PlacedMass.of(being, facing, radius, seed));
    }

    /** What a picture of {@code being} must hold: its silhouette, its shadow and its halos. */
    public static Rectangle2D bounds(Being being, Shape silhouette, double facing, double radius) {
        Rectangle2D reach = silhouette.getBounds2D();
        reach.add(switch (being.style()) {
            case PAINTED -> GouachePainter.shadowOf(being, radius);
            case SMOOTH -> SmoothPainter.shadowOf(being, radius).getBounds2D();
        });
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        for (Being.Mass mass : being.masses()) {
            switch (mass.part().turned(cos, sin, being.hover())) {
                case BeingPart.Halo halo -> {
                    double out = halo.radius() * radius;
                    reach.add(new Rectangle2D.Double(halo.at().x() * radius - out, halo.at().screenY() * radius - out, out * 2,
                            out * 2));
                }
                // A mark lies on a surface and so inside the silhouette, unless a picture holds marks alone.
                case BeingPart.Mark mark -> {
                    double half = Math.max(0.5, mark.width() * radius) / 2;
                    for (BeingPoint point : mark.path()) {
                        reach.add(new Rectangle2D.Double(point.x() * radius - half, point.screenY() * radius - half, half * 2,
                                half * 2));
                    }
                }
                case BeingPart.Ball _, BeingPart.Limb _, BeingPart.Plate _, BeingPart.Veil _, BeingPart.Facet _,
                     BeingPart.Band _, BeingPart.Bend _ -> {
                }
            }
        }
        return reach;
    }

    static boolean facesTheEye(BeingPoint across, BeingPoint up) {
        double normalY = across.z() * up.x() - across.x() * up.z();
        double normalZ = across.x() * up.y() - across.y() * up.x();
        return normalY * LIFT + normalZ >= 0;
    }

    static void glow(Graphics2D g, double x, double y, double radius, Color color, double strength) {
        if (radius <= 0) {
            return;
        }
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) radius, new float[] {0f, 1f},
                new Color[] {alpha(color, strength), alpha(color, 0)}));
        g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }

    /** A number from 0 to 1 that only {@code seed} and {@code k} decide. */
    static double unit(long seed, int k) {
        long z = seed + (k + 1) * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (z >>> 11) * 0x1.0p-53;
    }

    public static Color mix(Color from, Color to, double share) {
        double t = Math.clamp(share, 0, 1);
        return new Color((int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * t),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * t),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * t));
    }

    static Color alpha(Color color, double alpha) {
        return ColorAlpha.faded(color, alpha);
    }
}
