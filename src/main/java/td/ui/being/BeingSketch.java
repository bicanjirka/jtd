package td.ui.being;

import td.util.ThreadConfined;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * A being under construction, one pose of it: a design adds its masses here in its own space (in body radii, facing
 * {@code +x}, {@code z} up from the ground) and takes the finished {@link Being}.
 *
 * <p>The masses: {@link #ball}, {@link #stone}, {@link #lamp}, {@link #limb}, {@link #beam}, {@link #uprightBeam} and
 * {@link #plate} are solid; {@link #sheer}, {@link #sheerLimb} and {@link #sheerHead} are see-through (glass, a cloud, a
 * ghost's sheet, a mirror image); {@link #wing} is a see-through oval; {@link #head} and {@link #stoneHead} carry a face;
 * {@link #crescent} is a ball with a round bite out of it; {@link #mark} paints a flat line on a surface (a clock's
 * hands, a rune, a cross); {@link #halo} is light over everything. Each is depth-sorted with the rest; a part never
 * needs to be faked from others.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class BeingSketch {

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
    public BeingSketch ball(double x, double y, double z, double r, Color color) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.SOFT));
    }

    /** A lumpy stone, its lumps turning with the being. */
    public BeingSketch stone(double x, double y, double z, double r, Color color) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.STONE));
    }

    /** A light: one flat bright tone. */
    public BeingSketch lamp(double x, double y, double z, double r, Color color) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.LAMP));
    }

    /** A soft head with a face on the side it faces. */
    public BeingSketch head(double x, double y, double z, double r, Color color, Face face) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.SOFT).withFace(face));
    }

    /** A stone head with a face. */
    public BeingSketch stoneHead(double x, double y, double z, double r, Color color, Face face) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.STONE).withFace(face));
    }

    /** A see-through ball, {@code alpha} opaque: pale, with a lit edge and a glint that stay whole. */
    public BeingSketch sheer(double x, double y, double z, double r, Color color, double alpha) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.SHEER).withAlpha(alpha));
    }

    /** A see-through head with a face, its eyes and patch solid. */
    public BeingSketch sheerHead(double x, double y, double z, double r, Color color, double alpha, Face face) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.SHEER).withAlpha(alpha).withFace(face));
    }

    /**
     * A soft ball with a round bite out of it, as the eye sees it: the disc of {@code biteR} round
     * ({@code biteX, biteY, biteZ}), which turns with the being. A crescent moon, a cup, a hollow.
     */
    public BeingSketch crescent(double x, double y, double z, double r, double biteX, double biteY, double biteZ, double biteR,
            Color color) {
        return this.add(BeingPart.Ball.of(at(x, y, z), r, color, BeingPart.Material.SOFT)
                .withBite(new BeingPart.Bite(at(biteX, biteY, biteZ), biteR)));
    }

    /** A soft mass swept from one place to another, its radius changing on the way. */
    public BeingSketch limb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color color) {
        return this.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, color));
    }

    /** A see-through mass swept from one place to another, {@code alpha} opaque. */
    public BeingSketch sheerLimb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color color,
            double alpha) {
        return this.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, color).as(BeingPart.Material.SHEER)
                .withAlpha(alpha));
    }

    /** A bar of light of one radius, from one place to another. */
    public BeingSketch beam(double x0, double y0, double z0, double x1, double y1, double z1, double r, Color color) {
        return this.add(BeingPart.Limb.soft(at(x0, y0, z0), r, at(x1, y1, z1), r, color).as(BeingPart.Material.LAMP));
    }

    /**
     * A bar of light held square to the eye whichever way the being faces: it goes where the being goes but never turns
     * with it, so a sign on it always reads the same. Give it its length along {@code x}, which shows across the screen.
     */
    public BeingSketch uprightBeam(double x0, double y0, double z0, double x1, double y1, double z1, double r, Color color) {
        return this.add(BeingPart.Limb.soft(at(x0, y0, z0), r, at(x1, y1, z1), r, color).as(BeingPart.Material.LAMP)
                .heldUpright());
    }

    /**
     * A thin plate round its middle, reaching {@code across} and {@code up} from it ({@code x, y, z} half-axes);
     * {@code squareness} below one squares its corners.
     */
    public BeingSketch plate(double x, double y, double z, double[] across, double[] up, double squareness, Color front, Color back) {
        return this.add(BeingPart.Plate.of(at(x, y, z), at(across[0], across[1], across[2]), at(up[0], up[1], up[2]), front, back)
                .withSquareness(squareness));
    }

    /** A see-through wing round its middle, reaching {@code across} and {@code up} from it, {@code alpha} opaque. */
    public BeingSketch wing(double x, double y, double z, double[] across, double[] up, Color color, double alpha) {
        return this.add(BeingPart.Veil.wing(at(x, y, z), at(across[0], across[1], across[2]), at(up[0], up[1], up[2]), color)
                .withAlpha(alpha));
    }

    /**
     * A flat line {@code width} wide painted through {@code path} ({@code x, y, z} triples) on a surface that faces
     * {@code normal}: shown only while that surface is turned toward the eye. Lay it on the surface, through its middle.
     */
    public BeingSketch mark(Color color, double width, double[] normal, double... path) {
        List<BeingPoint> points = new ArrayList<>(path.length / 3);
        for (int i = 0; i + 2 < path.length; i += 3) {
            points.add(at(path[i], path[i + 1], path[i + 2]));
        }
        return this.add(new BeingPart.Mark(points, at(normal[0], normal[1], normal[2]), width, color));
    }

    /** The soft halo round a light, {@code radius} wide and {@code alpha} strong at its middle. */
    public BeingSketch halo(double x, double y, double z, double radius, Color color, double alpha) {
        return this.add(new BeingPart.Halo(at(x, y, z), radius, color, alpha));
    }

    /** Floats this far over its shadow. */
    public BeingSketch hover(double height) {
        this.hover = height;
        return this;
    }

    /** Casts a shadow this wide: about as wide as its feet stand. */
    public BeingSketch shadow(double width) {
        this.shadow = width;
        return this;
    }

    public Being done() {
        return new Being(this.parts, this.hover, this.shadow);
    }

    /**
     * The being sinking as it dies, {@code gone} of the way from standing (0) to gone (1): it settles into the ground and
     * spreads a little, its hover with it. The plain way to die for a being whose material has no death of its own.
     */
    public Being sinking(double gone) {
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
