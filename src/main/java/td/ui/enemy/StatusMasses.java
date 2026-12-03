package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPart;
import td.ui.being.BeingPoint;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The small painted masses a status shows on or round an enemy (a flame, a bubble, a drop, a bead, a ball and chain), in
 * the beings' own hand, each kept as a picture per look, size step and light and placed whole. How strong one shows is
 * the composite's, never part of the picture.
 */
final class StatusMasses {

    /** Sizes are kept in steps of this many to a doubling, so a small bead keeps its size as well as a large pool. */
    private static final double SIZE_STEPS_PER_DOUBLING = 8;
    /** The size the reach of a set of masses is measured at; any will do, large enough that its outlines are smooth. */
    private static final double MEASURED_AT = 100;
    private static final double NO_SHADOW = 0.001;
    private static final long SEED = 23;
    private static final float FAINTEST = 0.01f;
    /** Each look's frame in shares of its size, the middle of its picture and how far it reaches; asked, never walked. */
    private static final KeptPictures.Part<Map<Object, Frame>> FRAMES = KeptPictures.Part.of(_ -> new HashMap<>());

    private StatusMasses() {
    }

    private record Frame(double centreX, double centreY, double reach) {
    }

    private record Kept(Object look, int sizeStep, SceneLight light) {
    }

    /**
     * Places the masses {@code look} names on their ground point {@code x, y}, a unit of them {@code size} board pixels,
     * under {@code light}, {@code alpha} opaque. {@code look} must name what {@code masses} builds whole: two equal looks
     * build the same masses.
     */
    static void paint(Graphics2D g2, Object look, Supplier<Being> masses, float x, float y, double size, SceneLight light,
            float alpha) {
        if (alpha <= FAINTEST || size <= 0) {
            return;
        }
        int sizeStep = (int) Math.round(Math.log(size) / Math.log(2) * SIZE_STEPS_PER_DOUBLING);
        double kept = Math.pow(2, sizeStep / SIZE_STEPS_PER_DOUBLING);
        Frame frame = KeptPictures.current().part(FRAMES).computeIfAbsent(look, _ -> measured(masses.get()));
        double centreX = frame.centreX() * kept;
        double centreY = frame.centreY() * kept;
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        }
        Stamps.paint(g2, new Kept(look, sizeStep, light), (float) (x + centreX), (float) (y + centreY),
                frame.reach() * kept + 1, g -> {
                    g.translate(-centreX, -centreY);
                    BeingPainter.paint(g, masses.get(), 0, kept, light, SEED);
                });
        g2.setComposite(composite);
    }

    private static Frame measured(Being being) {
        Rectangle2D box = BeingPainter.bounds(being, BeingPainter.silhouette(being, 0, MEASURED_AT, SEED), 0, MEASURED_AT);
        return new Frame(box.getCenterX() / MEASURED_AT, box.getCenterY() / MEASURED_AT,
                Math.max(box.getWidth(), box.getHeight()) / 2 / MEASURED_AT);
    }

    /** Masses in a unit of one, round their ground point: {@code x} east, {@code y} toward the eye, {@code z} up. */
    static final class Sketch {

        private final List<BeingPart> parts = new ArrayList<>();

        private static BeingPoint at(double x, double y, double z) {
            return new BeingPoint(x, y, z);
        }

        Sketch ball(double x, double y, double z, double r, Color color) {
            this.parts.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.SOFT));
            return this;
        }

        Sketch stone(double x, double y, double z, double r, Color color) {
            this.parts.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.STONE));
            return this;
        }

        /** A light: one flat tone. */
        Sketch lamp(double x, double y, double z, double r, Color color) {
            this.parts.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.LAMP));
            return this;
        }

        /** A see-through ball: a pale tone, a lit edge and a glint. */
        Sketch sheer(double x, double y, double z, double r, Color color, double alpha) {
            this.parts.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.SHEER).withAlpha(alpha));
            return this;
        }

        Sketch limb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color color) {
            this.parts.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, color));
            return this;
        }

        /** A bar of light that tapers: a tongue of flame, a glowing band. */
        Sketch flow(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color color) {
            this.parts.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, color).as(BeingPart.Material.LAMP));
            return this;
        }

        Sketch halo(double x, double y, double z, double r, Color color, double alpha) {
            this.parts.add(new BeingPart.Halo(at(x, y, z), r, color, Math.clamp(alpha, 0, 1)));
            return this;
        }

        Being done() {
            return new Being(List.copyOf(this.parts), 0, NO_SHADOW);
        }
    }
}
