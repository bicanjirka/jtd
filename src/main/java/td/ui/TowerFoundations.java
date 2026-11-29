package td.ui;

import td.ui.render.LoadedShell;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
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
    /** How far round, in cells, a shell lies in a barrel's bore: the size every other drawing of a shell scales from. */
    static final double BORE_SHELL = 0.034;

    private static final double[] FOOTPRINT = {0.275, 0.315, 0.36, 0.40};
    static final double PLINTH_STEP = 0.045;
    static final double STEP_HEIGHT = 0.07;
    static final double LIFT = TowerAnchors.LIFT;
    private static final Color PLINTH_STONE = new Color(0x50535e);
    private static final Color PAVING_DARK = new Color(0x101014);
    /** The plane of the menhir's rune face, south of the stone's centre, in cells. */
    private static final double MENHIR_FACE = 0.085;
    /** How far the menhir is thrown sideways at each step of a knell's recoil, from at rest to just rung, in cells. */
    private static final double[] KNELL_SHAKE = {0, -0.005, 0.009, -0.013, 0.016};
    /**
     * How tall a rune is drawn on the face against its width: the face is seen from above, and a rune foreshortened as
     * its wall is would not read.
     */
    private static final double RUNE_SQUASH = 0.75;
    /** Past this many built poses every one is dropped and built again as it is needed. */
    private static final int KEPT_POSES = 2048;
    /**
     * The radius, in cells, of every shell the Mortar shows on its tower: racked, carried and loaded. Smaller than the
     * shell in flight on purpose, so the rack fits the cell and the barrel stays in proportion.
     */
    static final double MORTAR_SHELL = 0.056;
    /** Where the Strider's drum stands on its cell (its centre), and how far north its barrel leans per cell up. */
    static final double STRIDER_X = 0.0;
    static final double STRIDER_Y = -0.05;
    static final double STRIDER_LEAN = 0.22;
    /** How far out from the centre its feet stand, and their bearings on the plan, in degrees. */
    static final double STRIDER_FOOT = 0.335;
    private static final double[] STRIDER_FEET = {-130, -50, 30, 150};
    /** The barrel's rings from the bottom: a groove, then the ring itself; each ring's radius (one more when long). */
    private static final double STRIDER_GROOVE = 0.012;
    private static final double STRIDER_RING = 0.088;
    private static final double[] STRIDER_RADII = {0.150, 0.160, 0.166, 0.168, 0.168, 0.168};
    private static final int STRIDER_RINGS = 5;
    /** The drum the legs carry: its bottom and top above the floor, and the collar and lip over the last ring. */
    private static final double STRIDER_HIP_LOW = 0.075;
    private static final double STRIDER_HIP_HIGH = 0.145;
    private static final double STRIDER_COLLAR = 0.03;
    private static final double STRIDER_LIP = 0.035;
    /**
     * The Strider's moments, as its pose's beat: at rest, a frame of the shot from the tick a shell leaves, a step of
     * the one deep pump after the shell drops in, and cocked once the pump is down.
     */
    static final int STRIDE_REST = 0;
    static final int STRIDE_SHOT_FRAMES = 5;
    static final int STRIDE_PUMP_STEPS = 4;
    static final int STRIDE_COCKED = 1 + STRIDE_SHOT_FRAMES + STRIDE_PUMP_STEPS;
    /** The pump takes this many ticks from the shell dropping in. */
    static final int STRIDE_PUMP_TICKS = 8;
    /** Each shot frame's stretch of the barrel and crouch of the legs: the spit, the slam, then the bounce. */
    private static final double[] STRIDE_SHOT_STRETCH = {1.24, 0.80, 1.08, 0.96, 1.0};
    private static final double[] STRIDE_SHOT_CROUCH = {-0.7, 1.0, 0.25, 0.5, 0.15};
    /** Pumped all the way, the barrel squats this much and the legs crouch this far. */
    private static final double STRIDE_PUMP_SQUAT = 0.12;
    private static final double STRIDE_PUMP_CROUCH = 0.5;
    /** The share of a reload at which the shell of a single load drops into the barrel, and a volley's last one. */
    static final float MORTAR_LOADED_AT = 0.75f;
    /** The ready rack in front of the mortar: its row's distance south of the cell's centre, and its shells' spacing. */
    static final double MORTAR_RACK_Y = 0.2;
    /** The rack stands on a crate this tall, so its shells show over the deck's edge. */
    static final double MORTAR_RACK_HEIGHT = 0.07;
    static final double MORTAR_RACK_GAP = MORTAR_SHELL * 2.1;
    /** The rack holds one shell of each kind the tower can load: at most this many on the bottom row, the rest on top. */
    static final int MORTAR_RACK_ROW = 3;
    /** The plank deck the mortar stands on from Tier I: its thickness. */
    static final double MORTAR_DECK = 0.025;
    /** The menhir's slices from its foot up: each one's share of the stone's height, its width and its lean. */
    private static final double[] MENHIR_SHARE = {0.34, 0.28, 0.20, 0.11, 0.07};
    private static final double[] MENHIR_TAPER = {1.0, 0.97, 0.92, 0.80, 0.50};
    private static final double[] MENHIR_LEAN = {0, 0.003, 0.007, 0.012, -0.028};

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
        rows.put(TowerLook.SPLASH, Row.posed(SplashFoundation::thrower));
        rows.put(TowerLook.STORMCALLER, Row.posed((tier, pose) -> SplashFoundation.stormcaller(Math.max(1, tier), pose)));
        rows.put(TowerLook.HEXER, Row.posed((tier, pose) -> SplashFoundation.hexer(Math.max(1, tier), pose)));
        rows.put(TowerLook.MORTAR, Row.posed(TowerFoundations::striderMortar));
        rows.put(TowerLook.CINDER, Row.posed((tier, pose) -> CinderFoundation.scorcher(tier, pose, false)));
        rows.put(TowerLook.SOULFIRE, Row.posed((tier, pose) -> CinderFoundation.scorcher(tier, pose, true)));
        rows.put(TowerLook.SEEKER, Row.posed(SeekerFoundation::aerie));
        rows.put(TowerLook.RUBY, Row.posed(SeekerFoundation::ruby));
        rows.put(TowerLook.SHADE, Row.posed(SeekerFoundation::shade));
        rows.put(TowerLook.WHITE, Row.posed(SeekerFoundation::white));
        rows.put(TowerLook.PULSE, Row.posed((tier, pose) -> obelisk(tier, pose, TowerLook.PULSE)));
        rows.put(TowerLook.BURDEN, Row.posed((tier, pose) -> obelisk(tier, pose, TowerLook.BURDEN)));
        rows.put(TowerLook.GRAVITY, Row.posed((tier, pose) -> obelisk(tier, pose, TowerLook.GRAVITY)));
        rows.put(TowerLook.UMBRA, Row.posed((tier, pose) -> obelisk(tier, pose, TowerLook.UMBRA)));
        rows.put(TowerLook.AURA, Row.posed(AuraFoundation::beacon));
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

    /** {@code s} scaled by {@code sx, sy} about {@code ax, ay}. */
    static Shape scaled(Shape s, double sx, double sy, double ax, double ay) {
        AffineTransform t = AffineTransform.getTranslateInstance(ax, ay);
        t.scale(sx, sy);
        t.translate(-ax, -ay);
        return t.createTransformedShape(s);
    }

    // ---- Sniper: a watchtower of triangles ---------------------------------------------------------------------------

    // ---- Mortar: the Strider, a fat ribbed mortar on four jointed legs -----------------------------------------------

    /** The height of the floor the mortar and the rack stand on for {@code tier}: the plinth's top, then the deck. */
    static double mortarFloor(int tier) {
        return tier * STEP_HEIGHT + (tier >= 1 ? MORTAR_DECK : 0);
    }

    /**
     * The height of the floor {@code rho} out from the centre: the deck, or the plinth step it lands on, so a leg that
     * reaches past the deck grips down over the plinth's edge.
     */
    private static double floorAt(int tier, double rho) {
        double r = FOOTPRINT[tier];
        double deck = (r - tier * PLINTH_STEP) * 0.92;
        if (tier >= 1 && rho <= deck) {
            return mortarFloor(tier);
        }
        double z = 0;
        for (int i = 0; i < tier; i++) {
            if (r - i * PLINTH_STEP >= rho) {
                z = (i + 1) * STEP_HEIGHT;
            }
        }
        return z;
    }

    /** Where the barrel's axis is on the plan {@code h} above the floor: it leans north as it rises. */
    private static double striderY(double h) {
        return STRIDER_Y - STRIDER_LEAN * h;
    }

    private static int striderRings(TowerPose pose) {
        return STRIDER_RINGS + (pose.has(TowerCue.LONG_BARREL) ? 1 : 0);
    }

    /** The beat of the shot's frame {@code ticks} after a shell left, at rest once the frames are over. */
    static int strideShot(int ticks) {
        return ticks >= 0 && ticks < STRIDE_SHOT_FRAMES ? 1 + ticks : STRIDE_REST;
    }

    /** The beat {@code ticks} after the shell dropped in: at rest before it, a step of the pump, then cocked. */
    static int stridePump(double ticks) {
        if (ticks >= STRIDE_PUMP_TICKS) {
            return STRIDE_COCKED;
        }
        if (!(ticks > 0)) {
            return STRIDE_REST;
        }
        int step = (int) Math.round(ticks / STRIDE_PUMP_TICKS * (STRIDE_PUMP_STEPS + 1));
        return step <= 0 ? STRIDE_REST : step > STRIDE_PUMP_STEPS ? STRIDE_COCKED : STRIDE_SHOT_FRAMES + step;
    }

    /**
     * How the Strider's body is bent in a pose: its barrel stretched up (and thinner) or squashed, its legs crouched
     * (or kicked straight when below zero), and how far its pump is down, handle and gauge alike.
     */
    private record Stride(double stretch, double crouch, double pumped) {

        private static final Stride REST = new Stride(1, 0, 0);

        static Stride of(TowerPose pose) {
            int beat = pose.beat();
            if (beat >= 1 && beat <= STRIDE_SHOT_FRAMES) {
                return new Stride(STRIDE_SHOT_STRETCH[beat - 1], STRIDE_SHOT_CROUCH[beat - 1], 0);
            }
            if (beat > STRIDE_SHOT_FRAMES && beat <= STRIDE_COCKED) {
                double u = (beat - STRIDE_SHOT_FRAMES) / (STRIDE_PUMP_STEPS + 1.0);
                double eased = Easing.inOut(u);
                return new Stride(1 - STRIDE_PUMP_SQUAT * eased, STRIDE_PUMP_CROUCH * eased, eased);
            }
            return REST;
        }

        /** A stretched ring keeps its volume: it thins as it grows taller. */
        double fat() {
            return 1 / Math.sqrt(this.stretch);
        }

        /** How far the crouch lowers the drum. */
        double drop() {
            return 0.03 * this.crouch;
        }

        /** The height above the floor where ring {@code k}'s groove starts. */
        double ringBase(int k) {
            return STRIDER_HIP_HIGH - this.drop() + k * (STRIDER_GROOVE + STRIDER_RING) * this.stretch;
        }
    }

    /** The centre of the muzzle's top, in cells: x, y on the plan and z, for {@code tier} in {@code pose}. */
    static double[] mortarMouth(int tier, TowerPose pose) {
        Stride stride = Stride.of(pose);
        double collar = stride.ringBase(striderRings(pose)) + STRIDER_COLLAR;
        return new double[] {STRIDER_X, striderY(collar), mortarFloor(tier) + collar + STRIDER_LIP};
    }

    /**
     * The side pump on the barrel's east, in cells: its centre on the plan (x, y), and the heights of its foot and its
     * top, for {@code tier} in {@code pose}.
     */
    static double[] mortarPump(int tier, TowerPose pose) {
        Stride stride = Stride.of(pose);
        double floor = mortarFloor(tier);
        double bottom = stride.ringBase(1) + STRIDER_GROOVE * stride.stretch() - 0.03;
        double top = stride.ringBase(3) + (STRIDER_GROOVE + STRIDER_RING * 0.3) * stride.stretch();
        return new double[] {STRIDER_X + 0.172 * stride.fat() + 0.03, striderY((bottom + top) / 2) + 0.02,
            floor + bottom, floor + top};
    }

    /** How many feet the Strider stands on. */
    static int mortarFeet() {
        return STRIDER_FEET.length;
    }

    /** Foot {@code i} of a Strider of {@code tier}, in cells: x, y on the plan, the floor under it, and its bearing. */
    static double[] mortarFoot(int tier, int i) {
        double bearing = STRIDER_FEET[i];
        double x = STRIDER_X + cos(bearing) * STRIDER_FOOT;
        double y = striderY(0.10) + sin(bearing) * STRIDER_FOOT;
        return new double[] {x, y, floorAt(tier, Math.hypot(x, y)), bearing};
    }

    /**
     * The centre in cells (x, y, z) of rack place {@code i} of {@code count}: the bottom row centred, the rest lying in
     * its gaps on top.
     */
    static double[] mortarPiece(int tier, int i, int count) {
        double base = floorAt(tier, MORTAR_RACK_Y) + MORTAR_RACK_HEIGHT + 0.02 + MORTAR_SHELL * 0.85;
        if (i < MORTAR_RACK_ROW) {
            int row = Math.min(count, MORTAR_RACK_ROW);
            return new double[] {(i - (row - 1) / 2.0) * MORTAR_RACK_GAP, MORTAR_RACK_Y, base};
        }
        int top = count - MORTAR_RACK_ROW;
        double x = top == 1 ? -MORTAR_RACK_GAP / 2 : (i - MORTAR_RACK_ROW - 0.5) * MORTAR_RACK_GAP;
        return new double[] {x, MORTAR_RACK_Y - MORTAR_SHELL * 0.3, base + MORTAR_SHELL * 1.4};
    }

    /** The rack place of {@code kind} among {@code stock} (the kinds in their order), the first if it is not there. */
    static int mortarPlace(List<LoadedShell> stock, LoadedShell kind) {
        return Math.max(0, stock.indexOf(kind));
    }

    /**
     * How many shells are in the barrel while {@code pose} reloads: a single load drops in late in the reload, a volley
     * one at each quarter from the shot.
     */
    static int mortarLoadedCount(TowerPose pose, boolean volley) {
        if (pose.flash()) {
            return 0;
        }
        if (volley) {
            return Math.min(3, (int) Math.floor(pose.reload() * 4));
        }
        return pose.reload() >= MORTAR_LOADED_AT ? 1 : 0;
    }

    /**
     * The kind whose top shows in the muzzle: the shell dropped in last. {@code load} is what this reload loads, front
     * (fired first) first; a volley loads it back to front, so the front shell goes in last and sits on top.
     */
    static LoadedShell mortarShowing(TowerPose pose, boolean volley, List<LoadedShell> load) {
        int in = mortarLoadedCount(pose, volley);
        return load.get(Math.max(0, load.size() - in));
    }

    /**
     * The Strider: a fat ribbed mortar on four jointed legs in the middle of its cell, on packed dirt beside a powder
     * keg at Tier 0 and on a plank deck from Tier I. A hip drum carries a barrel of ringed iron with bronze bands, a
     * side pump and a pressure gauge, and a wide bronze mouth; a ready rack in front holds one shell of every kind the
     * pose's stock names (what the tower can load, whatever its magazine holds now). Nothing turns. The pose's beat
     * bends it: a shot stretches it up and slams it down onto its knees, then it bounces and settles; after a shell
     * drops in it pumps once, deeply, and holds cocked until the next shot. While it reloads the bore smokes, shells
     * are lifted off the rack (their flight between is painted live) and the last one in shows its top in the mouth.
     * The rack never empties: it is the stock, not the magazine.
     */
    private static Build striderMortar(int tier, TowerPose pose) {
        List<LoadedShell> stock = pose.stock().isEmpty() ? List.of(LoadedShell.NORMAL) : pose.stock();
        List<LoadedShell> load = pose.load().isEmpty() ? List.of(LoadedShell.NORMAL) : pose.load();
        boolean volley = pose.has(TowerCue.VOLLEY);
        Color mortar = colour(TowerLook.MORTAR);
        Tones iron = tones(0x5d6372);
        Tones dark = tones(0x363b47);
        Tones groove = tones(0x23262e);
        Tones bronze = Tones.of(mix(mortar, Color.WHITE, 0.12));
        Tones wood = tones(0x7a5a3a);
        Tones plank = Tones.of(mix(wood.shade(), new Color(0x2a2622), 0.4));
        Build b = plinth(tier, mortar, r -> ngon(0, 0, 8, r, 22.5));
        double r = b.bodyRadius;
        double z = b.top;
        if (tier == 0) {
            b.flat(ell(0, 0.0, 0.43, 0.40), 0, new Color(0x16130f));
            b.flat(ell(0.02, 0.01, 0.34, 0.31), 0, new Color(0x1e1a15));
            for (int i = 0; i < 4; i++) {
                b.flat(at(ell(0, 0, 0.05, 0.035), 22 + i * 90, 0.30), 0, new Color(0x2a2620));
            }
        }
        if (tier >= 1) {
            double deck = r * 0.92;
            b.solid(ngon(0, 0, 8, deck, 22.5), z, MORTAR_DECK, plank);
            for (int i = -2; i <= 2; i++) {
                b.flat(box(i * deck * 0.36, 0, 0.006, deck * 1.7), z + MORTAR_DECK, plank.shade());
            }
            if (tier >= 2) {
                b.flat(ring(0, 0, deck, deck - 0.022), z + MORTAR_DECK, iron.body());
                for (int i = 0; i < 8; i++) {
                    b.flat(at(circ(0, 0, 0.012), 22.5 + i * 45, deck - 0.011), z + MORTAR_DECK, iron.highlight());
                }
            }
            z += MORTAR_DECK;
        }
        if (tier == 3) {
            int mark = b.mark();
            for (int i = 0; i < 5; i++) {
                double a = -180 + i * 45;
                b.solid(at(circ(0, 0, 0.018), a, r * 0.80), z, 0.14, iron);
                b.flat(at(circ(0, 0, 0.022), a, r * 0.80), z + 0.14, iron.highlight());
            }
            b.line(arcOver(r * 0.80, -180, 0, z + 0.12), 0, iron.shade(), 0.016);
            b.around(mark);
        }
        Stride stride = Stride.of(pose);
        double s = stride.stretch();
        double fat = stride.fat();
        double hipLow = z + STRIDER_HIP_LOW - stride.drop();
        double hipHigh = z + STRIDER_HIP_HIGH - stride.drop();
        for (int i = 0; i < STRIDER_FEET.length; i++) {
            if (sin(STRIDER_FEET[i]) < 0) {
                strideLeg(b, tier, i, z, hipHigh, stride.crouch(), dark, bronze);
            }
        }
        double hy = striderY(0.10);
        b.solid(ngon(STRIDER_X, hy, 8, 0.155, 22.5), hipLow, hipHigh - hipLow, dark);
        b.flat(ring(STRIDER_X, hy, 0.155, 0.132), hipHigh, bronze.body());
        int rings = striderRings(pose);
        double ringHigh = STRIDER_RING * s;
        for (int k = 0; k < rings; k++) {
            double rise = z + stride.ringBase(k);
            double rad = STRIDER_RADII[k] * (k == 0 ? 1 : fat);
            b.solid(circ(STRIDER_X, striderY(rise - z), rad - 0.018), rise, STRIDER_GROOVE * s, groove);
            rise += STRIDER_GROOVE * s;
            b.solid(circ(STRIDER_X, striderY(rise - z), rad), rise, ringHigh * 0.78,
                    k == 1 || k == rings - 1 ? bronze : iron);
            b.solid(circ(STRIDER_X, striderY(rise - z + ringHigh * 0.78), rad - 0.012), rise + ringHigh * 0.78,
                    ringHigh * 0.22, Tones.of(iron.highlight()));
        }
        double[] pump = mortarPump(tier, pose);
        double px = pump[0];
        double py = pump[1];
        double pumpBottom = pump[2];
        double pumpTop = pump[3];
        b.solid(box(px - 0.03, py, 0.03, 0.03), pumpBottom + 0.03, 0.03, dark);
        b.solid(circ(px, py, 0.032), pumpBottom, pumpTop - pumpBottom, bronze);
        b.flat(ring(px, py, 0.032, 0.02), pumpTop, bronze.highlight());
        double rod = pumpTop + 0.02 + 0.10 * (1 - stride.pumped());
        b.line(open(px, py - LIFT * pumpTop, px, py - LIFT * rod), 0, iron.shade(), 0.016);
        b.line(open(px - 0.002, py - LIFT * pumpTop, px - 0.002, py - LIFT * rod), 0, iron.highlight(), 0.006);
        b.line(open(px - 0.045, py - LIFT * rod, px + 0.045, py - LIFT * rod), 0, dark.shade(), 0.022);
        b.line(open(px - 0.045, py - LIFT * rod - 0.005, px + 0.045, py - LIFT * rod - 0.005), 0, wood.highlight(),
                0.008);
        double gaugeZ = z + stride.ringBase(1) + (STRIDER_GROOVE + STRIDER_RING * 0.45) * s;
        double gy = striderY(gaugeZ - z) + STRIDER_RADII[0] * fat * 0.92 - LIFT * gaugeZ;
        double gx = STRIDER_X - 0.06;
        b.flat(circ(gx, gy, 0.034), 0, bronze.shade());
        b.flat(circ(gx, gy, 0.026), 0, new Color(0xe9e2cc));
        double needle = -210 + 240 * stride.pumped();
        b.line(open(gx, gy, gx + cos(needle) * 0.022, gy + sin(needle) * 0.022), 0,
                stride.pumped() > 0.85 ? new Color(0xd0402a) : new Color(0x2a2620), 0.007);
        double rise = z + stride.ringBase(rings);
        double my = striderY(rise - z);
        double lipOuter = 0.182 * fat;
        double bore = 0.118;
        b.solid(circ(STRIDER_X, my, lipOuter), rise, STRIDER_COLLAR, bronze);
        rise += STRIDER_COLLAR;
        my = striderY(rise - z);
        Shape lip = ring(STRIDER_X, my, lipOuter, bore);
        Area farLip = new Area(lip);
        farLip.intersect(new Area(new Rectangle2D.Double(-2, -2, 4, 2 + my)));
        Area nearLip = new Area(lip);
        nearLip.subtract(farLip);
        double top = rise + STRIDER_LIP;
        b.solid(farLip, rise, STRIDER_LIP, bronze);
        b.flat(circ(STRIDER_X, my, bore), top, new Color(0x0d0b09));
        b.flat(circ(STRIDER_X, my + 0.02, bore * 0.7), top, new Color(0x1a1512));
        boolean loaded = mortarLoadedCount(pose, volley) > 0;
        double shellZ = top + MORTAR_SHELL * 0.4;
        if (loaded) {
            shell(b, mortarShowing(pose, volley, load), STRIDER_X, my, MORTAR_SHELL * 1.15, shellZ);
        }
        b.solid(nearLip, rise, STRIDER_LIP, bronze);
        b.flat(ring(STRIDER_X, my, bore + 0.018, bore), top, iron.shade());
        for (int i = 0; i < 8; i++) {
            double a = 22.5 + i * 45;
            if (sin(a) > 0) {
                b.flat(mv(at(circ(0, 0, 0.010), a, (lipOuter + bore + 0.018) / 2), STRIDER_X, my), top,
                        bronze.highlight());
            }
        }
        if (pose.beat() == STRIDE_REST && pose.reload() < 0.25 && !loaded) {
            b.glow(STRIDER_X, my, 0.10, top + 0.045, alpha(new Color(0xb9bcc8), 0.55));
            b.glow(STRIDER_X - 0.025, my - 0.04, 0.07, top + 0.135, alpha(new Color(0xb9bcc8), 0.35));
        }
        if (loaded && pose.reload() >= 1) {
            b.light(Life.GLINT, STRIDER_X - 0.02, my - 0.03, shellZ, 0.05, Color.WHITE);
        }
        for (int i = 0; i < STRIDER_FEET.length; i++) {
            if (sin(STRIDER_FEET[i]) > 0) {
                strideLeg(b, tier, i, z, hipHigh, stride.crouch(), dark, bronze);
            }
        }
        int count = stock.size();
        int row = Math.min(count, MORTAR_RACK_ROW);
        double rackWide = row * MORTAR_RACK_GAP + 0.03;
        double rackZ = floorAt(tier, MORTAR_RACK_Y);
        b.solid(box(0, MORTAR_RACK_Y, rackWide, MORTAR_RACK_GAP + 0.02), rackZ, MORTAR_RACK_HEIGHT, wood);
        for (int side = -1; side <= 1; side += 2) {
            b.solid(box(side * (rackWide / 2 - 0.008), MORTAR_RACK_Y, 0.016, MORTAR_RACK_GAP + 0.02),
                    rackZ + MORTAR_RACK_HEIGHT, 0.03, Tones.of(wood.shade()));
        }
        for (int i = 0; i < count; i++) {
            double[] p = mortarPiece(tier, i, count);
            rackedShell(b, stock.get(i), p[0], p[1], MORTAR_SHELL, p[2]);
        }
        if (tier == 0) {
            keg(b, -0.36, -0.03, 0, wood, iron);
        }
        b.top = top;
        return b;
    }

    /** A powder keg standing on the ground: two iron hoops, and a lid with a bung. */
    private static void keg(Build b, double x, double y, double z, Tones wood, Tones iron) {
        b.solid(circ(x, y, 0.055), z, 0.10, wood);
        b.flat(ring(x, y, 0.056, 0.05), z, iron.shade());
        for (double hoop : new double[] {0.025, 0.075}) {
            b.line(open(x - 0.055, y + 0.012 - LIFT * (z + hoop), x + 0.055, y + 0.012 - LIFT * (z + hoop)), 0,
                    iron.shade(), 0.010);
        }
        b.flat(circ(x, y, 0.05), z + 0.10, wood.highlight());
        b.flat(ring(x, y, 0.05, 0.042), z + 0.10, wood.shade());
        b.flat(circ(x + 0.012, y - 0.01, 0.012), z + 0.10, new Color(0x2a2018));
    }

    /**
     * Leg {@code i}: from the drum's side up and out to a knee, then down to a pointed foot on whatever floor is under
     * it, drawn in screen measures (line parts at height 0). A crouch spreads and lowers the knee and the hip.
     */
    private static void strideLeg(Build b, int tier, int i, double z, double hipHigh, double crouch, Tones t,
                                  Tones joint) {
        double a = STRIDER_FEET[i];
        double hy = striderY(0.10);
        double hipZ = hipHigh + 0.05 - 0.02 * crouch;
        double hipX = STRIDER_X + cos(a) * 0.15;
        double hipY = striderY(hipZ - z) + sin(a) * 0.15 * 0.95;
        double kneeR = 0.27 + 0.035 * crouch;
        double kneeX = STRIDER_X + cos(a) * kneeR;
        double kneeY = hy + sin(a) * kneeR;
        double kneeZ = hipZ + 0.10 - 0.07 * crouch;
        double[] foot = mortarFoot(tier, i);
        double footX = foot[0];
        double footY = foot[1];
        double footZ = foot[2];
        double w = 0.062 + 0.004 * tier;
        b.line(open(hipX, hipY - LIFT * hipZ, kneeX, kneeY - LIFT * kneeZ), 0, t.shade(), w);
        b.line(open(hipX - w * 0.15, hipY - LIFT * hipZ - w * 0.22, kneeX - w * 0.15, kneeY - LIFT * kneeZ - w * 0.22),
                0, t.highlight(), w * 0.33);
        b.line(open(kneeX, kneeY - LIFT * kneeZ, footX, footY - LIFT * (footZ + 0.02)), 0, t.shade(), w * 0.8);
        b.line(open(kneeX - w * 0.12, kneeY - LIFT * kneeZ, footX - w * 0.12, footY - LIFT * (footZ + 0.02)), 0,
                t.highlight(), w * 0.26);
        b.flat(circ(kneeX, kneeY - LIFT * kneeZ, w * 0.66), 0, t.shade().darker());
        b.flat(circ(kneeX - w * 0.12, kneeY - LIFT * kneeZ - w * 0.12, w * 0.46), 0, t.body());
        b.flat(circ(kneeX - w * 0.2, kneeY - LIFT * kneeZ - w * 0.2, w * 0.16), 0, joint.highlight());
        b.solid(mv(rot(poly(-0.03, -0.035, 0.06, 0, -0.03, 0.035), a), footX, footY), footZ, 0.022, t);
    }

    /** A rail along the far half of a circle of radius {@code r}, from {@code from} to {@code to} degrees, at {@code z}. */
    private static Shape arcOver(double r, double from, double to, double z) {
        int steps = 24;
        double[] xy = new double[(steps + 1) * 2];
        for (int i = 0; i <= steps; i++) {
            double a = from + (to - from) * i / steps;
            xy[i * 2] = cos(a) * r;
            xy[i * 2 + 1] = sin(a) * r - LIFT * z;
        }
        return open(xy);
    }

    /** A shell of {@code kind} on a rack, without its glow: there a glow would hide its neighbours. */
    private static void rackedShell(Build h, LoadedShell kind, double x, double y, double r, double z) {
        for (Part p : shell(kind, r)) {
            if (p.kind() != Kind.GLOW) {
                h.parts.add(new Part(p.kind(), mv(p.shape(), x, y), p.z0() + z, p.height(), p.tones(), p.color(),
                        p.width()));
            }
        }
    }

    /** A shell of {@code kind} on its own, {@code r} across, lying at the origin. */
    static List<Part> shell(LoadedShell kind, double r) {
        Build b = new Build();
        shell(b, kind, 0, 0, r, 0);
        return List.copyOf(b.parts);
    }

    /** A band in {@code payload}'s colour round a standard shell {@code r} round, marking the share of it it carries. */
    static List<Part> carriedBand(LoadedShell payload, double r) {
        Color fill = switch (payload) {
            case NORMAL -> new Color(0xc4cad6);
            case HEAVY -> new Color(0xf2d28a);
            case NUKE -> new Color(0xc8f04a);
            case NAPALM -> new Color(0xff7a2a);
            case TAR -> new Color(0x8a76aa);
            case CRYO -> new Color(0xaae6ff);
            case FLARE -> new Color(0xfff2a8);
        };
        Build b = new Build();
        b.flat(box(0, r * 0.15, r * 1.8, r * 0.6), 0.03, fill);
        return List.copyOf(b.parts);
    }

    /** One shell kind: the same drawing in the barrel, on the tray and on its own. */
    private static void shell(Build b, LoadedShell kind, double x, double y, double r, double z) {
        switch (kind) {
            case NORMAL -> {
                b.solid(circ(x, y, r), z, 0.02, tones(0x7b8496));
                b.flat(circ(x - r * 0.3, y - r * 0.3, r * 0.3), z + 0.02, new Color(0xc4cad6));
            }
            case HEAVY -> {
                b.solid(circ(x, y, r * 1.25), z, 0.02, tones(0x7b8496));
                b.flat(box(x, y, r * 2.3, r * 0.5), z + 0.02, new Color(0xf2d28a));
            }
            case NUKE -> {
                b.glow(x, y, r * 3.2, z, alpha(new Color(0xc8f04a), 0.7));
                b.solid(circ(x, y, r * 1.5), z, 0.02, tones(0xe8e8dc));
                b.flat(ngon(x, y, 3, r * 0.9, -90), z + 0.02, new Color(0x2a2a20));
            }
            case NAPALM -> {
                b.solid(circ(x, y, r), z, 0.02, tones(0xff7a2a));
                b.flat(circ(x - r * 0.2, y - r * 0.2, r * 0.4), z + 0.02, new Color(0xffd34d));
            }
            case TAR -> {
                b.solid(circ(x, y, r), z, 0.02, new Tones(new Color(0x4b3c5a), new Color(0x241d2a), new Color(0x6a5a80)));
                b.flat(circ(x - r * 0.3, y - r * 0.35, r * 0.28), z + 0.02, new Color(0xf0eaff));
            }
            case CRYO -> {
                b.solid(circ(x, y, r), z, 0.02, tones(0xaae6ff));
                b.flat(star(x, y, 4, r * 0.7, r * 0.2, 0), z + 0.02, Color.WHITE);
            }
            case FLARE -> {
                b.glow(x, y, r * 2.4, z, alpha(new Color(0xfff2a8), 0.8));
                b.flat(star(x, y, 4, r * 1.2, r * 0.32, 45), z + 0.02, new Color(0xfffbe0));
            }
        }
    }

    // ---- Obelisk: a menhir ------------------------------------------------------------------------------------------

    /** The menhir's plan at its foot: a rough slab, its south edge straight along the rune face. */
    private static Shape menhirPlan() {
        return poly(-0.110, MENHIR_FACE, -0.125, -0.010, -0.075, -0.080, 0.025, -0.095, 0.100, -0.055, 0.125, 0.020,
                0.105, MENHIR_FACE);
    }

    static double menhirHeight(int tier) {
        return 0.72 + 0.20 * tier;
    }

    /**
     * A menhir: a rough standing stone that narrows and leans as it rises to an uneven top, runes cut into its south
     * face. {@code look} picks the great rune; lesser ones come with the tiers. A knell throws the stone from side to
     * side as its recoil runs out, more at its top than at its foot.
     */
    private static Build obelisk(int tier, TowerPose pose, TowerLook look) {
        Tones dark = new Tones(new Color(0x48446c), new Color(0x6a6490), new Color(0xa39ad0));
        Build b = plinth(tier, colour(TowerLook.PULSE), r -> box(0, 0, r * 1.72, r * 1.72));
        double z = b.top;
        double reach = (b.footprint - PLINTH_STEP * 0.5) * 0.86 - 0.035;
        if (tier == 2) {
            int mark = b.mark();
            for (int i = 0; i < 3; i++) {
                b.solid(at(ngon(0, 0, 5, 0.045, 20 + i * 37), -90 + i * 120, reach * 0.9), STEP_HEIGHT, 0.2, dark);
            }
            b.around(mark);
        }
        if (tier == 3) {
            int mark = b.mark();
            for (int i = 0; i < 8; i++) {
                double a = 22.5 + i * 45;
                double d = reach / Math.max(Math.abs(cos(a)), Math.abs(sin(a))) * 0.93;
                b.solid(mv(ngon(0, 0, 5, 0.042, i * 37), cos(a) * d, sin(a) * d), STEP_HEIGHT, 0.20 + 0.04 * (i % 2),
                        dark);
            }
            b.around(mark);
        }
        double height = menhirHeight(tier);
        double grow = tier == 3 ? 1.12 : 1.0;
        double shake = KNELL_SHAKE[Math.clamp(Math.round(pose.recoil() * 4), 0, 4)];
        double foot = z;
        for (int i = 0; i < MENHIR_SHARE.length; i++) {
            double sway = shake * (i + 1) / MENHIR_SHARE.length;
            Shape slice = scaled(menhirPlan(), MENHIR_TAPER[i] * grow, MENHIR_TAPER[i] * grow, 0, MENHIR_FACE);
            b.solid(mv(slice, MENHIR_LEAN[i] + sway, 0), z, height * MENHIR_SHARE[i], dark);
            z += height * MENHIR_SHARE[i];
        }
        b.top = z;
        runes(b, look, foot, height, tier, pose, shake);
        return b;
    }

    /** Where the face's middle stands at {@code share} of the menhir's height: it leans as the slices do. */
    private static double faceLean(double share) {
        double from = 0;
        for (int i = 0; i < MENHIR_SHARE.length; i++) {
            if (share <= from + MENHIR_SHARE[i]) {
                return MENHIR_LEAN[Math.min(i, 3)];
            }
            from += MENHIR_SHARE[i];
        }
        return 0;
    }

    /**
     * The runes on the face, from the foot up: a lesser rune from Tier I, the great rune of {@code look} at mid
     * height, a lesser rune above it from Tier II, a mark near the top at Tier III. Each is cut in screen measures on
     * the face (a line part at height 0), glows, and carries a light that climbs the stone while it idles. A full
     * store brightens every rune; a knell turns them white.
     */
    private static void runes(Build b, TowerLook look, double foot, double height, int tier, TowerPose pose,
                              double shake) {
        boolean charged = pose.has(TowerCue.CHARGED);
        Color c = switch (look) {
            case BURDEN -> new Color(0xc9a56c);
            case GRAVITY -> new Color(0x7d9be6);
            case UMBRA -> new Color(0xbcaaf0);
            default -> TowerLooks.tierColor(TowerLook.PULSE, tier);
        };
        Color ink = mix(c, Color.WHITE, pose.flash() ? 0.85 : charged ? 0.5 : 0.1);
        double[] at = {0.17, 0.42, 0.66, 0.84};
        boolean[] shown = {tier >= 1, true, tier >= 2, tier >= 3};
        for (int i = 0; i < at.length; i++) {
            if (!shown[i]) {
                continue;
            }
            double sway = shake * at[i];
            double x = faceLean(at[i]) + sway;
            double y = MENHIR_FACE - LIFT * (foot + height * at[i]);
            double size = i == 1 ? 1.0 : 0.62;
            double w = 0.020 * size;
            b.glow(x, y, 0.085 * size, 0, alpha(c, pose.flash() ? 1.0 : charged ? 0.9 : 0.45));
            if (!charged && !pose.flash()) {
                b.light(Life.RUNE, x, y, 0, 0.11 * size, c);
            }
            int first = b.mark();
            if (i == 1) {
                greatRune(b, look, ink, w);
            } else if (i == 0) {
                b.line(open(-0.035, -0.04, 0.02, 0, -0.035, 0.04), 0, ink, w);
            } else if (i == 2) {
                b.line(open(0, -0.045, 0, 0.045), 0, ink, w);
                b.line(open(-0.035, -0.045, 0, -0.005, 0.035, -0.045), 0, ink, w);
            } else {
                b.line(open(-0.03, 0, 0.03, 0), 0, ink, w);
                b.flat(circ(0, -0.035, 0.012), 0, ink);
            }
            AffineTransform place = AffineTransform.getTranslateInstance(x, y);
            place.scale(size, size * RUNE_SQUASH);
            for (int k = first; k < b.parts.size(); k++) {
                b.parts.set(k, b.parts.get(k).withShape(place.createTransformedShape(b.parts.get(k).shape())));
            }
        }
    }

    /** The great rune, drawn about 0,0 before it is placed: the shapes the stone's top carried, a little larger. */
    private static void greatRune(Build b, TowerLook look, Color ink, double w) {
        switch (look) {
            case BURDEN -> {
                b.line(open(-0.06, -0.052, 0.06, -0.052), 0, ink, w);
                b.line(open(-0.052, -0.006, 0, 0.052, 0.052, -0.006), 0, ink, w);
            }
            case GRAVITY -> {
                Path2D.Double spiral = new Path2D.Double();
                for (int i = 0; i <= 24; i++) {
                    double a = i * 30;
                    double r = 0.066 - 0.058 * i / 24.0;
                    if (i == 0) {
                        spiral.moveTo(cos(a) * r, sin(a) * r);
                    } else {
                        spiral.lineTo(cos(a) * r, sin(a) * r);
                    }
                }
                b.line(spiral, 0, ink, w * 0.8);
            }
            case UMBRA -> {
                b.line(circ(0, 0, 0.054), 0, ink, w);
                b.flat(circ(0.016, 0.016, 0.046), 0, new Color(0x2a2540));
            }
            default -> {
                b.line(open(0, -0.06, 0, 0.06), 0, ink, w);
                b.line(open(-0.04, -0.016, 0.04, -0.016), 0, ink, w);
            }
        }
    }

    // ---- Beacon ------------------------------------------------------------------------------------------------------

}
