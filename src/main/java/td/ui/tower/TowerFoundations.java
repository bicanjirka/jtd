package td.ui.tower;

import td.ui.paint.Tones;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.tower.ObeliskFoundation.Rune;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleFunction;

/**
 * The table of tower foundations: one row per {@link TowerLook}, checked complete when this class loads, naming the
 * builder in its tower's own {@code *Foundation} class; here are the parts and the strokes they share. A tower is a
 * stack of flat parts in cell units (the cell's centre at 0,0, a cell 1 wide, north up), each with a height. Its body
 * never turns and grows a step with every tier; a look that aims also has a head, built at the body's top along
 * {@code +X}. What a tower holds or has just done is its {@link TowerPose}, and every part that shows it is built from
 * the pose, so the picture of a moment is the same wherever it is drawn.
 */
final class TowerFoundations {

    /** The tiers a foundation is drawn at; a tier above the last wears the last's. */
    static final int TIERS = 4;
    /** A pose's recoil and reload are built at this many even steps, so the pictures kept of them stay few. */
    static final int POSE_STEPS = 4;

    private static final double[] FOOTPRINT = {0.275, 0.315, 0.36, 0.40};
    static final double PLINTH_STEP = 0.045;
    static final double STEP_HEIGHT = 0.07;
    static final double LIFT = TowerAnchors.LIFT;
    private static final Color PLINTH_STONE = new Color(0x50535e);
    private static final Color PAVING_DARK = new Color(0x101014);
    /** Past this many built poses every one is dropped and built again as it is needed. */
    private static final int KEPT_POSES = 2048;

    private static final Map<TowerLook, Row> ROWS = checkedComplete(rows());
    private static final Map<TowerLook, List<Foundation>> IDLE = idle();
    private static final Map<Posed, Foundation> POSED = new ConcurrentHashMap<>();

    private TowerFoundations() {
    }

    enum Kind {
        /** A closed shape with a height: its side, a lit rim along its top-left edge, its top. */
        SOLID,
        /** A flat detail lying on what is under it. */
        FLAT,
        /** A soft light that fades out from its centre. */
        GLOW,
        /** A thin stroke. */
        LINE
    }

    /** How a light lives while its tower only stands there. */
    enum Life {
        /** A soft glow that swells and fades slowly. */
        BREATH,
        /** A small flame that never holds still. */
        FLICKER,
        /** A four-point star that flashes once in a while. */
        GLINT,
        /** A pale ray that turns round its centre. */
        SWEEP,
        /** Arcs that jump from a ball now and then, crackling. */
        SPARKS,
        /** Motes and wisps that turn inside a glass ball. */
        SWIRL,
        /** A rune's glow, lit by a wave that climbs the stone. */
        RUNE
    }

    /** One part: a shape whose foot stands {@code z0} up, {@code height} tall, in its three tones or one colour. */
    record Part(Kind kind, Shape shape, double z0, double height, Tones tones, Color color, double width) {

        static Part solid(Shape shape, double z0, double height, Tones tones) {
            return new Part(Kind.SOLID, shape, z0, height, tones, null, 0);
        }

        static Part flat(Kind kind, Shape shape, double z, Color color) {
            return new Part(kind, shape, z, 0, null, color, 0);
        }

        static Part line(Shape shape, double z, Color color, double width) {
            return new Part(Kind.LINE, shape, z, 0, null, color, width);
        }

        Part withShape(Shape shape) {
            return new Part(this.kind, shape, this.z0, this.height, this.tones, this.color, this.width);
        }
    }

    /**
     * A light on a tower that stays alive while the tower is idle: where it sits ({@code z} up), how far it reaches and
     * how it lives. One on a head turns with it.
     */
    record Light(Life life, double x, double y, double z, double radius, Color color, boolean turning) {

        static Light of(Life life, double x, double y, double z, double radius, Color color) {
            return new Light(life, x, y, z, radius, color, false);
        }

        /** The same light on a head. */
        Light asTurning() {
            return new Light(this.life, this.x, this.y, this.z, this.radius, this.color, true);
        }
    }

    /**
     * A tower built for one tier and pose. {@code parts} are its body in paint order, back to front, and {@code head}
     * the parts it aims, along {@code +X}, already standing at {@code top}; empty for a look that does not aim.
     * {@code front} is what of an aiming look's body stands south of its centre: it is painted over the head, so a
     * barrel turned south passes behind a post or a wall that stands nearer. {@code footprint} is the tower's radius
     * on the ground, and {@code anchors} where its top, its nest and its muzzle are.
     */
    record Foundation(List<Part> parts, List<Part> head, List<Part> front, List<Light> lights, double footprint,
                      TowerAnchors anchors) {

        Foundation {
            parts = List.copyOf(parts);
            head = List.copyOf(head);
            front = List.copyOf(front);
            lights = List.copyOf(lights);
        }

        /** What {@code build} came to; its muzzle is the far end of the head's furthest solid part. */
        static Foundation of(Build build) {
            List<Part> front = build.head.isEmpty() ? List.of() : List.copyOf(build.front);
            if (build.head.isEmpty()) {
                build.finish();
            }
            double muzzle = 0;
            double height = build.top;
            for (Part part : build.head) {
                double far = part.shape().getBounds2D().getMaxX();
                if (part.kind() == Kind.SOLID && far > muzzle) {
                    muzzle = far;
                    height = part.z0() + part.height() / 2;
                }
            }
            return new Foundation(build.parts, build.head, front, build.lights, build.footprint,
                    new TowerAnchors(build.top, build.nest, muzzle, height));
        }

        boolean aims() {
            return !this.head.isEmpty();
        }
    }

    /** Builds a look at a tier in a pose. */
    @FunctionalInterface
    private interface Builder {
        Build at(int tier, TowerPose pose);
    }

    /** A look's builder; {@code stillBody} when its body is the same in every pose, so only its head is built again. */
    private record Row(Builder builder, boolean stillBody) {

        static Row aiming(Builder builder) {
            return new Row(builder, true);
        }

        static Row posed(Builder builder) {
            return new Row(builder, false);
        }
    }

    private record Posed(TowerLook look, int tier, TowerPose pose) {
    }

    /** {@code look} at {@code tier}, at rest. */
    static Foundation of(TowerLook look, int tier) {
        return IDLE.get(look).get(Math.clamp(tier, 0, TIERS - 1));
    }

    /** {@code look} at {@code tier} in {@code pose}. */
    static Foundation of(TowerLook look, int tier, TowerPose pose) {
        TowerPose snapped = pose.snapped(POSE_STEPS);
        int shown = Math.clamp(tier, 0, TIERS - 1);
        if (snapped.equals(TowerPose.idle())) {
            return IDLE.get(look).get(shown);
        }
        Posed key = new Posed(look, shown, snapped);
        Foundation kept = POSED.get(key);
        if (kept != null) {
            return kept;
        }
        if (POSED.size() > KEPT_POSES) {
            POSED.clear();
        }
        Foundation built = Foundation.of(ROWS.get(look).builder().at(shown, snapped));
        POSED.putIfAbsent(key, built);
        return built;
    }

    /** Whether {@code look}'s body is the same in every pose. */
    static boolean stillBody(TowerLook look) {
        return ROWS.get(look).stillBody();
    }

    /** The radius a tower of {@code tier} takes on the ground, in cells. */
    static double footprint(int tier) {
        return FOOTPRINT[Math.clamp(tier, 0, TIERS - 1)];
    }

    static <V> Map<TowerLook, V> checkedComplete(Map<TowerLook, V> rows) {
        Set<TowerLook> missing = EnumSet.allOf(TowerLook.class);
        missing.removeAll(rows.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Tower looks without a foundation: " + missing);
        }
        return rows;
    }

    private static Map<TowerLook, List<Foundation>> idle() {
        Map<TowerLook, List<Foundation>> built = new EnumMap<>(TowerLook.class);
        ROWS.forEach((look, row) -> {
            List<Foundation> tiers = new ArrayList<>(TIERS);
            for (int tier = 0; tier < TIERS; tier++) {
                tiers.add(Foundation.of(row.builder().at(tier, TowerPose.idle())));
            }
            built.put(look, List.copyOf(tiers));
        });
        return built;
    }

    private static Map<TowerLook, Row> rows() {
        Map<TowerLook, Row> rows = new EnumMap<>(TowerLook.class);
        rows.put(TowerLook.SNIPER, Row.aiming(SniperFoundation::sniper));
        rows.put(TowerLook.BURST, Row.posed(BurstFoundation::thrower));
        rows.put(TowerLook.STORMCALLER, Row.posed((tier, pose) -> BurstFoundation.stormcaller(Math.max(1, tier), pose)));
        rows.put(TowerLook.HEXER, Row.posed((tier, pose) -> BurstFoundation.hexer(Math.max(1, tier), pose)));
        rows.put(TowerLook.MORTAR, Row.posed(MortarFoundation::striderMortar));
        rows.put(TowerLook.SCORCHER, Row.posed((tier, pose) -> ScorcherFoundation.scorcher(tier, pose, false)));
        rows.put(TowerLook.SOULFIRE, Row.posed((tier, pose) -> ScorcherFoundation.scorcher(tier, pose, true)));
        rows.put(TowerLook.AERIE, Row.posed(AerieFoundation::aerie));
        rows.put(TowerLook.RUBY, Row.posed(AerieFoundation::ruby));
        rows.put(TowerLook.SHADE, Row.posed(AerieFoundation::shade));
        rows.put(TowerLook.WHITE, Row.posed(AerieFoundation::white));
        rows.put(TowerLook.BLOODSTONE, Row.posed(AerieFoundation::ruby));
        rows.put(TowerLook.OBELISK, Row.posed((tier, pose) -> ObeliskFoundation.obelisk(tier, pose, Rune.OBELISK)));
        rows.put(TowerLook.BURDEN, Row.posed((tier, pose) -> ObeliskFoundation.obelisk(tier, pose, Rune.BURDEN)));
        rows.put(TowerLook.GRAVITY, Row.posed((tier, pose) -> ObeliskFoundation.obelisk(tier, pose, Rune.GRAVITY)));
        rows.put(TowerLook.UMBRA, Row.posed((tier, pose) -> ObeliskFoundation.obelisk(tier, pose, Rune.UMBRA)));
        rows.put(TowerLook.BEACON, Row.posed(BeaconFoundation::beacon));
        return rows;
    }

    // ---- colour ----------------------------------------------------------------------------------------------------

    static Color mix(Color a, Color b, double share) {
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * share),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * share),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * share));
    }

    static Color alpha(Color c, double share) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.round(Math.clamp(share, 0, 1) * 255));
    }

    static Tones tones(int rgb) {
        return Tones.of(new Color(rgb));
    }

    /** A plinth's stone: one grey, leaning a little toward the tower's colour. */
    static Tones stone(Color tower) {
        return Tones.of(mix(PLINTH_STONE, tower, 0.24));
    }

    static Color colour(TowerLook look) {
        return TowerLooks.color(look);
    }

    // ---- shapes, in cell units -------------------------------------------------------------------------------------

    static Shape circ(double x, double y, double r) {
        return new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
    }

    static Shape ell(double x, double y, double rx, double ry) {
        return new Ellipse2D.Double(x - rx, y - ry, rx * 2, ry * 2);
    }

    static Shape box(double x, double y, double w, double h) {
        return new Rectangle2D.Double(x - w / 2, y - h / 2, w, h);
    }

    /** A regular polygon, its first corner at {@code deg} (0 is east, -90 north). */
    static Shape ngon(double x, double y, int n, double r, double deg) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(deg + 360.0 * i / n);
            if (i == 0) {
                p.moveTo(x + Math.cos(a) * r, y + Math.sin(a) * r);
            } else {
                p.lineTo(x + Math.cos(a) * r, y + Math.sin(a) * r);
            }
        }
        p.closePath();
        return p;
    }

    static Shape star(double x, double y, int n, double outer, double inner, double deg) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < n * 2; i++) {
            double a = Math.toRadians(deg + 180.0 * i / n);
            double r = i % 2 == 0 ? outer : inner;
            if (i == 0) {
                p.moveTo(x + Math.cos(a) * r, y + Math.sin(a) * r);
            } else {
                p.lineTo(x + Math.cos(a) * r, y + Math.sin(a) * r);
            }
        }
        p.closePath();
        return p;
    }

    static Shape poly(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) {
            p.lineTo(xy[i], xy[i + 1]);
        }
        p.closePath();
        return p;
    }

    static Shape open(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) {
            p.lineTo(xy[i], xy[i + 1]);
        }
        return p;
    }

    static Shape ring(double x, double y, double outer, double inner) {
        return minus(circ(x, y, outer), circ(x, y, inner));
    }

    static Shape minus(Shape a, Shape b) {
        Area area = new Area(a);
        area.subtract(new Area(b));
        return area;
    }

    static Shape rot(Shape s, double deg) {
        return AffineTransform.getRotateInstance(Math.toRadians(deg)).createTransformedShape(s);
    }

    static Shape mv(Shape s, double dx, double dy) {
        return AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(s);
    }

    /** {@code s} turned {@code deg} and moved {@code r} out along that bearing. */
    static Shape at(Shape s, double deg, double r) {
        double a = Math.toRadians(deg);
        return mv(rot(s, deg), Math.cos(a) * r, Math.sin(a) * r);
    }

    static double cos(double deg) {
        return Math.cos(Math.toRadians(deg));
    }

    static double sin(double deg) {
        return Math.sin(Math.toRadians(deg));
    }

    // ---- a foundation under construction ---------------------------------------------------------------------------

    /** Parts from the ground up, in paint order. */
    @ThreadConfined(ThreadConfined.Owner.ENCLOSING)
    static final class Build {

        private final List<Part> parts = new ArrayList<>();
        /** What stands south of the tower's centre: painted last, over everything behind it. */
        private final List<Part> front = new ArrayList<>();
        private final List<Part> head = new ArrayList<>();
        private final List<Light> lights = new ArrayList<>();
        double top;
        double nest;
        double bodyRadius;
        double footprint;

        Build solid(Shape s, double z0, double h, Tones t) {
            this.parts.add(Part.solid(s, z0, h, t));
            return this;
        }

        Build flat(Shape s, double z, Color c) {
            this.parts.add(Part.flat(Kind.FLAT, s, z, c));
            return this;
        }

        Build glow(double x, double y, double r, double z, Color c) {
            this.parts.add(Part.flat(Kind.GLOW, circ(x, y, r), z, c));
            return this;
        }

        Build line(Shape s, double z, Color c, double w) {
            this.parts.add(Part.line(s, z, c, w));
            return this;
        }

        /** A light that lives while the tower idles, {@code r} across at its fullest. */
        Build light(Life life, double x, double y, double z, double r, Color c) {
            this.lights.add(Light.of(life, x, y, z, r, c));
            return this;
        }

        /** {@code turning}'s parts and lights become this tower's head: what it aims, built along {@code +X}. */
        Build aim(Build turning) {
            this.head.addAll(turning.parts);
            for (Light light : turning.lights) {
                this.lights.add(light.asTurning());
            }
            return this;
        }

        Build add(Part part) {
            this.parts.add(part);
            return this;
        }

        /** The parts so far, as they stand. */
        List<Part> parts() {
            return List.copyOf(this.parts);
        }

        /** Moves every part added since {@code from} by {@code place}. */
        void place(int from, AffineTransform place) {
            for (int k = from; k < this.parts.size(); k++) {
                this.parts.set(k, this.parts.get(k).withShape(place.createTransformedShape(this.parts.get(k).shape())));
            }
        }

        int mark() {
            return this.parts.size();
        }

        /**
         * The parts added since {@code from} stand around the tower's centre: those north of it stay behind the centre,
         * those south of it are painted last, and one that straddles it is cut in two.
         */
        Build around(int from) {
            List<Part> added = new ArrayList<>(this.parts.subList(from, this.parts.size()));
            this.parts.subList(from, this.parts.size()).clear();
            for (Part p : added) {
                Rectangle2D r = p.shape().getBounds2D();
                if (r.getMaxY() <= 0.001) {
                    this.parts.add(p);
                } else if (r.getMinY() >= -0.001) {
                    this.front.add(p);
                } else if (p.kind() == Kind.SOLID || p.kind() == Kind.FLAT) {
                    Area north = new Area(p.shape());
                    north.intersect(new Area(new Rectangle2D.Double(-2, -2, 4, 2)));
                    Area south = new Area(p.shape());
                    south.intersect(new Area(new Rectangle2D.Double(-2, 0, 4, 2)));
                    this.parts.add(p.withShape(north));
                    this.front.add(p.withShape(south));
                } else if (r.getCenterY() <= 0) {
                    this.parts.add(p);
                } else {
                    this.front.add(p);
                }
            }
            return this;
        }

        /**
         * As {@link #around}, for a ring round a column: the ring's far half goes in under the column's parts, which
         * start at {@code column}, so the column hides it; its near half stands in front.
         */
        Build aroundColumn(int column, int from) {
            this.around(from);
            List<Part> far = new ArrayList<>(this.parts.subList(from, this.parts.size()));
            this.parts.subList(from, this.parts.size()).clear();
            this.parts.addAll(column, far);
            return this;
        }

        Build finish() {
            this.parts.addAll(this.front);
            this.front.clear();
            return this;
        }
    }

    /** The cue every tower shares: one plinth step per tier, in the tower's own plan shape, its top step paved. */
    static Build plinth(int tier, Color tower, DoubleFunction<Shape> shape) {
        Build b = new Build();
        Tones stone = stone(tower);
        double r = FOOTPRINT[tier];
        for (int i = 0; i < tier; i++) {
            b.solid(shape.apply(r - i * PLINTH_STEP), i * STEP_HEIGHT, STEP_HEIGHT, stone);
        }
        if (tier > 0) {
            b.flat(shape.apply(r - tier * PLINTH_STEP + PLINTH_STEP * 0.45), tier * STEP_HEIGHT,
                    mix(tower, PAVING_DARK, 0.66));
        }
        b.footprint = r;
        b.bodyRadius = r - tier * PLINTH_STEP;
        b.top = tier * STEP_HEIGHT;
        return b;
    }

    // ---- shared helpers ---------------------------------------------------------------------------------------------

    // ---- Sniper: a watchtower of triangles ---------------------------------------------------------------------------

    // ---- Beacon ------------------------------------------------------------------------------------------------------

}
