package td.ui.enemy;

import td.util.ThreadConfined;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * A being under construction, one pose of it: a design adds its masses here in its own space (in body radii, facing
 * {@code +x}, {@code z} up from the ground) and takes the finished {@link Being}.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class BeingSketch {

    private static final double USUAL_SHADOW = 0.8;
    private static final double SINK = 0.6;
    private static final double SPREAD = 0.25;

    private final List<BeingPart> parts = new ArrayList<>();
    private double hover;
    private double shadow = USUAL_SHADOW;

    private static BeingPoint at(double x, double y, double z) {
        return new BeingPoint(x, y, z);
    }

    /** A soft round mass. */
    BeingSketch ball(double x, double y, double z, double r, Color color) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.SOFT));
    }

    /** A lumpy stone, its lumps turning with the being. */
    BeingSketch stone(double x, double y, double z, double r, Color color) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.STONE));
    }

    /** A light: one flat bright tone. */
    BeingSketch lamp(double x, double y, double z, double r, Color color) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.LAMP));
    }

    /** A soft head with a face on the side it faces. */
    BeingSketch head(double x, double y, double z, double r, Color color, Face face) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.SOFT).withFace(face));
    }

    /** A stone head with a face. */
    BeingSketch stoneHead(double x, double y, double z, double r, Color color, Face face) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.STONE).withFace(face));
    }

    /** A soft mass swept from one place to another, its radius changing on the way. */
    BeingSketch limb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color color) {
        return this.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, color));
    }

    /** A bar of light of one radius, from one place to another. */
    BeingSketch beam(double x0, double y0, double z0, double x1, double y1, double z1, double r, Color color) {
        return this.add(BeingPart.Limb.soft(at(x0, y0, z0), r, at(x1, y1, z1), r, color).as(BeingPart.Material.LAMP));
    }

    /**
     * A thin plate round its middle, reaching {@code across} and {@code up} from it ({@code x, y, z} half-axes);
     * {@code squareness} below one squares its corners.
     */
    BeingSketch plate(double x, double y, double z, double[] across, double[] up, double squareness, Color front, Color back) {
        return this.add(BeingPart.Plate.of(at(x, y, z), at(across[0], across[1], across[2]), at(up[0], up[1], up[2]), front, back)
                .withSquareness(squareness));
    }

    /** A see-through wing round its middle, reaching {@code across} and {@code up} from it, {@code alpha} opaque. */
    BeingSketch wing(double x, double y, double z, double[] across, double[] up, Color color, double alpha) {
        return this.add(BeingPart.Veil.wing(at(x, y, z), at(across[0], across[1], across[2]), at(up[0], up[1], up[2]), color)
                .withAlpha(alpha));
    }

    /** The soft halo round a light, {@code radius} wide and {@code alpha} strong at its middle. */
    BeingSketch halo(double x, double y, double z, double radius, Color color, double alpha) {
        return this.add(new BeingPart.Halo(at(x, y, z), radius, color, alpha));
    }

    /** Floats this far over its shadow. */
    BeingSketch hover(double height) {
        this.hover = height;
        return this;
    }

    /** Casts a shadow this wide: about as wide as its feet stand. */
    BeingSketch shadow(double width) {
        this.shadow = width;
        return this;
    }

    Being done() {
        return new Being(this.parts, this.hover, this.shadow);
    }

    /**
     * The being sinking as it dies, {@code gone} of the way from standing (0) to gone (1): it settles into the ground and
     * spreads a little, its hover with it. The plain way to die for a being whose material has no death of its own.
     */
    Being sinking(double gone) {
        double height = 1 - SINK * gone;
        double width = 1 + SPREAD * gone;
        return new Being(this.parts.stream().map(part -> part.squashed(height, width)).toList(), this.hover * height,
                this.shadow * width);
    }

    private BeingSketch add(BeingPart part) {
        this.parts.add(part);
        return this;
    }
}
