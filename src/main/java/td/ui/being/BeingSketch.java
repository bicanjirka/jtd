package td.ui.being;

import td.util.ThreadConfined;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * A being under construction, one pose of it: a design adds its masses here in its own space (in body radii, facing
 * {@code +x}, {@code z} up from the ground) and takes the finished {@link Being}.
 *
 * <p>The masses: {@link #ball}, {@link #stone}, {@link #lamp}, {@link #limb}, {@link #beam}, {@link #uprightBeam} and
 * {@link #plate} are solid, and {@link #flow} is a tapering bar of light; {@link #sheer}, {@link #sheerLimb} and
 * {@link #sheerHead} are see-through (glass, a cloud, a ghost's sheet, a mirror image); {@link #wing} is a see-through
 * oval; {@link #head} and {@link #stoneHead} carry a face; {@link #crescent} is a ball with a round bite out of it;
 * {@link #mark} paints a flat line on a surface (a clock's hands, a rune, a cross); {@link #halo} is light over
 * everything; {@link #shed} is what falls or flies off the body, grains, rain or sparks. Each is depth-sorted with the
 * rest; a part never needs to be faked from others.
 *
 * <p>A being is painted by one hand, chosen as it is begun: {@code new BeingSketch()} in gouache, {@link #smooth} round
 * in flat tones. The masses are the same: a design says what each is made of, never how it takes the light. What a smooth
 * being is made of besides: {@link #horn} is a hard point whose tip may be of another tone, {@link #bend} soft matter that
 * bends, {@link #slab} a flat piece laid on a mass, {@link #band} and {@link #stripe} go round one. {@link #seated} holds
 * what sits on a body to it however the being turns.
 *
 * <p>A tower's work adds the masses of stone and craft: {@link #stoneLimb}, {@link #drum} and {@link #block} are solid;
 * {@link #glass} is a see-through ball that holds what is inside it;
 * {@link #shard} is a crystal of one to three facets, {@link #facet} a flat face of cut stone and {@link #crag} a block of it;
 * {@link #cut} is a bar of flat faces, for a body cast or hewn in planes. {@link #turned} builds a part along {@code +x} and turns it,
 * {@link #bones} declares what an x-ray shows of it, {@link #upright} stretches a token's heights so it stands true on screen, and {@link #grow} makes a tier's work larger.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class BeingSketch {

    private static final double USUAL_SHADOW = 0.8;
    private static final double SINK = 0.6;
    private static final double SPREAD = 0.25;
    /** A diamond's and a square's corners, as {@link #plate}'s squareness. */
    private static final double DIAMOND = 2;
    private static final double SQUARE = 0.12;
    private static final double DRUM_LID = 0.002;
    private static final double DRUM_LID_SHARE = 0.96;
    private static final double SHARD_FACE_AHEAD = 0.3;
    private static final double SHARD_LIT = 0.22;
    private static final double SHARD_SHADE = 0.3;
    private static final double SHARD_CORE_FOOT = 0.62;
    private static final double SHARD_CORE_TIP = 0.08;
    private static final double SHARD_CORE_HEIGHT = 0.92;
    private static final double SHARD_CORE_SHADE = 0.18;
    private static final double SHARD_FACET_DEPTH = 0.55;
    private static final double SHARD_FACET_LIT = 0.34;
    private static final double SHARD_FACET_STEP = 0.13;
    private static final double SHARD_FACET_SHADE_STEP = 0.08;
    private static final double SHARD_FACET_SPREAD = 0.12;
    private static final double SHARD_FACET_AHEAD = 0.02;
    /** How far along the being a {@link #cut} bar runs to be lying rather than standing. */
    private static final double CUT_LYING = 0.7;
    /** The shares of its life in which what is shed grows in and shrinks away. */
    private static final double SHED_IN = 0.2;
    private static final double SHED_OUT = 0.3;
    /** Too small to be seen, yet there: every pose of a stride then has as many pieces, and each keeps its own paint. */
    private static final double SHED_SPECK = 0.01;

    /** A slab's edge: how dark against its face, how wide a share of it, and how far the face stands over it. */
    private static final double SLAB_EDGE = 0.45;
    private static final double SLAB_FACE = 0.78;
    private static final double SLAB_RISE = 0.05;
    private static final int SLAB_CORNERS = 8;
    private static final int BEND_STEPS = 8;
    /** How far back a wing leans for how far it reaches out. */
    private static final double WING_SWEEP = 0.5;

    private final Being.Style style;
    private final List<Being.Mass> parts = new ArrayList<>();
    private final List<Being.Mass> shed = new ArrayList<>();
    /** Where the masses added now are sorted. */
    private Optional<BeingPoint> seat = Optional.empty();
    private Optional<List<Bone>> bones = Optional.empty();
    private double hover;
    private double shadow = USUAL_SHADOW;
    /** What {@link #upright} stretches the heights of the masses added inside it by, and from which height. */
    private double stretch = 1;
    private double stretchedFrom;

    /** A being painted in gouache. */
    public BeingSketch() {
        this(Being.Style.PAINTED);
    }

    private BeingSketch(Being.Style style) {
        this.style = style;
    }

    /** A being round and smooth in a few flat tones, whose hard faces keep their tones as it turns. */
    public static BeingSketch smooth() {
        return new BeingSketch(Being.Style.SMOOTH);
    }

    private BeingPoint at(double x, double y, double z) {
        return new BeingPoint(x, y, this.stretchedFrom + (z - this.stretchedFrom) * this.stretch);
    }

    private BeingPoint vector(double x, double y, double z) {
        return new BeingPoint(x, y, z * this.stretch);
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
        return this.add(BeingPart.Plate.of(at(x, y, z), vector(across[0], across[1], across[2]), vector(up[0], up[1], up[2]),
                front, back).withSquareness(squareness));
    }

    /** A see-through wing round its middle, reaching {@code across} and {@code up} from it, {@code alpha} opaque. */
    public BeingSketch wing(double x, double y, double z, double[] across, double[] up, Color color, double alpha) {
        return this.add(BeingPart.Veil.wing(at(x, y, z), vector(across[0], across[1], across[2]), vector(up[0], up[1], up[2]),
                color).withAlpha(alpha));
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
        return this.add(new BeingPart.Mark(points, vector(normal[0], normal[1], normal[2]), width, color));
    }

    /**
     * A flat face of cut stone through {@code corners} ({@code x, y, z} each), whose outer side is the one turned away
     * from {@code (fromX, fromY, fromZ)}; one that {@code shines} is a light.
     */
    public BeingSketch facet(Color color, boolean shines, double fromX, double fromY, double fromZ, List<double[]> corners) {
        return this.facet(color, shines ? BeingPart.Facet.Finish.SHINING : BeingPart.Facet.Finish.CUT, at(fromX, fromY, fromZ),
                corners);
    }

    /** A flat face through {@code corners}, its outer side turned away from {@code from}, in one of three flat tones. */
    public BeingSketch flatFacet(Color color, BeingPoint from, List<double[]> corners) {
        return this.facet(color, BeingPart.Facet.Finish.FLAT, at(from.x(), from.y(), from.z()), corners);
    }

    /**
     * A face as {@link #flatFacet} lays it on a painted being that never turns: cut in {@code lit} where it faces the light and in
     * {@code shaded} where it is turned from it, for a matter whose two sides lie further apart than one colour's tones.
     */
    public BeingSketch flatFacet(Color lit, Color shaded, BeingPoint from, List<double[]> corners) {
        BeingPoint inside = at(from.x(), from.y(), from.z());
        BeingPart.Facet laid = turnedFrom(inside, lit, BeingPart.Facet.Finish.FLAT, corners);
        return this.add(GouachePainter.isShaded(laid) ? turnedFrom(inside, shaded, BeingPart.Facet.Finish.FLAT, corners) : laid);
    }

    /** A face as {@link #flatFacet} lays it, in the light one of its tones however it is turned. */
    public BeingSketch litFacet(Color color, BeingPoint from, List<double[]> corners) {
        return this.facet(color, BeingPart.Facet.Finish.LIT, at(from.x(), from.y(), from.z()), corners);
    }

    /**
     * The masses {@code sitting} adds go before or behind their neighbours all together, as if they stood at one point
     * ({@code x, y, z}), the later in front of the earlier. Give a body and all that sits on it (its shoulders, then its
     * head) the body's own middle: then nothing on it ever jumps in front of another as it turns.
     */
    public BeingSketch seated(double x, double y, double z, Consumer<BeingSketch> sitting) {
        Optional<BeingPoint> before = this.seat;
        this.seat = before.or(() -> Optional.of(at(x, y, z)));
        sitting.accept(this);
        this.seat = before;
        return this;
    }

    private BeingSketch facet(Color color, BeingPart.Facet.Finish finish, BeingPoint from, List<double[]> corners) {
        return this.add(turnedFrom(from, color, finish, corners));
    }

    /** The face through {@code corners}, its outer side turned away from {@code from}. */
    private BeingPart.Facet turnedFrom(BeingPoint from, Color color, BeingPart.Facet.Finish finish, List<double[]> corners) {
        List<BeingPoint> points = new ArrayList<>(corners.stream().map(corner -> at(corner[0], corner[1], corner[2])).toList());
        BeingPart.Facet facet = new BeingPart.Facet(points, color, finish);
        BeingPoint middle = facet.middle();
        BeingPoint normal = facet.normal();
        if (normal.x() * (middle.x() - from.x()) + normal.y() * (middle.y() - from.y()) + normal.z() * (middle.z() - from.z()) < 0) {
            Collections.reverse(points);
            return new BeingPart.Facet(points, color, finish);
        }
        return facet;
    }

    /**
     * A block of cut stone of {@code sides} walls round a flat top: from {@code z0}, {@code r0} wide, up to {@code z1},
     * {@code r1} wide there.
     */
    public BeingSketch crag(double x, double y, double z0, double r0, double z1, double r1, int sides, Color color) {
        List<double[]> top = new ArrayList<>();
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * (i + 0.5) / sides;
            double b = 2 * Math.PI * (i + 1.5) / sides;
            top.add(new double[] {x + r1 * Math.cos(a), y + r1 * Math.sin(a), z1});
            this.facet(color, false, x, y, (z0 + z1) / 2, List.of(
                    new double[] {x + r0 * Math.cos(a), y + r0 * Math.sin(a), z0},
                    new double[] {x + r0 * Math.cos(b), y + r0 * Math.sin(b), z0},
                    new double[] {x + r1 * Math.cos(b), y + r1 * Math.sin(b), z1}, top.get(i)));
        }
        return this.facet(color, false, x, y, z0, top);
    }

    /**
     * A bar of {@code sides} flat faces from one place, {@code r0} round, to another, {@code r1} round, closed at both
     * ends, each face in one of three flat tones: a limb, a horn or a neck cut as from cast metal or hewn hide.
     */
    public BeingSketch cut(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, int sides,
            Color color) {
        return this.cut(new double[] {x0, y0, z0}, new double[] {x1, y1, z1}, new double[] {r0, r1}, new double[] {r0, r1}, sides,
                color);
    }

    /**
     * A {@link #cut} bar of another breadth than depth: {@code wide} across the being (its start and its end) and
     * {@code deep} the other way across the bar, so a chest is broad and flat and a hull long and low.
     */
    public BeingSketch cut(double[] from, double[] to, double[] wide, double[] deep, int sides, Color color) {
        if (Arrays.equals(from, to)) {
            throw new IllegalArgumentException("A cut bar from " + Arrays.toString(from) + " to itself has no way to lie");
        }
        double[] along = unit(to[0] - from[0], to[1] - from[1], to[2] - from[2]);
        // Across is the being's breadth for a bar that stands and for one that lies along it alike.
        double[] side = Math.abs(along[0]) < CUT_LYING ? unit(0, along[2], -along[1]) : unit(along[1], -along[0], 0);
        double[] front = {side[1] * along[2] - side[2] * along[1], side[2] * along[0] - side[0] * along[2],
            side[0] * along[1] - side[1] * along[0]};
        BeingPoint middle = new BeingPoint((from[0] + to[0]) / 2, (from[1] + to[1]) / 2, (from[2] + to[2]) / 2);
        return this.whole(middle, bar -> bar.faces(from, to, wide, deep, sides, color, new double[][] {side, front}, middle));
    }

    /** What {@code cut} lays, on a smooth being sorted as the one mass it is. */
    private BeingSketch whole(BeingPoint middle, Consumer<BeingSketch> cut) {
        if (this.style == Being.Style.SMOOTH) {
            return this.seated(middle.x(), middle.y(), middle.z(), cut);
        }
        cut.accept(this);
        return this;
    }

    private void faces(double[] from, double[] to, double[] wide, double[] deep, int sides, Color color, double[][] round,
            BeingPoint middle) {
        double[] side = round[0];
        double[] front = round[1];
        List<double[]> start = new ArrayList<>(sides);
        List<double[]> end = new ArrayList<>(sides);
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * (i + 0.5) / sides;
            double c = 2 * Math.PI * (i + 1.5) / sides;
            start.add(round(from, side, front, wide[0], deep[0], a));
            end.add(round(to, side, front, wide[1], deep[1], a));
            this.flatFacet(color, middle, List.of(start.get(i), round(from, side, front, wide[0], deep[0], c),
                    round(to, side, front, wide[1], deep[1], c), end.get(i)));
        }
        this.flatFacet(color, middle, start);
        this.flatFacet(color, middle, end);
    }

    /**
     * A hard point of {@code sides} flat walls from {@code from}, {@code r0} round, to {@code to}, {@code r1} round, the last
     * {@code tipShare} of it in {@code tip}, none of it at 0: a horn, a crag, a sting.
     */
    public BeingSketch horn(double[] from, double r0, double[] to, double r1, int sides, Color color, double tipShare, Color tip) {
        if (tipShare <= 0 || tipShare >= 1) {
            return this.cut(from[0], from[1], from[2], r0, to[0], to[1], to[2], r1, sides, tipShare <= 0 ? color : tip);
        }
        double[] neck = new double[3];
        for (int i = 0; i < neck.length; i++) {
            neck[i] = to[i] + (from[i] - to[i]) * tipShare;
        }
        double r = r1 + (r0 - r1) * tipShare;
        return this.whole(new BeingPoint((from[0] + to[0]) / 2, (from[1] + to[1]) / 2, (from[2] + to[2]) / 2), horn -> horn
                .cut(from[0], from[1], from[2], r0, neck[0], neck[1], neck[2], r, sides, color)
                .cut(neck[0], neck[1], neck[2], r, to[0], to[1], to[2], r1, sides, tip));
    }

    /**
     * Soft matter that bends smoothly from {@code root} through {@code middle} to {@code end} ({@code x, y, z} and how thick
     * it is there), its last {@code tipShare} in {@code tip}, none of it at 0: a hood's peak, a tail, a sting. It grows out of
     * what its root lies in without an edge there.
     */
    public BeingSketch bend(double[] root, double[] middle, double[] end, Color color, double tipShare, Color tip) {
        List<BeingPart.Knot> path = new ArrayList<>(BEND_STEPS + 1);
        for (int i = 0; i <= BEND_STEPS; i++) {
            double t = (double) i / BEND_STEPS;
            double[] knot = new double[root.length];
            for (int k = 0; k < knot.length; k++) {
                // The curve that is at the middle point half way.
                double pull = 2 * middle[k] - (root[k] + end[k]) / 2;
                knot[k] = (1 - t) * (1 - t) * root[k] + 2 * t * (1 - t) * pull + t * t * end[k];
            }
            path.add(new BeingPart.Knot(at(knot[0], knot[1], knot[2]), Math.max(0, knot[3])));
        }
        return this.add(new BeingPart.Bend(path, color, tip, (int) Math.round(BEND_STEPS * (1 - Math.clamp(tipShare, 0, 1)))));
    }

    /**
     * A pair of see-through wings rooted at {@code root} on either side of the middle, swept back, {@code length} long and
     * half {@code width} wide, {@code flap} radians up from flat: always over the back and never edge-on to the eye while it
     * stays under a right angle's half.
     */
    public BeingSketch wings(double[] root, double length, double width, double flap, Color color, double alpha) {
        for (int side = -1; side <= 1; side += 2) {
            double[] out = {-WING_SWEEP * length / 2, side * Math.cos(flap) * length / 2, Math.sin(flap) * length / 2};
            this.wing(root[0] + out[0], side * root[1] + out[1], root[2] + out[2], out,
                    new double[] {width, side * WING_SWEEP * width, 0}, color, alpha);
        }
        return this;
    }

    /**
     * A flat piece laid on a mass round {@code middle}, its face turned {@code lean} radians back from straight up,
     * reaching {@code along} the being and {@code across} it, with a dark edge: a plate, a patch.
     */
    public BeingSketch slab(double[] middle, double lean, double along, double across, Color color) {
        double[] ahead = {Math.cos(lean), Math.sin(lean)};
        double[] up = {-Math.sin(lean), Math.cos(lean)};
        List<double[]> edge = new ArrayList<>(SLAB_CORNERS);
        List<double[]> face = new ArrayList<>(SLAB_CORNERS);
        for (int i = 0; i < SLAB_CORNERS; i++) {
            double a = 2 * Math.PI * (i + 0.5) / SLAB_CORNERS;
            double c = along * Math.cos(a);
            double y = middle[1] + across * Math.sin(a);
            double cf = c * SLAB_FACE;
            edge.add(new double[] {middle[0] + ahead[0] * c, y, middle[2] + ahead[1] * c});
            face.add(new double[] {middle[0] + ahead[0] * cf + up[0] * SLAB_RISE, middle[1] + (y - middle[1]) * SLAB_FACE,
                middle[2] + ahead[1] * cf + up[1] * SLAB_RISE});
        }
        BeingPoint under = new BeingPoint(middle[0] - up[0], middle[1], middle[2] - up[1]);
        return this.whole(new BeingPoint(middle[0], middle[1], middle[2]), slab -> slab
                .facet(BeingPainter.mix(color, Color.BLACK, SLAB_EDGE), true, under.x(), under.y(), under.z(), edge)
                .flatFacet(color, under, face));
    }

    /** A stripe round a mass between two rings, {@code r0} wide round {@code from} and {@code r1} wide round {@code to}. */
    public BeingSketch band(Color color, double[] from, double r0, double[] to, double r1) {
        return this.add(new BeingPart.Band(new BeingPart.Knot(at(from[0], from[1], from[2]), r0),
                new BeingPart.Knot(at(to[0], to[1], to[2]), r1), color));
    }

    /**
     * A stripe across the back of a ball of {@code r} round ({@code x}, {@code y}, {@code z}), from {@code behind} to
     * {@code ahead} of its middle.
     */
    public BeingSketch stripe(double x, double y, double z, double r, double behind, double ahead, Color color) {
        return this.band(color, new double[] {x + behind, y, z}, Math.sqrt(Math.max(0, r * r - behind * behind)),
                new double[] {x + ahead, y, z}, Math.sqrt(Math.max(0, r * r - ahead * ahead)));
    }

    private static double[] round(double[] at, double[] side, double[] front, double wide, double deep, double angle) {
        double c = wide * Math.cos(angle);
        double s = deep * Math.sin(angle);
        return new double[] {at[0] + side[0] * c + front[0] * s, at[1] + side[1] * c + front[1] * s, at[2] + side[2] * c + front[2] * s};
    }

    private static double[] unit(double x, double y, double z) {
        double length = Math.sqrt(x * x + y * y + z * z);
        return new double[] {x / length, y / length, z / length};
    }

    /** The soft halo round a light, {@code radius} wide and {@code alpha} strong at its middle. */
    public BeingSketch halo(double x, double y, double z, double radius, Color color, double alpha) {
        return this.add(new BeingPart.Halo(at(x, y, z), radius, color, alpha));
    }

    /** A stone mass swept from one place to another, its lumps turning with the work. */
    public BeingSketch stoneLimb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1,
            Color color) {
        return this.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, color).as(BeingPart.Material.STONE));
    }

    /** A bar of light that tapers from one place to another: a wisp in glass, a lit sliver, a glowing band. */
    public BeingSketch flow(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color color) {
        return this.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, color).as(BeingPart.Material.LAMP));
    }

    /**
     * A see-through ball where {@code (x, y, z)} shows, sorted {@code ahead} nearer the eye, so what is inside it is
     * painted under it.
     */
    public BeingSketch glass(double x, double y, double z, double r, Color color, double alpha, double ahead) {
        return this.sheer(x, y + ahead, z + ahead / BeingPainter.LIFT, r, color, alpha);
    }

    /**
     * A crystal from {@code (x, y, z)} up {@code h}, {@code r} wide at its waist, leaning {@code lean} of its height
     * toward {@code bearing}, in {@code facets} diamond facets: three round a core for a great one, two round a core for
     * a middling one, one flat facet toward the eye and no core for a small one, which reads as a crystal at its size.
     */
    public BeingSketch shard(double x, double y, double z, double h, double r, double lean, double bearing, Color color,
            int facets) {
        double tx = x + Math.cos(bearing) * lean * h;
        double ty = y + Math.sin(bearing) * lean * h;
        double mx = (x + tx) / 2;
        double my = (y + ty) / 2;
        double[] up = {(tx - x) / 2, (ty - y) / 2, h / 2};
        if (facets <= 1) {
            return this.plate(mx, my + r * SHARD_FACE_AHEAD, z + h / 2, new double[] {r, 0, 0}, up, DIAMOND,
                    BeingPainter.mix(color, Color.WHITE, SHARD_LIT), BeingPainter.mix(color, Color.BLACK, SHARD_SHADE));
        }
        this.limb(x, y, z, r * SHARD_CORE_FOOT, tx, ty, z + h * SHARD_CORE_HEIGHT, r * SHARD_CORE_TIP,
                BeingPainter.mix(color, Color.BLACK, SHARD_CORE_SHADE));
        for (int i = 0; i < facets; i++) {
            double a = Math.toRadians(facets >= 3 ? 30 + 60 * i : 50 + 80 * i);
            double[] across = {Math.cos(a) * r, Math.sin(a) * r * SHARD_FACET_DEPTH, 0};
            Color front = BeingPainter.mix(color, Color.WHITE, SHARD_FACET_LIT - SHARD_FACET_STEP * i);
            Color back = BeingPainter.mix(color, Color.BLACK, SHARD_SHADE + SHARD_FACET_SHADE_STEP * i);
            this.plate(mx + Math.sin(a) * r * SHARD_FACET_SPREAD, my + SHARD_FACET_AHEAD * (2 - i), z + h / 2, across, up,
                    DIAMOND, front, back);
        }
        return this;
    }

    /**
     * A square block from {@code z0} to {@code z1}, {@code half} wide each way: the wall that faces the eye and the flat
     * top, which is all of it a viewer from the front and above sees.
     */
    public BeingSketch block(double x, double y, double z0, double z1, double half, Color wall, Color top) {
        double mid = (z0 + z1) / 2;
        // Across runs right to left so the wall turns its face to the eye and is painted in its own colour.
        this.plate(x, y + half, mid, new double[] {-half, 0, 0}, new double[] {0, 0, (z1 - z0) / 2}, SQUARE, wall,
                BeingPainter.mix(wall, Color.BLACK, SHARD_SHADE));
        return this.plate(x, y, z1, new double[] {half, 0, 0}, new double[] {0, half, 0}, SQUARE, top, top);
    }

    /** A round drum standing from {@code z0} to {@code z1}: a painted side under a flat top in {@code top}. */
    public BeingSketch drum(double x, double y, double z0, double z1, double r0, double r1, Color side, Color top) {
        this.limb(x, y, z0, r0, x, y, z1, r1, side);
        return this.lamp(x, y, z1 + DRUM_LID, r1 * DRUM_LID_SHARE, top);
    }

    /** What {@code part} builds along {@code +x}, turned {@code radians} in plan round the being's point. */
    public BeingSketch turned(double radians, Consumer<BeingSketch> part) {
        BeingSketch built = this.inner(1, 0);
        part.accept(built);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        built.parts.forEach(each -> this.take(each.turned(cos, sin, 0)));
        built.shed.forEach(each -> this.shed.add(each.turned(cos, sin, 0)));
        return this;
    }

    /**
     * What falls or flies off the body, {@code life} of the way from leaving it (0) to gone (1): what {@code piece} builds
     * where it is now, which grows in and shrinks away round its middle over that life, so it is never seen to start or to
     * end. It is no part of the body: nothing that hangs on the body's reach is placed by it, and an x-ray shows none of it.
     */
    public BeingSketch shed(double life, Consumer<BeingSketch> piece) {
        BeingSketch built = this.inner(1, 0);
        piece.accept(built);
        double size = Math.clamp(Math.min(life / SHED_IN, (1 - life) / SHED_OUT), SHED_SPECK, 1);
        built.parts.stream().map(each -> new Being.Mass(PartGrowth.shrunk(each.part(), size), Optional.empty(), true))
                .forEach(this.shed::add);
        return this;
    }

    /** Adds a mass built apart: where this sketch seats its masses now, it is seated too. */
    private void take(Being.Mass built) {
        this.parts.add(new Being.Mass(built.part(), this.seat.or(built::seat), built.shed()));
    }

    /** How many masses it has so far: where {@link #grow} starts from. */
    public int count() {
        return this.parts.size();
    }

    /**
     * The masses added since the {@code from}th grown {@code by} round the point (0, 0, {@code base}), their sizes with
     * them: a tier's larger work on its footing. Halos keep their reach.
     */
    public BeingSketch grow(int from, double by, double base) {
        for (int i = from; i < this.parts.size(); i++) {
            BeingPoint round = new BeingPoint(0, 0, base);
            Being.Mass mass = this.parts.get(i);
            this.parts.set(i, new Being.Mass(PartGrowth.grown(mass.part(), by, round),
                    mass.seat().map(point -> PartGrowth.grown(point, by, round)),
                    mass.shed()));
        }
        return this;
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

    /** Declares its bones, so that none are read off its masses. */
    public BeingSketch bones(List<Bone> declared) {
        this.bones = Optional.of(Stream.concat(this.bones.stream().flatMap(List::stream), declared.stream()).toList());
        return this;
    }

    public Being done() {
        return new Being(this.style, this.masses().toList(), this.hover, this.shadow, this.bones);
    }

    /**
     * The being sinking as it dies, {@code gone} of the way from standing (0) to gone (1): it settles into the ground and
     * spreads a little, its hover with it. The plain way to die for a being whose material has no death of its own.
     */
    public Being sinking(double gone) {
        double height = 1 - SINK * gone;
        double width = 1 + SPREAD * gone;
        return new Being(this.style, this.masses().map(mass -> mass.squashed(height, width)).toList(), this.hover * height,
                this.shadow * width, this.bones.map(declared -> declared.stream()
                        .map(bone -> bone.moved(point -> point.squashed(height, width), 1)).toList()));
    }

    /** What it is made of, what it sheds last, whenever that was added. */
    private Stream<Being.Mass> masses() {
        return Stream.concat(this.parts.stream(), this.shed.stream());
    }

    private BeingSketch inner(double by, double base) {
        BeingSketch built = new BeingSketch(this.style);
        built.stretch = this.stretch * by;
        built.stretchedFrom = by == 1 ? this.stretchedFrom : base;
        return built;
    }

    private BeingSketch add(BeingPart part) {
        this.parts.add(new Being.Mass(part, this.seat, false));
        return this;
    }
}
