package td.ui.enemy;

import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Concept art for the tower visual revamp: every tower as a painted work, built from the masses the enemies' beings
 * are built from and painted by the game's own {@link BeingPainter}. Lab code: a design here is a sketch to judge, in
 * cell units round the cell's centre, {@code z} up. Tiers run 0 to 4; the fifth is as tall as the fourth and thicker.
 */
final class TowerConcepts {

    static final Color STONE = new Color(0x6c6f7c);
    static final Color WOOD = new Color(0xb5845a);
    static final Color WOOD_DARK = new Color(0x7a543c);
    static final Color IRON = new Color(0x667084);
    static final Color IRON_DARK = new Color(0x343944);
    static final Color BRASS = new Color(0xd0a85c);
    static final Color GOLD = new Color(0xf6d070);
    static final Color BORE = new Color(0x15161a);

    static final Color SNIPER = new Color(0xa6d674);
    static final Color BURST = new Color(0xe2746c);
    static final Color STORMCALLER = new Color(0x8496ff);
    static final Color HEXER = new Color(0xb88ae8);
    static final Color MORTAR = new Color(0xc39062);
    static final Color SCORCHER = new Color(0xea862a);
    static final Color SOULFIRE = new Color(0x8a6ad8);
    static final Color AERIE = new Color(0x5cc4e2);
    static final Color RUBY = new Color(0xd8455c);
    static final Color SHADE = new Color(0x5a5e70);
    static final Color OBELISK = new Color(0x8f86b8);
    static final Color BEACON = new Color(0xd8b866);

    static final Color DOOM = new Color(190, 90, 255);
    static final Color BLIGHT = new Color(70, 214, 168);
    static final Color BACKLASH = new Color(255, 70, 120);
    static final Color FROST = new Color(0x9fdcf2);
    static final Color KEEN_GOLD = new Color(0xffc838);
    static final Color FOCUS_GREEN = new Color(0x9cff8a);
    static final Color HUNT = new Color(0xff7850);
    static final Color SHELL_NORMAL = new Color(0x8a90a0);
    static final Color SHELL_HEAVY = new Color(0xf2d28a);
    static final Color SHELL_NUKE = new Color(0xc8f04a);
    static final Color SHELL_NAPALM = new Color(0xff7a2a);
    static final Color SHELL_TAR = new Color(0x6a5a80);
    static final Color SHELL_CRYO = new Color(0xaae6ff);
    static final Color SHELL_FLARE = new Color(0xfff2a8);

    /** A pick or a node whose owner looks different for it. */
    enum Pick {
        SHOCKWAVE, THUNDERSTRIKE, DOOM, BLIGHT, BACKLASH, BARRAGE, CARPET_BOMBING, QUICK_LOAD, HEATSTROKE, MELTDOWN,
        THERMAL_SHOCK, PRISM, BURDEN, GRAVITY, UMBRA,
        // what a tower shows today through its TowerCue, its stacks or its beat
        LONG_BARREL, SILVER_ROUND, HOLLOW_POINT, FOURTH_SHOT, FRENZY, FOCUS, KEEN_FOCUS, HEADHUNTER, CHARGED, VOLLEY,
        STREAMING, RELEASE_READY, DAYLIGHT, JAMMED,
        // owns the Fourth Shot node: a magazine of four under the barrel
        MAGAZINE,
        // a Nuke loaded in the bore
        NUKE,
        // nodes with no look today that the review proposes one for
        EXECUTIONER, EXECUTABLE, DEEP_FOCUS, RIFLING, HEAVY_ROUNDS, FLINT_STONES, SHARP_STONES, HARD_STONES, ARC_PRIMED,
        PREDICTIVE, COATED, WIDE_NOZZLE, SEARCHLIGHT, LAST_LIGHT, RINGLEADER, HIGH_PERCH, RELEASE_COUNT, HATCHING,
        // the Aerie's nest: five or seven places as the tree widens it (three without), its first egg sending its
        // missile, its first two places spent, and Rich Brood (the second kind every second missile)
        NEST_FIVE, NEST_SEVEN, SENDING, SPENT, RICH_BROOD
    }

    /** The last tier that makes a tower taller. */
    private static final int TALLEST = 3;

    private TowerConcepts() {
    }

    /**
     * What a tower shows: its tier, where it aims (radians, 0 east), how far its shot has thrown it back (1 just
     * fired), how awake it is (0 asleep between waves, 1 in a fight), the wall clock for what lives on it, and how far
     * it has risen onto its cell or into its tier (1 standing); the picks it owns that show on it, and the colours
     * of the tower types a Beacon's Prism carries.
     */
    record Pose(int tier, double aim, double recoil, double wake, double seconds, double risen, Set<Pick> picks,
            List<Color> lit, double reload) {

        static Pose at(int tier) {
            return new Pose(tier, Math.toRadians(-28), 0, 1, 0, 1, Set.of(), List.of(), 0);
        }

        Pose aiming(double radians) {
            return new Pose(this.tier, radians, this.recoil, this.wake, this.seconds, this.risen, this.picks, this.lit, this.reload);
        }

        Pose thrown(double back) {
            return new Pose(this.tier, this.aim, back, this.wake, this.seconds, this.risen, this.picks, this.lit, this.reload);
        }

        Pose awake(double share) {
            return new Pose(this.tier, this.aim, this.recoil, share, this.seconds, this.risen, this.picks, this.lit, this.reload);
        }

        Pose after(double time) {
            return new Pose(this.tier, this.aim, this.recoil, this.wake, time, this.risen, this.picks, this.lit, this.reload);
        }

        Pose risen(double share) {
            return new Pose(this.tier, this.aim, this.recoil, this.wake, this.seconds, share, this.picks, this.lit, this.reload);
        }

        Pose with(Pick first, Pick... more) {
            return new Pose(this.tier, this.aim, this.recoil, this.wake, this.seconds, this.risen, EnumSet.of(first, more),
                    this.lit, this.reload);
        }

        Pose lit(Color... types) {
            return new Pose(this.tier, this.aim, this.recoil, this.wake, this.seconds, this.risen, this.picks,
                    List.of(types), this.reload);
        }

        /** {@code share} 0..1 through a reload; 0 is none running. */
        Pose reloading(double share) {
            return new Pose(this.tier, this.aim, this.recoil, this.wake, this.seconds, this.risen, this.picks, this.lit,
                    share);
        }

        boolean has(Pick pick) {
            return this.picks.contains(pick);
        }

        /** How bright the tower's lamp is: low asleep, breathing awake. */
        double glow() {
            return 0.02 + 0.38 * this.wake + 0.06 * this.wake * Math.sin(this.seconds * 2.1) + (this.great() ? 0.15 : 0);
        }

        /** The tier as far as it adds height. */
        int tall() {
            return Math.min(this.tier, TALLEST);
        }

        /** The fifth tier: no taller, thicker. */
        boolean great() {
            return this.tier > TALLEST;
        }

        /** How much thicker the fifth tier's masses are. */
        double thick() {
            return this.great() ? 1.26 : 1;
        }

        Color trim() {
            return this.tier >= TALLEST ? GOLD : BRASS;
        }
    }

    @FunctionalInterface
    interface Design {
        Being drawn(Pose pose);
    }

    /** A work under construction. */
    static final class Works {

        private final List<BeingPart> parts = new ArrayList<>();
        private double shadow = 0.36;
        private double baseZ;
        private double stretch = 1;

        private BeingPoint at(double x, double y, double z) {
            return new BeingPoint(x, y, this.baseZ + (z - this.baseZ) * this.stretch);
        }

        private BeingPoint vec(double x, double y, double z) {
            return new BeingPoint(x, y, z * this.stretch);
        }

        /**
         * What {@code head} builds with its heights above {@code base} stretched by {@code by}: a token that must stand
         * with its true shape on screen, though the board shows heights shortened by its lift.
         */
        Works upright(double base, double by, Consumer<Works> head) {
            Works built = new Works();
            built.baseZ = base;
            built.stretch = by;
            head.accept(built);
            this.parts.addAll(built.parts);
            return this;
        }

        Works ball(double x, double y, double z, double r, Color c) {
            this.parts.add(BeingPart.Ball.of(at(x, y, z), r, c, BeingPart.Material.SOFT));
            return this;
        }

        Works stone(double x, double y, double z, double r, Color c) {
            this.parts.add(BeingPart.Ball.of(at(x, y, z), r, c, BeingPart.Material.STONE));
            return this;
        }

        /** A light, or a level flat face seen from above: one flat tone. */
        Works lamp(double x, double y, double z, double r, Color c) {
            this.parts.add(BeingPart.Ball.of(at(x, y, z), r, c, BeingPart.Material.LAMP));
            return this;
        }

        Works sheer(double x, double y, double z, double r, Color c, double alpha) {
            this.parts.add(BeingPart.Ball.of(at(x, y, z), r, c, BeingPart.Material.SHEER).withAlpha(alpha));
            return this;
        }

        Works limb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color c) {
            this.parts.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, c));
            return this;
        }

        Works stoneLimb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color c) {
            this.parts.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, c).as(BeingPart.Material.STONE));
            return this;
        }

        /** A bar of light that tapers: a wisp in glass, a glowing band. */
        Works flow(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color c) {
            this.parts.add(BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, c).as(BeingPart.Material.LAMP));
            return this;
        }

        /**
         * A see-through ball where {@code (x, y, z)} shows, sorted {@code ahead} nearer the eye, so what is inside it
         * is painted under it.
         */
        Works glass(double x, double y, double z, double r, Color c, double alpha, double ahead) {
            return this.sheer(x, y + ahead, z + ahead / BeingPainter.LIFT, r, c, alpha);
        }

        /**
         * A flat panel round {@code (x, y, z)} reaching {@code across} and {@code up}: {@code squareness} 2 a diamond (a
         * crystal's facet), 1 an oval, near 0 a square (a wall). {@code front} where it faces the eye.
         */
        Works plate(double x, double y, double z, double[] across, double[] up, double squareness, Color front, Color back) {
            this.parts.add(BeingPart.Plate.of(at(x, y, z), vec(across[0], across[1], across[2]), vec(up[0], up[1], up[2]), front,
                    back).withSquareness(squareness));
            return this;
        }

        /**
         * A crystal: a faceted shard from {@code (x, y, z)} up {@code h}, {@code r} wide at its waist, leaning {@code lean}
         * of its height toward {@code bearing}; three diamond facets round a core, lit on the side toward the eye.
         */
        Works shard(double x, double y, double z, double h, double r, double lean, double bearing, Color colour) {
            return this.shard(x, y, z, h, r, lean, bearing, colour, 3);
        }

        /**
         * The same crystal in {@code facets} facets: three round a core for a great one, two round a core for a middling
         * one, one flat facet toward the eye and no core for a small one, which reads as a crystal at its size.
         */
        Works shard(double x, double y, double z, double h, double r, double lean, double bearing, Color colour, int facets) {
            double tx = x + Math.cos(bearing) * lean * h;
            double ty = y + Math.sin(bearing) * lean * h;
            double mx = (x + tx) / 2;
            double my = (y + ty) / 2;
            double[] up = {(tx - x) / 2, (ty - y) / 2, h / 2};
            if (facets == 1) {
                return this.plate(mx, my + r * 0.3, z + h / 2, new double[] {r, 0, 0}, up, 2, mix(colour, Color.WHITE, 0.22),
                        mix(colour, Color.BLACK, 0.3));
            }
            this.limb(x, y, z, r * 0.62, tx, ty, z + h * 0.92, r * 0.08, mix(colour, Color.BLACK, 0.18));
            for (int i = 0; i < facets; i++) {
                double a = Math.toRadians(facets == 3 ? 30 + 60 * i : 50 + 80 * i);
                double[] across = {Math.cos(a) * r, Math.sin(a) * r * 0.55, 0};
                Color front = mix(colour, Color.WHITE, 0.34 - 0.13 * i);
                Color back = mix(colour, Color.BLACK, 0.3 + 0.08 * i);
                this.plate(mx + Math.sin(a) * r * 0.12, my + 0.02 * (2 - i), z + h / 2, across, up, 2, front, back);
            }
            return this;
        }

        /**
         * A square block from {@code z0} to {@code z1}, {@code half} wide each way: the wall that faces the eye and the
         * flat top, which is all of it a viewer from the front and above sees.
         */
        Works block(double x, double y, double z0, double z1, double half, Color wall, Color top) {
            double mid = (z0 + z1) / 2;
            this.plate(x, y + half, mid, new double[] {half, 0, 0}, new double[] {0, 0, (z1 - z0) / 2}, 0.12, wall,
                    mix(wall, Color.BLACK, 0.3));
            this.plate(x, y, z1, new double[] {half, 0, 0}, new double[] {0, half, 0}, 0.12, top, top);
            return this;
        }

        /** A round drum standing from {@code z0} to {@code z1}: a painted side under a flat top in {@code top}. */
        Works drum(double x, double y, double z0, double z1, double r0, double r1, Color side, Color top) {
            this.limb(x, y, z0, r0, x, y, z1, r1, side);
            return this.lamp(x, y, z1 + 0.002, r1 * 0.96, top);
        }

        Works mark(Color c, double width, double[] normal, double... path) {
            List<BeingPoint> points = new ArrayList<>();
            for (int i = 0; i + 2 < path.length; i += 3) {
                points.add(at(path[i], path[i + 1], path[i + 2]));
            }
            this.parts.add(new BeingPart.Mark(points, vec(normal[0], normal[1], normal[2]), width, c));
            return this;
        }

        Works halo(double x, double y, double z, double r, Color c, double alpha) {
            this.parts.add(new BeingPart.Halo(at(x, y, z), r, c, Math.clamp(alpha, 0, 1)));
            return this;
        }

        /** What {@code head} builds along {@code +x}, turned {@code radians} in plan. */
        Works turned(double radians, Consumer<Works> head) {
            Works built = new Works();
            head.accept(built);
            double cos = Math.cos(radians);
            double sin = Math.sin(radians);
            built.parts.forEach(part -> this.parts.add(part.turned(cos, sin, 0)));
            return this;
        }

        Works shadow(double width) {
            this.shadow = width;
            return this;
        }

        int count() {
            return this.parts.size();
        }

        /** The work as it stands {@code risen} of the way up: squat and wide while it rises, a little tall as it lands. */
        Being done(double risen) {
            if (risen >= 1) {
                return new Being(this.parts, 0, this.shadow);
            }
            double t = Math.clamp(risen, 0, 1);
            double height = risenHeight(t);
            double width = t < 0.7 ? 1.18 - 0.24 * (t / 0.7) : 0.94 + 0.06 * ((t - 0.7) / 0.3);
            return new Being(this.parts.stream().map(part -> part.squashed(height, width)).toList(), 0, this.shadow * width);
        }
    }

    /** How tall a work stands {@code risen} of the way up onto its cell or into its tier: squat, past its height, back. */
    static double risenHeight(double risen) {
        double t = Math.clamp(risen, 0, 1);
        return t >= 1 ? 1 : t < 0.7 ? 0.25 + 0.9 * (t / 0.7) : 1.15 - 0.15 * ((t - 0.7) / 0.3);
    }

    static Color mix(Color a, Color b, double share) {
        return BeingPainter.mix(a, b, share);
    }

    /**
     * The stone a tower stands on: bare paving, then a step, two, an inlay in the tower's colour, and at the fifth
     * tier a wider foot with a lit ring and four studs. Returns the height of its top.
     */
    private static double footing(Works w, int tier, Color tower) {
        Color top = mix(STONE, tower, 0.24);
        Color side = mix(top, Color.BLACK, 0.34);
        Color low = mix(top, Color.BLACK, 0.16);
        Color lowSide = mix(low, Color.BLACK, 0.34);
        Color inlay = mix(top, tower, 0.6);
        switch (tier) {
            case 0 -> {
                w.lamp(0, 0, 0.002, 0.27, mix(top, Color.BLACK, 0.5));
                w.shadow(0.3);
                return 0.005;
            }
            case 1 -> {
                w.drum(0, 0, 0, 0.07, 0.31, 0.30, side, top);
                w.shadow(0.35);
                return 0.075;
            }
            case 2 -> {
                w.drum(0, 0, 0, 0.06, 0.36, 0.35, lowSide, low);
                w.drum(0, 0, 0.062, 0.14, 0.29, 0.28, side, top);
                w.shadow(0.4);
                return 0.145;
            }
            case 3 -> {
                w.drum(0, 0, 0, 0.07, 0.40, 0.39, lowSide, low);
                w.drum(0, 0, 0.072, 0.17, 0.32, 0.31, side, top);
                w.lamp(0, 0, 0.176, 0.235, inlay);
                w.lamp(0, 0, 0.178, 0.19, top);
                w.shadow(0.44);
                return 0.18;
            }
            default -> {
                w.drum(0, 0, 0, 0.07, 0.47, 0.46, lowSide, low);
                for (int i = 0; i < 4; i++) {
                    double a = Math.toRadians(45 + 90 * i);
                    w.ball(0.41 * Math.cos(a), 0.41 * Math.sin(a), 0.1, 0.05, GOLD);
                }
                w.drum(0, 0, 0.072, 0.17, 0.38, 0.37, side, top);
                w.lamp(0, 0, 0.176, 0.33, mix(inlay, Color.WHITE, 0.25));
                w.lamp(0, 0, 0.178, 0.27, top);
                w.halo(0, 0, 0.176, 0.5, tower, 0.16);
                w.shadow(0.52);
                return 0.18;
            }
        }
    }

    // ---------------------------------------------------------------- Sniper

    /** A long rifle under a green hood on a tripod; its lens is its eye. */
    static Being sniper(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), SNIPER);
        double k = p.thick();
        double tall = 0.3 + 0.05 * p.tall();
        double h = z + tall + 0.08 - 0.03 * (1 - p.wake());
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(30 + 120 * i);
            w.limb(0.25 * k * Math.cos(a), 0.25 * k * Math.sin(a), z + 0.03, 0.05 * k, 0, 0, z + tall, 0.045 * k, WOOD);
        }
        if (p.great()) {
            w.lamp(0, 0, z + tall * 0.45, 0.13, WOOD_DARK);
        }
        boolean frenzy = p.has(Pick.FRENZY);
        boolean jammed = p.has(Pick.JAMMED);
        double droop = (1 - p.wake()) * 0.26 + (jammed ? 0.18 : 0);
        double shakeX = frenzy ? 0.025 * Math.sin(p.seconds() * 41) : 0;
        double shakeY = frenzy ? 0.02 * Math.cos(p.seconds() * 33) : 0;
        double back = p.recoil() * 0.08 - shakeX;
        double reach = 0.56 + 0.04 * p.tall() + (p.has(Pick.LONG_BARREL) ? 0.12 : 0);
        Color barrel = mix(SNIPER, IRON_DARK, 0.7);
        Color ribbon = frenzy ? new Color(0xff4a3a) : p.has(Pick.EXECUTIONER) ? new Color(0x5a1418)
                : mix(SNIPER, Color.WHITE, 0.22);
        double wave = (frenzy ? 0.08 : 0.04) * Math.sin(p.seconds() * (frenzy ? 9 : 3.1));
        double hy = shakeY;
        w.turned(p.aim(), head -> {
            head.limb(-0.1 - back, hy, h + 0.04, 0.085 * k, -0.36 - back, hy + wave, h - 0.03 + wave, 0.02, ribbon);
            double tipZ = h + 0.05 - droop;
            head.limb(0.04 - back, hy, h, 0.07 * k, reach - back, hy, tipZ, 0.043 * k, barrel);
            if (p.has(Pick.SILVER_ROUND)) {
                // A silver front third: the next round is silver.
                head.limb(reach * 0.62 - back, hy, h + 0.035 - droop * 0.62, 0.06 * k, reach - back, hy, tipZ, 0.056 * k,
                        new Color(0xe4f0ff));
                head.lamp(reach - 0.08 - back, hy, tipZ + 0.04, 0.018, Color.WHITE);
                head.halo(reach - 0.06 - back, hy, tipZ + 0.02, 0.2, new Color(0xcfe4ff), 0.55);
            }
            if (p.has(Pick.HOLLOW_POINT)) {
                // An orange band round the barrel's middle: the next round is hollow.
                head.limb(reach * 0.44 - back, hy, h + 0.03 - droop * 0.44, 0.075 * k, reach * 0.6 - back, hy,
                        h + 0.033 - droop * 0.6, 0.075 * k, new Color(0xf09a40));
            }
            if (p.has(Pick.RIFLING)) {
                // Rifling: a spiral groove running down the barrel.
                double[] up = {0, 0.3, 1};
                double[] path = new double[3 * 17];
                for (int i = 0; i < 17; i++) {
                    double t = i / 16.0;
                    double twist = 6 * Math.PI * t;
                    path[3 * i] = 0.1 + (reach - 0.14) * t - back;
                    path[3 * i + 1] = hy + 0.04 * k * Math.sin(twist);
                    path[3 * i + 2] = h + 0.01 + (tipZ - h - 0.01) * t + 0.04 * k * Math.cos(twist);
                }
                head.mark(mix(IRON_DARK, Color.WHITE, 0.45), 0.008, up, path);
            }
            if (p.has(Pick.HEAVY_ROUNDS)) {
                // Heavy rounds: a muzzle brake, a squat block slotted at the barrel's end.
                head.block(reach - 0.03 - back, hy, tipZ - 0.045, tipZ + 0.045, 0.05 * k, IRON, mix(IRON, Color.WHITE, 0.25));
            }
            if (p.has(Pick.KEEN_FOCUS)) {
                // Keen Eye at full focus: a gold line down the barrel.
                head.flow(0.08 - back, hy, h + 0.055, 0.012, reach - 0.04 - back, hy, tipZ + 0.04, 0.009, KEEN_GOLD);
            }
            if (p.has(Pick.MAGAZINE) || p.has(Pick.FOURTH_SHOT)) {
                // A box magazine under the barrel, four rounds: spent, it drops out and a fresh one slides in.
                double r = p.reload();
                double drop = r <= 0 ? 0 : r < 0.4 ? r / 0.4 : 1;
                double in = r < 0.5 ? 0 : Math.min(1, (r - 0.5) / 0.35);
                if (drop < 1) {
                    double fall = 0.3 * drop * drop;
                    head.block(0.2 - back + 0.05 * drop, hy + 0.06 * drop, h - 0.2 - fall, h - 0.01 - fall, 0.06 * k,
                            IRON, mix(IRON, Color.WHITE, 0.3));
                }
                if (r > 0.5) {
                    head.block(0.2 - back, hy, h - 0.2 - 0.14 * (1 - in), h - 0.01 - 0.14 * (1 - in), 0.06 * k, IRON,
                            p.trim());
                }
            }
            head.ball(-0.03 - back, hy, h + 0.03, 0.165 * k * (1 + 0.1 * p.recoil()), SNIPER);
            if (p.great()) {
                head.ball(-0.02 - back, hy - 0.17, h, 0.085, mix(SNIPER, IRON_DARK, 0.45));
                head.ball(-0.02 - back, hy + 0.17, h, 0.085, mix(SNIPER, IRON_DARK, 0.45));
            }
            double eye = h + 0.2 * k;
            double lensX = 0.165 - back;
            double lensZ = eye + 0.008 - droop * 0.3;
            head.limb(-0.05 - back, hy, eye, 0.055 * k, 0.12 - back, hy, eye + 0.005 - droop * 0.3, 0.062 * k, IRON_DARK);
            boolean keen = p.has(Pick.KEEN_FOCUS);
            boolean focus = p.has(Pick.FOCUS) || p.has(Pick.DEEP_FOCUS);
            boolean doom = p.has(Pick.EXECUTABLE);
            Color lens = doom ? new Color(0xff3030) : keen ? KEEN_GOLD : focus ? FOCUS_GREEN
                    : p.tier() >= TALLEST ? GOLD : new Color(0xe8ffd0);
            double lensR = (keen ? 0.07 : focus ? 0.06 : 0.05) * k;
            head.lamp(lensX, hy, lensZ, lensR, jammed ? mix(lens, Color.BLACK, 0.6) : lens);
            if (keen) {
                head.lamp(lensX + 0.004, hy, lensZ + 0.004, lensR * 0.35, new Color(0x2a1a04));
            }
            head.halo(lensX, hy, lensZ, (keen ? 0.32 : focus ? 0.28 : 0.2) * k, lens,
                    jammed ? 0.05 : p.glow() + (keen || focus ? 0.35 : 0));
            if (p.has(Pick.DEEP_FOCUS)) {
                // Focus held past the first five stacks: rings stacked round the lens, one for each five more.
                for (int ring = 1; ring <= 2; ring++) {
                    head.halo(lensX, hy, lensZ, (0.28 + 0.12 * ring) * k, FOCUS_GREEN, 0.35);
                }
            }
            if (p.has(Pick.EXECUTIONER)) {
                // Executioner: a tally of red notches on the hood, one for each enemy it has executed.
                double[] up = {0, -1, 0.2};
                for (int i = 0; i < 3; i++) {
                    double nx = -0.1 + 0.045 * i - back;
                    head.mark(new Color(0xc02828), 0.014, up, nx, hy - 0.155 * k, h + 0.0, nx, hy - 0.155 * k, h + 0.07);
                }
            }
            if (p.has(Pick.HEADHUNTER)) {
                // A hunter's reticle round the lens: a ring of red-orange, a cross line through it.
                double[] up = {0, 0.3, 1};
                double[] ring = new double[3 * 13];
                for (int i = 0; i < 13; i++) {
                    double t = 2 * Math.PI * i / 12;
                    ring[3 * i] = lensX + lensR * 1.9 * Math.cos(t);
                    ring[3 * i + 1] = hy + lensR * 1.9 * Math.sin(t);
                    ring[3 * i + 2] = lensZ + 0.01;
                }
                head.mark(HUNT, 0.016, up, ring);
                head.mark(HUNT, 0.012, up, lensX - lensR * 2.6, hy, lensZ + 0.01, lensX + lensR * 2.6, hy, lensZ + 0.01);
            }
            if (p.tier() >= 2) {
                head.ball(reach - back - 0.02, hy, tipZ, 0.058 * k, p.trim());
            }
            if (p.great()) {
                head.ball(reach * 0.55 - back, hy, h + 0.03 - droop * 0.5, 0.075, GOLD);
            }
            if (p.has(Pick.FOURTH_SHOT)) {
                // The fourth shot is loaded: the muzzle burns white in a red glow.
                head.lamp(reach - back + 0.02, hy, tipZ + 0.01, 0.045 * k, Color.WHITE);
                head.halo(reach - back + 0.02, hy, tipZ + 0.01, 0.26, new Color(0xff5a5a), 0.85);
            }
            if (frenzy) {
                // Frenzy: red sparks thrown off the shaking head.
                for (int i = 0; i < 4; i++) {
                    double t = p.seconds() * 3 + i * 1.7;
                    double out = 0.16 + 0.08 * ((t % 1 + 1) % 1);
                    head.lamp(-0.03 - back + out * Math.cos(i * 1.9), hy + out * Math.sin(i * 1.9), h + 0.12 + 0.12 * ((t % 1 + 1) % 1),
                            0.016, new Color(0xff6a3a));
                }
                head.halo(-0.03 - back, hy, h + 0.06, 0.3, new Color(0xff4a3a), 0.45);
            }
            if (p.recoil() > 0.75) {
                head.lamp(reach + 0.08, hy, h + 0.055, 0.085 * k, new Color(0xfff2c0));
                head.halo(reach + 0.08, hy, h + 0.055, 0.34, new Color(0xfff2c0), 0.7);
            }
        });
        return w.done(p.risen());
    }

    // ---------------------------------------------------------------- Burst and its forks

    /**
     * An onager: a sled of two side rails and two crossbeams, a coral skein twisted between the rails, two uprights
     * with a padded bar across their tops, and the arm out of the skein with a stone in its cup. Cocked, the arm lies
     * back along the sled; thrown, it stands up against the bar.
     */
    static Being burst(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), BURST);
        double k = p.thick();
        double grown = 1 + 0.05 * p.tall();
        double thrown = Math.clamp(p.recoil() * 1.4, 0, 1);
        double lean = Math.toRadians(166 - 92 * thrown);
        double arm = (p.has(Pick.LONG_BARREL) ? 0.42 : 0.33) * grown;
        Color rail = p.great() ? IRON : WOOD_DARK;
        w.turned(Math.toRadians(-32), frame -> {
            double half = 0.15 * grown * (p.great() ? 1.1 : 1);
            double length = 0.29 * grown;
            for (int side = -1; side <= 1; side += 2) {
                frame.limb(-length, half * side, z + 0.05, 0.045 * k, length, half * side, z + 0.05, 0.045 * k, rail);
                frame.limb(length * side, -half, z + 0.06, 0.035 * k, length * side, half, z + 0.06, 0.035 * k, WOOD);
            }
            if (p.great()) {
                for (int side = -1; side <= 1; side += 2) {
                    frame.ball(-length, half * side, z + 0.05, 0.07, GOLD);
                    frame.ball(length, half * side, z + 0.05, 0.07, GOLD);
                }
            }
            double posts = 0.16 * grown;
            double bar = z + 0.34 * grown;
            for (int side = -1; side <= 1; side += 2) {
                frame.limb(posts, half * side, z + 0.05, 0.04 * k, posts, half * 0.9 * side, bar, 0.035 * k, WOOD);
            }
            frame.limb(posts, -half * 0.95, bar, 0.05 * k, posts, half * 0.95, bar, 0.05 * k, BURST);
            if (p.tier() >= TALLEST) {
                frame.ball(posts, -half * 0.95, bar, 0.055 * k, GOLD);
                frame.ball(posts, half * 0.95, bar, 0.055 * k, GOLD);
            }
            double skeinX = -0.02;
            double skeinZ = z + 0.1;
            frame.limb(skeinX, -half * 0.85, skeinZ, 0.055 * k, skeinX, half * 0.85, skeinZ, 0.055 * k, mix(BURST, WOOD_DARK, 0.25));
            double tipX = skeinX + arm * Math.cos(lean);
            double tipZ = skeinZ + 0.02 + arm * Math.sin(lean);
            frame.limb(skeinX, 0, skeinZ + 0.02, 0.045 * k, tipX, 0, tipZ, 0.035 * k, WOOD);
            frame.ball(tipX, 0, tipZ + 0.02, 0.07 * k, WOOD_DARK);
            if (thrown < 0.2) {
                double r = 0.075 * k * (p.tier() >= 2 ? 1.1 : 1);
                if (p.has(Pick.FLINT_STONES)) {
                    // Flint: a dark knapped shard that cuts through armour.
                    frame.shard(tipX, 0, tipZ + 0.02, r * 2.4, r * 0.9, 0.1, 0, new Color(0x4a4e5a), 2);
                } else if (p.has(Pick.HARD_STONES)) {
                    // Hard Stones: a larger, darker stone.
                    frame.stone(tipX, 0, tipZ + r * 1.25, r * 1.3, new Color(0x6a6e78));
                } else {
                    frame.stone(tipX, 0, tipZ + r, r, new Color(0xd4d7de));
                    if (p.has(Pick.SHARP_STONES)) {
                        // Sharp Stones: spikes set in the stone.
                        for (int i = 0; i < 3; i++) {
                            double a = Math.toRadians(90 + 120 * i);
                            frame.shard(tipX + r * 0.7 * Math.cos(a), r * 0.7 * Math.sin(a), tipZ + r * 1.4, r * 1.1, r * 0.35,
                                    0.6, a, new Color(0xf0f0f4), 1);
                        }
                    }
                }
            }
        });
        return w.done(p.risen());
    }

    /** A copper coil under a ball of pale light. */
    static Being stormcaller(Pose p) {
        Works w = new Works();
        int tier = Math.max(1, p.tier());
        double z = footing(w, tier, STORMCALLER);
        double k = p.thick();
        int tall = Math.max(1, p.tall());
        double height = 0.36 + 0.1 * tall;
        Color copper = new Color(0xc98a52);
        w.drum(0, 0, z, z + height, 0.16 * k, 0.095 * k, copper, mix(copper, Color.WHITE, 0.2));
        if (p.has(Pick.SHOCKWAVE)) {
            // Shockwave: the coil itself is the ripple. Its collars become more and thinner rings of light that widen
            // toward its foot, so from above they lie round the ball as rings running out from it.
            int rings = 3 + tall;
            for (int i = 0; i < rings; i++) {
                double share = (i + 0.4) / (rings + 0.1);
                double r = (0.29 - 0.17 * share) * k;
                double level = z + height * share;
                Color rim = mix(new Color(0xc8d4ff), STORMCALLER, 0.25 * (i % 2));
                w.limb(0, 0, level - 0.008, r, 0, 0, level + 0.008, r, rim);
                w.lamp(0, 0, level + 0.009, r - 0.024 * k, mix(copper, new Color(0x2a2e48), 0.55));
            }
        } else {
            int collars = 1 + tall;
            for (int i = 0; i < collars; i++) {
                double share = (i + 0.6) / (collars + 0.4);
                double r = (0.215 - 0.09 * share) * k;
                w.limb(0, 0, z + height * share - 0.012, r, 0, 0, z + height * share + 0.012, r, STORMCALLER);
            }
        }
        Color light = new Color(0xe6ecff);
        double top = z + height + 0.12 * k;
        double gather = p.recoil() > 0.75 ? 0 : p.recoil();
        boolean charged = p.has(Pick.CHARGED);
        w.lamp(0, 0, top, (0.12 + 0.008 * tall) * k * (1 - 0.3 * gather) * (charged ? 1.12 : 1),
                gather > 0 || charged ? Color.WHITE : light);
        if (charged) {
            // A full ability waits: the ball pale and steady, a bright ring round it.
            w.halo(0, 0, top, 0.55 * k, new Color(0xdfe6ff), 0.75);
        }
        w.halo(0, 0, top, 0.4 * k, STORMCALLER, p.glow() + 0.25 + 0.3 * gather);
        if (p.recoil() > 0.75) {
            w.lamp(0, 0, top, 0.2 * k, Color.WHITE);
            w.halo(0, 0, top, 0.75 * k, STORMCALLER, 0.9);
        }
        if (p.has(Pick.ARC_PRIMED)) {
            // The next shot is an Arc: three jagged arcs crawl round the ball.
            double[] up = {0, 0.3, 1};
            for (int arc = 0; arc < 3; arc++) {
                double[] path = new double[3 * 7];
                for (int i = 0; i < 7; i++) {
                    double a = p.seconds() * 2 + arc * 2.1 + i * 0.32;
                    double out = (0.17 + 0.04 * (i % 2)) * k;
                    path[3 * i] = out * Math.cos(a);
                    path[3 * i + 1] = out * Math.sin(a);
                    path[3 * i + 2] = top + 0.06 * Math.sin(a * 1.7 + arc);
                }
                w.mark(new Color(0xd8e6ff), 0.014, up, path);
            }
            w.halo(0, 0, top, 0.48 * k, new Color(0x9ab8ff), 0.5);
        }
        boolean storm = p.has(Pick.SHOCKWAVE) || p.has(Pick.THUNDERSTRIKE);
        if (tier >= TALLEST && !storm) {
            int prongs = p.great() ? 4 : 3;
            for (int i = 0; i < prongs; i++) {
                double a = Math.toRadians(90 + 360.0 * i / prongs) + p.seconds() * 0.5;
                w.ball(0.25 * k * Math.cos(a), 0.25 * k * Math.sin(a), top - 0.05, 0.045 * k, GOLD);
            }
        }
        if (p.has(Pick.THUNDERSTRIKE)) {
            // A rod above the ball, forked at its tip: it calls the bolt down.
            double tip = top + 0.48;
            w.limb(0, 0, top + 0.06 * k, 0.055 * k, 0, 0, tip, 0.018, GOLD);
            for (int side = -1; side <= 1; side += 2) {
                w.limb(0, 0, tip - 0.2, 0.03, 0.15 * side, 0, tip - 0.02, 0.012, GOLD);
            }
            w.lamp(0, 0, tip + 0.04, 0.05 * k, light);
            w.halo(0, 0, tip + 0.04, 0.26, STORMCALLER, p.glow() + 0.3);
            // A small storm hangs over the rod, lit from below: the bolt it calls comes out of it.
            double cloud = tip + 0.22;
            double drift = 0.02 * Math.sin(p.seconds() * 0.7);
            Color cloudy = new Color(0x343a52);
            w.ball(-0.11 + drift, 0, cloud, 0.085 * k, cloudy);
            w.ball(0.1 + drift, 0.01, cloud - 0.01, 0.08 * k, cloudy);
            w.ball(drift, -0.01, cloud + 0.04, 0.11 * k, mix(cloudy, Color.WHITE, 0.08));
            w.halo(drift, 0.02, cloud - 0.07, 0.16, STORMCALLER, 0.25 + 0.25 * p.glow());
        }
        if (p.great()) {
            for (int side = -1; side <= 1; side += 2) {
                w.limb(0.3 * side, 0.12, z, 0.07, 0.3 * side, 0.12, z + 0.22, 0.045, copper);
                w.lamp(0.3 * side, 0.12, z + 0.3, 0.06, light);
                w.halo(0.3 * side, 0.12, z + 0.3, 0.18, STORMCALLER, p.glow());
            }
        }
        return w.done(p.risen());
    }

    /** A ball of violet glass in three claws, something turning inside it. */
    static Being hexer(Pose p) {
        Works w = new Works();
        int tier = Math.max(1, p.tier());
        double z = footing(w, tier, HEXER);
        double k = p.thick();
        int tall = Math.max(1, p.tall());
        Color dark = new Color(0x5a5072);
        double height = 0.14 + 0.07 * tall;
        w.drum(0, 0, z, z + height, 0.15 * k, 0.12 * k, dark, mix(dark, Color.WHITE, 0.16));
        double ball = (0.19 + 0.008 * tall) * k;
        double top = z + height + ball + 0.03;
        int claws = p.great() ? 4 : 3;
        for (int i = 0; i < claws; i++) {
            double a = Math.toRadians(90 + 360.0 * i / claws);
            double open = (ball + 0.02) * (1 + 0.35 * p.recoil());
            w.limb(0.12 * k * Math.cos(a), 0.12 * k * Math.sin(a), z + height, 0.048 * k, open * Math.cos(a),
                    open * Math.sin(a), top - 0.02 - 0.05 * p.recoil(), 0.028 * k, p.trim());
        }
        double turn = p.seconds() * 1.3;
        List<Color> hexes = new ArrayList<>();
        if (p.has(Pick.DOOM)) {
            hexes.add(DOOM);
        }
        if (p.has(Pick.BLIGHT)) {
            hexes.add(BLIGHT);
        }
        Color glass = hexes.isEmpty() ? HEXER : mix(HEXER, hexes.getFirst(), 0.6);
        if (hexes.isEmpty() && !p.has(Pick.BACKLASH)) {
            w.lamp(0.06 * Math.cos(turn), 0.04 * Math.sin(turn), top + 0.03 * Math.sin(turn), 0.065 * k, new Color(0xf0dcff));
        }
        // A hex it owns flows in the glass as three wisps of its colour; Backlash threads two the other way through them.
        for (Color hex : hexes) {
            wisps(w, top, ball, turn, 3, 1, mix(hex, Color.WHITE, 0.25));
        }
        if (p.has(Pick.BACKLASH)) {
            wisps(w, top, ball, -turn * 1.4 + 1, 3, -1, BACKLASH);
            for (int i = 0; i < claws; i++) {
                double a = Math.toRadians(90 + 360.0 * i / claws);
                w.lamp((ball + 0.03) * Math.cos(a), (ball + 0.03) * Math.sin(a), top + 0.01, 0.036 * k, BACKLASH);
            }
        }
        if (p.has(Pick.CHARGED)) {
            // A full ability waits: a pale steady light fills the glass.
            w.lamp(0, 0, top, ball * 0.55, new Color(0xf4eaff));
            w.halo(0, 0, top, 0.5 * k, new Color(0xf0e0ff), 0.7);
        }
        w.glass(0, 0, top, ball, glass, 0.42, 0.3);
        w.halo(0, 0, top, (0.4 + 0.25 * p.recoil()) * k, hexes.isEmpty() ? HEXER : hexes.getFirst(),
                p.glow() + 0.12 + 0.5 * p.recoil());
        if (p.has(Pick.BACKLASH)) {
            w.halo(0, ball * 0.5, top - ball * 0.6, 0.36 * k, BACKLASH, 0.2 + p.glow());
        }
        if (p.great()) {
            for (int i = 0; i < 5; i++) {
                double a = Math.toRadians(54 + 72 * i);
                w.lamp(0.32 * Math.cos(a), 0.32 * Math.sin(a), z + 0.04, 0.035, new Color(0xf0dcff));
                w.halo(0.32 * Math.cos(a), 0.32 * Math.sin(a), z + 0.04, 0.1, HEXER, 0.4);
            }
        }
        return w.done(p.risen());
    }

    /** {@code count} wisps of light turning in a glass ball of {@code ball} round {@code (0, 0, top)}. */
    private static void wisps(Works w, double top, double ball, double turn, int count, int way, Color colour) {
        double ring = ball * 0.56;
        for (int i = 0; i < count; i++) {
            double a = turn + 2 * Math.PI * i / count;
            double b = a + way * 1.25;
            double tilt = 0.8 * i + 0.4;
            w.flow(ring * Math.cos(a), ring * 0.7 * Math.sin(a), top + ring * 0.55 * Math.sin(a + tilt), ball * 0.2,
                    ring * Math.cos(b), ring * 0.7 * Math.sin(b), top + ring * 0.55 * Math.sin(b + tilt), ball * 0.05, colour);
        }
    }

    // ---------------------------------------------------------------- Mortar

    /** A fat barrel on three braced legs, its shells waiting at its feet. */
    static Being mortar(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), MORTAR);
        double k = p.thick();
        double grown = 1 + 0.06 * p.tall();
        double squat = p.recoil() * 0.14;
        double hip = z + 0.22 * grown - squat;
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(30 + 120 * i);
            double out = 0.27 * grown * (p.great() ? 1.12 : 1) + p.recoil() * 0.04;
            w.limb(out * Math.cos(a), out * Math.sin(a), z + 0.04, 0.05 * k, 0.1 * Math.cos(a), 0.1 * Math.sin(a), hip, 0.062 * k,
                    IRON);
            w.ball(out * Math.cos(a), out * Math.sin(a), z + 0.045, 0.065 * k, IRON_DARK);
        }
        w.ball(0, 0, hip + 0.02, 0.19 * grown * k, MORTAR);
        // A steep barrel along the aim: it slides back down its own length as it fires and runs out again.
        double kick = p.recoil() * 0.1;
        double wide = 0.13 * grown * k;
        double reach = 0.1 * grown;
        double rise = (0.4 + (p.has(Pick.LONG_BARREL) ? 0.12 : 0)) * grown;
        double unit = Math.hypot(reach, rise);
        double bx = -kick * reach / unit;
        double bz = hip + 0.05 - kick * rise / unit;
        double mouthX = bx + reach;
        double mouthZ = bz + rise;
        w.turned(p.aim(), head -> {
            head.limb(bx - 0.04, 0, bz - 0.04, wide * 1.12, mouthX, 0, mouthZ, wide * 0.92, MORTAR);
            head.limb(mouthX - 0.012, 0, mouthZ - 0.02, wide * 1.05, mouthX + 0.004, 0, mouthZ + 0.008, wide * 1.05,
                    mix(MORTAR, Color.BLACK, 0.25));
            if (p.tier() >= 2) {
                head.limb(bx + reach * 0.42, 0, bz + rise * 0.42, wide * 1.08, bx + reach * 0.5, 0, bz + rise * 0.5, wide * 1.06,
                        p.trim());
            }
            if (p.great()) {
                head.limb(bx + reach * 0.72, 0, bz + rise * 0.72, wide * 1.02, bx + reach * 0.8, 0, bz + rise * 0.8, wide,
                        GOLD);
            }
            head.lamp(mouthX + 0.006, 0, mouthZ + 0.012, wide * 0.62, p.has(Pick.NUKE) ? mix(SHELL_NUKE, BORE, 0.35) : BORE);
            if (p.has(Pick.NUKE)) {
                head.halo(mouthX, 0, mouthZ + 0.03, 0.34 * k, SHELL_NUKE, 0.8);
            }
            if (p.has(Pick.PREDICTIVE)) {
                // Predictive Fire: a sight on the barrel's side, a lens leading the aim.
                head.limb(bx + reach * 0.3, wide * 1.05, bz + rise * 0.3, 0.02, bx + reach * 0.62, wide * 1.05, bz + rise * 0.62,
                        0.02, IRON_DARK);
                head.lamp(bx + reach * 0.64, wide * 1.05, bz + rise * 0.64, 0.024, new Color(0x9cff8a));
            }
            if (p.has(Pick.VOLLEY)) {
                // Three rounds loaded for one firing: their noses show in the bore.
                for (int i = 0; i < 3; i++) {
                    double a = Math.toRadians(90 + 120 * i);
                    head.ball(mouthX + wide * 0.3 * Math.cos(a), wide * 0.3 * Math.sin(a), mouthZ + 0.02, wide * 0.24, p.trim());
                }
            }
            if (p.recoil() > 0.75) {
                head.lamp(mouthX + 0.05, 0, mouthZ + 0.1, 0.12 * k, new Color(0xffe6a8));
                head.halo(mouthX + 0.05, 0, mouthZ + 0.1, 0.42, new Color(0xffd890), 0.7);
            } else {
                head.halo(mouthX, 0, mouthZ + 0.02, 0.16, new Color(0xff9a50), 0.5 * p.glow());
            }
        });
        Color shell = SHELL_NORMAL;
        // The pump, as today's: a rod on the hip pushed down as it cocks, a gauge whose needle swings red when pumped.
        double pumped = p.reload() > 0 ? Math.min(1, p.reload() * 1.3) : 1;
        double px = -0.16;
        double py = -0.14;
        w.limb(px, py, z + 0.03, 0.04 * k, px, py, hip + 0.02, 0.036 * k, BRASS);
        double rod = hip + 0.06 + 0.12 * (1 - pumped);
        w.limb(px, py, hip, 0.012, px, py, rod, 0.012, IRON);
        w.limb(px - 0.05, py, rod, 0.016, px + 0.05, py, rod, 0.016, WOOD_DARK);
        w.lamp(0.02, -0.17 * grown, hip + 0.04, 0.042, new Color(0xe9e2cc));
        double needle = Math.toRadians(-210 + 240 * pumped);
        w.mark(pumped > 0.85 ? new Color(0xd0402a) : new Color(0x2a2620), 0.012, new double[] {0, -1, 0.3},
                0.02, -0.17 * grown - 0.03, hip + 0.04, 0.02 + 0.03 * Math.cos(needle), -0.17 * grown - 0.03,
                hip + 0.04 + 0.03 * Math.sin(needle));
        if (p.reload() > 0) {
            // Reloading: an arm on the hip lifts a shell off the pile in an arc and drops it into the mouth, then
            // swings back down. The shell turns with the aim only once it is over the mouth.
            double r = p.reload();
            double lift = r < 0.7 ? r / 0.7 : 1;
            double back = r < 0.7 ? 0 : (r - 0.7) / 0.3;
            double ease = 0.5 - 0.5 * Math.cos(Math.PI * lift);
            double[] from = {-0.14, 0.25, z + 0.06};
            double ax = Math.cos(p.aim());
            double ay = Math.sin(p.aim());
            double[] to = {ax * (mouthX + 0.01), ay * (mouthX + 0.01), mouthZ + 0.1};
            double sx = from[0] + (to[0] - from[0]) * ease;
            double sy = from[1] + (to[1] - from[1]) * ease;
            double sz = from[2] + (to[2] - from[2]) * ease + 0.16 * Math.sin(Math.PI * ease);
            double armX = back > 0 ? to[0] + (from[0] - to[0]) * back : sx;
            double armY = back > 0 ? to[1] + (from[1] - to[1]) * back : sy;
            double armZ = back > 0 ? to[2] + (from[2] - to[2]) * back : sz;
            w.limb(-0.1, 0.12, hip + 0.02, 0.042 * k, armX, armY, armZ + 0.04, 0.032 * k, IRON);
            if (back == 0) {
                w.ball(sx, sy, sz, 0.075 * k, p.has(Pick.VOLLEY) ? p.trim() : mix(shell, Color.WHITE, 0.35));
                w.lamp(sx + 0.02, sy, sz + 0.05, 0.025 * k, p.trim());
            }
        }
        if (p.has(Pick.QUICK_LOAD)) {
            // A brass hopper on a post, shells heaped in it, a chute down to the breech: the next one is always falling.
            double hx = -0.25;
            double hy = 0.1;
            w.limb(hx, hy, z + 0.03, 0.04, hx, hy, hip + 0.24, 0.035, IRON);
            w.limb(hx, hy, hip + 0.22, 0.05, hx, hy, hip + 0.38, 0.12 * k, BRASS);
            w.lamp(hx, hy, hip + 0.39, 0.1 * k, BORE);
            w.ball(hx - 0.035, hy, hip + 0.42, 0.052, mix(shell, Color.WHITE, 0.3));
            w.ball(hx + 0.045, hy + 0.01, hip + 0.44, 0.052, p.trim());
            w.limb(hx + 0.03, hy - 0.02, hip + 0.24, 0.035, -0.06, 0.02, hip + 0.1, 0.03, BRASS);
        } else {
            // The rack, as today's: one shell for each kind it can load, in that kind's colour, on a tray at its feet.
            List<Color> kinds = p.lit().isEmpty() ? List.of(shell, SHELL_HEAVY) : p.lit();
            double span = 0.1 * (kinds.size() - 1);
            w.limb(-0.08 - span / 2, 0.27, z + 0.03, 0.035, 0 + span / 2, 0.27, z + 0.03, 0.035, WOOD);
            for (int i = 0; i < kinds.size(); i++) {
                Color kind = kinds.get(i);
                double x = -0.04 - span / 2 + 0.1 * i;
                w.ball(x, 0.27, z + 0.075, 0.05, kind);
                if (kind.equals(SHELL_NUKE) || kind.equals(SHELL_FLARE)) {
                    w.halo(x, 0.27, z + 0.08, 0.14, kind, 0.6);
                }
            }
        }
        return w.done(p.risen());
    }

    // ---------------------------------------------------------------- Scorcher

    /** A pot-bellied tank feeding a nozzle with a pilot flame; with the dragon's breath, a dragon's head. */
    static Being scorcher(Pose p, boolean soul, boolean dragon) {
        Works w = new Works();
        Color body = soul ? new Color(0x5a5676) : SCORCHER;
        Color flame = soul ? new Color(0xc8a8ff) : p.has(Pick.HEATSTROKE) ? new Color(0xfff6b8)
                : p.has(Pick.THERMAL_SHOCK) ? new Color(0xd8f0ff) : p.has(Pick.MELTDOWN) ? new Color(0xff9a48)
                : new Color(0xffc860);
        Color metal = soul ? IRON : BRASS;
        double z = footing(w, p.tier(), soul ? SOULFIRE : SCORCHER);
        double k = p.thick();
        double grown = 1 + 0.05 * p.tall();
        double belly = 0.21 * grown * k * (1 + 0.08 * p.recoil());
        if (p.great()) {
            for (int side = -1; side <= 1; side += 2) {
                w.ball(-0.06, 0.27 * side, z + 0.12, 0.125, mix(body, Color.BLACK, 0.12));
                w.lamp(-0.06, 0.27 * side, z + 0.235, 0.05, metal);
            }
        }
        w.ball(0, 0, z + belly * 0.9, belly, body);
        if (p.has(Pick.STREAMING)) {
            // Pouring: two vents glow on the tank's side.
            for (int side = -1; side <= 1; side += 2) {
                w.lamp(0.08 * side, belly * 0.95, z + belly * 0.95, 0.03 * k, new Color(0xffb050));
            }
            w.halo(0, belly, z + belly, 0.25 * k, new Color(0xff8a30), 0.4);
        }
        double cap = z + belly * 1.75;
        w.limb(0, 0, cap, 0.1 * k, 0, 0, cap + 0.03, 0.1 * k, p.has(Pick.THERMAL_SHOCK) ? FROST : metal);
        if (p.has(Pick.HEATSTROKE)) {
            // A sun's crown round the tank's cap: the heat that makes heads swim.
            for (int i = 0; i < 8; i++) {
                double a = Math.toRadians(45 * i + 10);
                w.limb(0.11 * k * Math.cos(a), 0.11 * k * Math.sin(a), cap + 0.01, 0.034 * k, 0.24 * k * Math.cos(a),
                        0.24 * k * Math.sin(a), cap + 0.03, 0.008, GOLD);
            }
            w.halo(0, 0, cap, 0.34 * k, new Color(0xfff0a0), 0.28 + 0.3 * p.glow());
        }
        if (p.has(Pick.MELTDOWN)) {
            // A band of the tank glowing red, and slag run down to a pool at its foot: metal that melts.
            Color molten = new Color(0xff6a38);
            w.flow(0, 0, z + belly * 0.8, belly * 1.02, 0, 0, z + belly * 0.93, belly * 1.01, molten);
            w.lamp(0.1, 0.3, z + 0.004, 0.1 * k, new Color(0xff8a3c));
            w.lamp(0.1, 0.3, z + 0.006, 0.055 * k, new Color(0xffd890));
            w.lamp(0.06, 0.2, z + 0.1, 0.03, new Color(0xffb060));
            w.halo(0.1, 0.3, z + 0.01, 0.24 * k, molten, 0.3 + 0.3 * p.glow());
        }
        if (p.has(Pick.THERMAL_SHOCK)) {
            // A canister of cold strapped to the tank, frost on its cap: heat for what the cold already holds.
            w.ball(-0.22 * k, 0.14, z + 0.13, 0.115 * k, FROST);
            w.lamp(-0.22 * k, 0.14, z + 0.25 * k, 0.045 * k, new Color(0xf0fbff));
            w.limb(-0.2 * k, 0.12, z + 0.2, 0.03, -0.08, 0.04, cap, 0.028, mix(FROST, Color.WHITE, 0.3));
            w.halo(-0.22 * k, 0.14, z + 0.18, 0.26 * k, FROST, 0.2 + 0.3 * p.glow());
        }
        double h = z + belly * 1.75 + 0.14 * k;
        double flicker = 0.014 * Math.sin(p.seconds() * 9) + 0.01 * Math.sin(p.seconds() * 14.3);
        w.turned(p.aim(), head -> {
            if (dragon) {
                Color hide = mix(body, new Color(0xa02c20), 0.45);
                Color horn = new Color(0xf0e0c0);
                double snout = p.has(Pick.LONG_BARREL) ? 0.1 : 0;
                head.limb(-0.04, 0, h + 0.02, 0.17 * k, 0.36 + snout, 0, h - 0.02, 0.115 * k, hide);
                head.limb(0.22, 0, h - 0.1, 0.08 * k, 0.4 + snout, 0, h - 0.11 - 0.06 * p.recoil(), 0.06 * k, mix(hide, Color.BLACK, 0.22));
                for (int side = -1; side <= 1; side += 2) {
                    head.limb(-0.08, 0.1 * side * k, h + 0.12, 0.05 * k, -0.32, 0.18 * side * k, h + 0.28, 0.01, horn);
                    if (p.great()) {
                        head.limb(-0.1, 0.12 * side * k, h + 0.02, 0.035, -0.28, 0.24 * side, h + 0.08, 0.01, horn);
                    }
                    head.lamp(0.15, 0.11 * side * k, h + 0.1, 0.036 * k, flame);
                }
                head.lamp(0.47 + snout, 0, h - 0.055, 0.046 * k + flicker, flame);
                head.halo(0.47 + snout, 0, h - 0.055, 0.24 * k, flame, p.glow() + 0.15);
                pour(head, 0.47 + snout, h - 0.055, k, p.has(Pick.STREAMING) ? 1 : p.recoil(), flame);
            } else {
                head.ball(-0.02, 0, h - 0.03, 0.1 * k, IRON);
                double tip = p.has(Pick.LONG_BARREL) ? 0.6 : 0.47;
                head.limb(0.04, 0, h, 0.075 * k, tip - 0.17, 0, h, 0.058 * k, IRON_DARK);
                if (p.has(Pick.WIDE_NOZZLE)) {
                    // Wide Nozzle: a flat fan mouth, broad across, thin up and down.
                    head.limb(tip - 0.17, 0, h, 0.058 * k, tip - 0.07, 0, h, 0.07 * k, metal);
                    head.plate(tip - 0.04, 0, h, new double[] {0.07, 0, 0}, new double[] {0, 0.16 * k, 0}, 0.4, metal,
                            mix(metal, Color.BLACK, 0.3));
                } else {
                    head.limb(tip - 0.17, 0, h, 0.058 * k, tip - 0.07, 0, h, 0.092 * k, metal);
                }
                head.lamp(tip, 0, h + 0.005 + flicker, 0.046 * k + flicker, p.has(Pick.STREAMING) ? Color.WHITE : flame);
                head.halo(tip, 0, h, 0.22 * k, flame, p.glow() + 0.15);
                pour(head, tip, h, k, p.has(Pick.STREAMING) ? 1 : p.recoil(), flame);
                if (soul) {
                    head.lamp(-0.02, 0.0, h + 0.13 * k, 0.04, flame);
                }
            }
        });
        return w.done(p.risen());
    }

    /** The stream a Scorcher pours from its nozzle at {@code x}, as long as {@code pouring} says, white at its root. */
    private static void pour(Works head, double x, double h, double k, double pouring, Color flame) {
        if (pouring <= 0.05) {
            return;
        }
        double reach = 0.42 * pouring;
        head.flow(x, 0, h, 0.05 * k, x + reach, 0, h - 0.04, 0.11 * k * pouring, mix(flame, new Color(0xff6a20), 0.35));
        head.flow(x, 0, h, 0.03 * k, x + reach * 0.6, 0, h - 0.02, 0.05 * k, mix(flame, Color.WHITE, 0.5));
        head.halo(x + reach * 0.6, 0, h - 0.03, 0.3 * pouring + 0.1, flame, 0.6 * pouring);
    }

    // ---------------------------------------------------------------- Aerie and its crystals

    /** Where a design's nest circles, its missiles' kind and its birds: the Aerie family's, drawn round its top. */
    record Nest(double top, String missile, String flock) {
    }

    private static final Color FROST_EGG = new Color(0xcfeefc);
    private static final Color RUBY_EGG = new Color(0xe24a62);
    private static final Color SHADE_EGG = new Color(0x86c4ac);

    /** What a design lays under each egg: its cradle at ({@code x}, {@code y}, {@code z}) for an egg {@code e} round, facing {@code a}. */
    interface Cradle {
        void lay(Works w, double x, double y, double z, double e, double a);
    }

    /** How many places the nest of {@code p} holds: three, five or seven as the tree widens it, {@code more} on top. */
    static int places(Pose p, int more) {
        return (p.has(Pick.NEST_SEVEN) ? 7 : p.has(Pick.NEST_FIVE) ? 5 : 3) + more;
    }

    /**
     * The nest: one egg per place, lying still in a horseshoe round the front of the tower's foot, {@code r} out at
     * height {@code z}, open behind where the tower stands so none hides behind it; each egg on the cradle its design
     * lays. Every egg is Frost but the second kinds' places: every third, or every second with Rich Brood, taking
     * {@code second} in turn (none, one, or the blend's two). The first place sends first: an empty place is a dark
     * hollow; a sending egg splits and its missile climbs out. While a Release waits every egg is haloed; Hatching
     * glows in a crack across each.
     */
    static void nest(Works w, Pose p, double r, double z, int places, List<Color> second, Cradle cradle) {
        double spread = Math.toRadians(places > 5 ? 236 : places > 3 ? 210 : 170);
        double spacing = r * spread / Math.max(1, places - 1);
        double e = Math.max(0.03, Math.min(0.056, spacing * 0.37));
        int oneIn = p.has(Pick.RICH_BROOD) ? 2 : 3;
        boolean ready = p.has(Pick.RELEASE_READY);
        for (int i = 0; i < places; i++) {
            double a = Math.PI / 2 + spread / 2 - spread * i / Math.max(1, places - 1);
            double x = r * Math.cos(a);
            double y = r * Math.sin(a);
            int made = i + 1;
            Color kind = second.isEmpty() || made % oneIn != 0 ? FROST_EGG : second.get((made / oneIn - 1) % second.size());
            cradle.lay(w, x, y, z, e, a);
            boolean spent = p.has(Pick.SPENT) && i < 2;
            if (spent) {
                w.lamp(x, y, z + 0.006, e * 0.9, new Color(0x0c1018));
                continue;
            }
            w.lamp(x + e * 0.15, y + e * 0.25, z + 0.004, e * 1.05, new Color(0x0e1014));
            if (p.has(Pick.SENDING) && i == 0) {
                // the egg split in two halves, its missile climbing out of it
                double tx = -Math.sin(a);
                double ty = Math.cos(a);
                for (int side = -1; side <= 1; side += 2) {
                    w.limb(x + side * tx * e * 0.55, y + side * ty * e * 0.55, z + e * 0.5, e * 0.7,
                            x + side * tx * e * 1.05, y + side * ty * e * 1.05, z + e * 1.1, e * 0.42, mix(kind, Color.BLACK, 0.1));
                }
                w.shard(x, y, z + e * 1.6, 0.16, 0.03, 0, 0, mix(kind, Color.WHITE, 0.3), 1);
                w.halo(x, y, z + e * 2.2, e * 3.2, kind, 0.7);
                continue;
            }
            Color shell = ready ? mix(kind, Color.WHITE, 0.35) : kind;
            w.limb(x, y, z + e * 0.6, e, x, y, z + e * 1.5, e * 0.64, shell);
            w.lamp(x - e * 0.34, y - e * 0.12, z + e * 1.55, e * 0.27, mix(shell, Color.WHITE, 0.8));
            if (p.has(Pick.HATCHING)) {
                double[] up = {0, 0.25, 1};
                double t = z + e * 1.62;
                w.mark(Color.WHITE, e * 0.42, up, x - e * 0.62, y + e * 0.05, t, x - e * 0.2, y - e * 0.25, t, x + e * 0.15,
                        y + e * 0.2, t, x + e * 0.6, y - e * 0.08, t);
                w.halo(x, y, z + e * 1.2, e * 2.2, Color.WHITE, 0.45);
            }
            if (ready) {
                w.halo(x, y, z + e * 1.1, e * 2.8, kind, 0.75);
            }
        }
    }

    /** The plain Aerie's cradle: crystal twigs laid round the hollow, crossed under each egg. */
    private static void twigs(Works w, double x, double y, double z, double e, double a) {
        double tx = -Math.sin(a);
        double ty = Math.cos(a);
        double nx = Math.cos(a);
        double ny = Math.sin(a);
        Color twig = mix(AERIE, new Color(0x10202c), 0.45);
        Color dark = mix(AERIE, new Color(0x10202c), 0.7);
        w.limb(x - tx * e * 1.6 - nx * e * 0.4, y - ty * e * 1.6 - ny * e * 0.4, z + 0.012, 0.013, x + tx * e * 1.6 + nx * e * 0.3,
                y + ty * e * 1.6 + ny * e * 0.3, z + 0.02, 0.01, twig);
        w.limb(x - tx * e * 1.5 + nx * e * 0.5, y - ty * e * 1.5 + ny * e * 0.5, z + 0.02, 0.011, x + tx * e * 1.5 - nx * e * 0.45,
                y + ty * e * 1.5 - ny * e * 0.45, z + 0.012, 0.012, dark);
    }

    /** How tall the plain Aerie's spire stands at {@code p}: the tallest thing on the board. */
    private static double spireHeight(Pose p) {
        return 0.95 + 0.38 * p.tall();
    }

    /** The plain Aerie's nest: frost darts at the spire's tip, terns over it. */
    static Nest aerieNest(Pose p) {
        return new Nest(footingTop(p.tier()) + 0.07 + spireHeight(p) + 0.06, "frost", "terns");
    }

    /**
     * A crystal spire of pale blue that narrows as it climbs, out of a dark socket, a light at its tip; from Tier II
     * small shards ring its foot, at Tier IV four great shards lean in on it as buttresses.
     */
    static Being aerie(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), AERIE);
        double k = p.thick();
        Color deep = mix(AERIE, new Color(0x10202c), 0.55);
        w.lamp(0, 0, z + 0.004, 0.19 * k, new Color(0x0b1a2c));
        nest(w, p, 0.27 * k, z, places(p, 0), List.of(), TowerConcepts::twigs);
        w.drum(0, 0, z, z + 0.07, 0.15 * k, 0.13 * k, deep, mix(deep, Color.WHITE, 0.12));
        z += 0.07;
        if (p.has(Pick.RELEASE_COUNT)) {
            // The freezes toward a Release: notches round the socket, lit one by one.
            int notches = 14;
            int lit = (int) (notches * 0.64);
            for (int i = 0; i < notches; i++) {
                double a = Math.toRadians(90 + 360.0 * i / notches);
                w.lamp(0.145 * k * Math.cos(a), 0.145 * k * Math.sin(a), z + 0.005, 0.02,
                        i < lit ? new Color(0xdff6ff) : new Color(0x1c2c3a));
            }
        }
        if (p.tier() >= 2) {
            int ring = p.tier() >= 3 ? 6 : 4;
            for (int i = 0; i < ring; i++) {
                double a = Math.toRadians(60 + 360.0 * i / ring);
                w.shard(0.17 * k * Math.cos(a), 0.17 * k * Math.sin(a), z - 0.03, (0.2 + 0.05 * (i % 2)) * k, 0.045 * k, 0.35, a,
                        mix(AERIE, Color.WHITE, 0.2), 1);
            }
        }
        if (p.great()) {
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(45 + 90 * i);
                w.shard(0.33 * Math.cos(a), 0.33 * Math.sin(a), z - 0.05, 0.62, 0.065, -0.28, a, mix(AERIE, deep, 0.25), 2);
            }
        }
        double h = spireHeight(p);
        double sway = 0.05 * p.recoil();
        double back = p.aim() + Math.PI;
        double tx = Math.cos(back) * sway * h;
        double ty = Math.sin(back) * sway * h;
        w.shard(0, 0, z, h, 0.11 * k, sway, back, AERIE);
        w.shard(tx * 0.62, ty * 0.62, z + h * 0.62, h * 0.4, 0.06 * k, sway, back, mix(AERIE, Color.WHITE, 0.45), 1);
        boolean flash = p.recoil() > 0.6 || p.has(Pick.RELEASE_READY);
        w.lamp(tx, ty, z + h + 0.02, (flash ? 0.07 : 0.04) * k, flash ? Color.WHITE : new Color(0xeaffff));
        w.halo(tx, ty, z + h + 0.02, (flash ? 0.4 : 0.26) * k, AERIE, p.glow() + 0.15 + (flash ? 0.4 : 0));
        return w.done(p.risen());
    }

    /** The height a footing of {@code tier} stands to. */
    private static double footingTop(int tier) {
        return switch (tier) {
            case 0 -> 0.005;
            case 1 -> 0.075;
            case 2 -> 0.145;
            default -> 0.18;
        };
    }

    // ---- Ruby: a geode broken open

    private static final Color RUBY_ROCK = new Color(0x3a2c34);
    private static final Color RUBY_EMBER = new Color(0xff7a5a);
    private static final Color RUBY_ROSE = new Color(0xffd0d8);
    private static final Color RUBY_CUP = new Color(0x3a0a16);

    private static double rubyHeight(Pose p) {
        return 0.74 + 0.28 * p.tall();
    }

    /** The Ruby's nest: its birds circle over its great crystal's tip. */
    static Nest rubyNest(Pose p) {
        return new Nest(footingTop(p.tier()) + 0.04 + rubyHeight(p) + 0.05, "ruby", "embers");
    }

    /**
     * A geode broken open, seen from above: a bowl of dark rock, its back broken into jagged pieces of shell, its cup
     * lined with small ruby crystals round an ember held deep inside; one great shard rises out of the cup, joined by a
     * second and a third as it grows. The eggs lie round the bowl's front in its broken rock.
     */
    static Being ruby(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), RUBY);
        double k = p.thick();
        rubyGeode(w, z, k, p, 3 + p.tall() * 2);
        nest(w, p, 0.3 * k, z, places(p, 0), List.of(RUBY_EGG), TowerConcepts::rubble);
        double h = rubyHeight(p);
        double floor = z + 0.035;
        if (p.tier() >= 2) {
            w.shard(-0.06 * k, -0.04, floor, h * 0.5, 0.06 * k, 0.32, Math.toRadians(205), mix(RUBY, new Color(0x3a0818), 0.25), 1);
        }
        if (p.tier() >= 3) {
            w.shard(0.06 * k, -0.05, floor, h * 0.42, 0.055 * k, 0.32, Math.toRadians(-25), mix(RUBY, RUBY_ROSE, 0.25), 1);
        }
        double lean = 0.07;
        double bearing = Math.toRadians(-70);
        w.shard(0, 0, floor, h, 0.1 * k, lean, bearing, RUBY);
        double tipX = Math.cos(bearing) * lean * h;
        double tipY = Math.sin(bearing) * lean * h;
        boolean ready = p.has(Pick.RELEASE_READY);
        w.lamp(tipX, tipY, floor + h - 0.02, (ready ? 0.06 : 0.032) * k, ready ? Color.WHITE : RUBY_ROSE);
        if (ready) {
            w.halo(tipX, tipY, floor + h - 0.02, 0.4 * k, RUBY_ROSE, 0.8);
        }
        w.halo(tipX, tipY, floor + h - 0.02, 0.2 * k, RUBY, p.glow());
        return w.done(p.risen());
    }

    /**
     * The geode's bowl from {@code z}: a ring of dark rock, broken jagged at the back, a dark cup inside lined with
     * {@code crystals} small ruby points that lean in, and the ember low in the middle, its light kept in the cup.
     */
    private static void rubyGeode(Works w, double z, double k, Pose p, int crystals) {
        double rim = 0.2 * k;
        int stones = 14;
        for (int i = 0; i < stones; i++) {
            double a0 = 2 * Math.PI * i / stones;
            double a1 = 2 * Math.PI * (i + 1) / stones;
            Color rock = mix(RUBY_ROCK, Color.WHITE, 0.05 * (i % 3));
            w.stoneLimb(rim * Math.cos(a0), rim * Math.sin(a0), z + 0.045, 0.044 * k, rim * Math.cos(a1), rim * Math.sin(a1),
                    z + 0.045, 0.044 * k, rock);
        }
        w.lamp(0, 0, z + 0.03, 0.16 * k, RUBY_CUP);
        w.lamp(0, 0.01, z + 0.032, 0.1 * k, mix(RUBY_EMBER, RUBY_CUP, 0.55));
        w.halo(0, 0.01, z + 0.04, 0.17 * k, RUBY_EMBER, 0.18 + 0.2 * p.glow());
        // the shell broken at the back: jagged pieces of rock standing up out of the rim
        double[] shell = {200, 236, 270, 304, 340};
        double[] tall = {0.13, 0.2, 0.16, 0.22, 0.12};
        for (int i = 0; i < shell.length; i++) {
            double a = Math.toRadians(shell[i]);
            w.shard(rim * Math.cos(a), rim * Math.sin(a), z + 0.05, tall[i] * (0.8 + 0.12 * p.tall()) * k, 0.05 * k, 0.22, a,
                    mix(RUBY_ROCK, Color.WHITE, 0.08 * (i % 2)), 1);
        }
        // small crystals lining the cup, leaning in
        for (int i = 0; i < crystals; i++) {
            double a = Math.toRadians(170 + 200.0 * i / Math.max(1, crystals - 1));
            Color tone = i % 2 == 0 ? mix(RUBY, RUBY_ROSE, 0.3) : RUBY;
            w.shard(0.13 * k * Math.cos(a), 0.13 * k * Math.sin(a), z + 0.035, 0.1 + 0.02 * (i % 3), 0.026 * k, -0.3, a, tone, 1);
        }
    }

    /** The geode's cradle: a nook of broken rock round each egg, a ruby point beside it. */
    private static void rubble(Works w, double x, double y, double z, double e, double a) {
        double tx = -Math.sin(a);
        double ty = Math.cos(a);
        w.stone(x + Math.cos(a) * e * 0.9, y + Math.sin(a) * e * 0.9, z + 0.02, e * 0.75, mix(RUBY_ROCK, Color.WHITE, 0.08));
        w.shard(x + tx * e * 1.25, y + ty * e * 1.25, z + 0.01, 0.07, 0.016, 0.3, a, mix(RUBY, RUBY_ROSE, 0.2), 1);
    }

    // ---- Shade: a dark tower

    private static final Color SHADE_DARK = new Color(0x2a2d38);
    private static final Color SHADE_DARKER = new Color(0x1a1c24);
    private static final Color SHADE_TOP = new Color(0x363a48);
    private static final Color SHADE_LIGHT = new Color(0xa6e8c8);

    private static double shadeHeight(Pose p) {
        return 0.86 + 0.32 * p.tall();
    }

    /** The Shade's nest: pale wisps between its horns, crows over it. */
    static Nest shadeNest(Pose p) {
        return new Nest(footingTop(p.tier()) + 0.1 + shadeHeight(p) + 0.18, "shade", "crows");
    }

    /**
     * A dark tower: four fins at its foot, a square shaft stepping in with spikes on its ledges, two horns at its top
     * with nothing between them. Its only light is pale green: slits down its face, the tips of its horns and spikes.
     */
    static Being shade(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), SHADE);
        double k = p.thick();
        shadeFins(w, z, k, p.great() ? 0.3 : 0.24);
        nest(w, p, 0.3 * k, z, places(p, 0), List.of(SHADE_EGG), TowerConcepts::cups);
        z += 0.1;
        double top = shadeShaft(w, z, k, shadeHeight(p), p.tier() >= 2, p);
        shadeHorns(w, top, k, p, SHADE_LIGHT);
        boolean ready = p.has(Pick.RELEASE_READY);
        w.lamp(0, 0.02, top + 0.005, (ready ? 0.06 : 0.035) * k, ready ? Color.WHITE : SHADE_LIGHT);
        if (ready) {
            w.halo(0, 0.02, top + 0.06, 0.42 * k, SHADE_LIGHT, 0.85);
        }
        w.halo(0, 0.02, top + 0.06, 0.24 * k, SHADE_LIGHT, p.glow());
        return w.done(p.risen());
    }

    /** The dark tower's cradle: a dark iron cup under each egg, rimmed in its pale green. */
    private static void cups(Works w, double x, double y, double z, double e, double a) {
        w.drum(x, y, z, z + 0.035, e * 1.05, e * 1.2, SHADE_DARKER, SHADE_DARK);
        w.lamp(x, y, z + 0.037, e * 1.22, mix(SHADE_DARK, SHADE_LIGHT, 0.25));
        w.lamp(x, y, z + 0.038, e * 1.05, SHADE_DARKER);
    }

    /** Four dark fins on the diagonals, leaning out of the tower's foot. */
    private static void shadeFins(Works w, double z, double k, double reach) {
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(45 + 90 * i);
            double c = Math.cos(a);
            double s = Math.sin(a);
            w.plate(c * reach * 0.55, s * reach * 0.55, z + 0.08, new double[] {c * reach * 0.5 * k, s * reach * 0.5 * k, 0},
                    new double[] {0, 0, 0.13}, 1.7, SHADE_DARK, SHADE_DARKER);
        }
    }

    /** The square shaft in three steps from {@code z}, {@code height} tall; spikes on its ledges. Returns its top. */
    private static double shadeShaft(Works w, double z, double k, double height, boolean spikes, Pose p) {
        double[] half = {0.12, 0.092, 0.068};
        double[] share = {0.46, 0.32, 0.22};
        for (int i = 0; i < 3; i++) {
            double z1 = z + height * share[i];
            double hw = half[i] * k;
            w.block(0, 0, z, z1, hw, mix(SHADE_DARK, Color.WHITE, 0.04 * i), SHADE_TOP);
            double[] normal = {0, 1, 0.1};
            w.mark(SHADE_LIGHT, 0.018 * k, normal, 0, hw + 0.002, z + (z1 - z) * 0.3, 0, hw + 0.002, z + (z1 - z) * 0.72);
            if (spikes && i < 2) {
                for (int c = 0; c < 4; c++) {
                    double a = Math.toRadians(45 + 90 * c);
                    double x = Math.signum(Math.cos(a)) * hw * 0.85;
                    double y = Math.signum(Math.sin(a)) * hw * 0.85;
                    w.limb(x, y, z1, 0.026 * k, x * 1.15, y * 1.15, z1 + 0.11, 0.004, SHADE_DARKER);
                }
            }
            z = z1;
        }
        return z;
    }

    /** Two horns rising from the shaft's top, curving out and up, lit at their tips. */
    private static void shadeHorns(Works w, double top, double k, Pose p, Color light) {
        double horn = (0.3 + 0.05 * p.tall()) * k;
        for (int s = -1; s <= 1; s += 2) {
            w.limb(s * 0.05 * k, 0, top - 0.01, 0.04 * k, s * 0.12 * k, 0, top + horn * 0.45, 0.028 * k, SHADE_DARK);
            w.limb(s * 0.12 * k, 0, top + horn * 0.45, 0.028 * k, s * 0.09 * k, 0, top + horn, 0.004, SHADE_DARK);
            w.lamp(s * 0.09 * k, 0, top + horn + 0.012, 0.016 * k, light);
            w.halo(s * 0.09 * k, 0, top + horn + 0.012, 0.08, light, 0.5);
        }
    }

    // ---- White and the blend: looks of Tier IV nodes

    private static final Color MARBLE = new Color(0xe6eaf2);
    private static final Color WHITE_ROOF = new Color(0x8fa9d6);
    private static final Color WHITE_LIGHT = new Color(0xfff4d6);

    /** The White tower's nest: frost darts round its roof's needle, eagles over it. */
    static Nest whiteNest(Pose p) {
        return new Nest(footingTop(p.tier()) + 0.08 + 1.3 + 0.04 + 0.24 + 0.5, "frost", "eagles");
    }

    /**
     * The White tower: a slender marble shaft over a ring of small pointed turrets, a balcony banded in gold, a lit
     * lantern room under a tall silver-blue roof drawn to a gold needle with a pennant. Pure and plain: no crystal, no
     * spikes, one warm light under its roof.
     */
    static Being white(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), MARBLE);
        double k = p.thick();
        Color shadow = mix(MARBLE, new Color(0x5a6480), 0.35);
        w.drum(0, 0, z, z + 0.08, 0.27 * k, 0.25 * k, shadow, MARBLE);
        nest(w, p, 0.335 * k, z, places(p, 4), List.of(), (u, x, y, h, e, a) -> {
            u.drum(x, y, h, h + 0.03, e * 1.05, e * 1.2, shadow, GOLD);
            u.lamp(x, y, h + 0.032, e * 1.02, mix(MARBLE, shadow, 0.5));
        });
        z += 0.08;
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(30 + 60 * i);
            double x = 0.205 * k * Math.cos(a);
            double y = 0.205 * k * Math.sin(a);
            w.limb(x, y, z, 0.036, x, y, z + 0.34, 0.032, MARBLE);
            w.limb(x, y, z + 0.33, 0.044, x, y, z + 0.52, 0.003, WHITE_ROOF);
        }
        w.limb(0, 0, z, 0.085 * k, 0, 0, z + 1.3, 0.07 * k, MARBLE);
        double[] normal = {0, 1, 0.1};
        for (int i = 0; i < 3; i++) {
            double v = z + 0.42 + 0.26 * i;
            w.mark(new Color(0x4a5a80), 0.02, normal, 0, 0.08 * k, v, 0, 0.08 * k, v + 0.1);
        }
        z += 1.3;
        w.limb(0, 0, z, 0.115 * k, 0, 0, z + 0.03, 0.115 * k, MARBLE);
        w.limb(0, 0, z + 0.026, 0.117 * k, 0, 0, z + 0.04, 0.117 * k, GOLD);
        z += 0.04;
        w.limb(0, 0, z, 0.058 * k, 0, 0, z + 0.24, 0.056 * k, MARBLE);
        w.flow(0, 0.056 * k, z + 0.05, 0.026, 0, 0.056 * k, z + 0.18, 0.026, WHITE_LIGHT);
        w.halo(0, 0.056 * k, z + 0.12, 0.2, WHITE_LIGHT, p.glow() + 0.15);
        z += 0.24;
        w.limb(0, 0, z - 0.02, 0.085 * k, 0, 0, z + 0.5, 0.005, WHITE_ROOF);
        w.limb(0, 0, z + 0.46, 0.011, 0, 0, z + 0.66, 0.005, GOLD);
        w.plate(0.055, 0, z + 0.62, new double[] {0.05, 0, 0}, new double[] {0, 0, 0.022}, 1.6, GOLD, mix(GOLD, Color.BLACK, 0.3));
        return w.done(p.risen());
    }

    /** The blend's nest: its birds circle over its horns. */
    static Nest bloodstoneNest(Pose p) {
        return new Nest(footingTop(p.tier()) + 0.04 + shadeHeight(p) + 0.18, "ruby", "crows");
    }

    /**
     * The Ruby and the Shade grown into one work: the Shade's dark tower grows out of the Ruby's broken geode, its
     * stepped shaft rising from the cup with the ember's light at its root, and between its horns, where the Shade
     * holds nothing, the Ruby's heart, a small shard glowing rose. Green slits on the shaft, rose light at the top:
     * both lights. No fins, no spikes, no great shards round it: the geode is its foot. Its nest holds both kinds.
     */
    static Being bloodstone(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), mix(RUBY, SHADE, 0.5));
        double k = p.thick();
        rubyGeode(w, z, k * 1.05, p, 4);
        nest(w, p, 0.32 * k, z, places(p, 0), List.of(RUBY_EGG, SHADE_EGG), TowerConcepts::rubble);
        double top = shadeShaft(w, z + 0.035, k * 0.9, shadeHeight(p), false, p);
        shadeHorns(w, top, k, p, RUBY_ROSE);
        w.shard(0, 0.01, top - 0.02, 0.24 * k, 0.05 * k, 0, 0, RUBY, 1);
        boolean ready = p.has(Pick.RELEASE_READY);
        w.lamp(0, 0.01, top + 0.22 * k, (ready ? 0.055 : 0.03) * k, ready ? Color.WHITE : RUBY_ROSE);
        w.halo(0, 0.01, top + 0.14, (ready ? 0.42 : 0.26) * k, RUBY, p.glow() + (ready ? 0.5 : 0.1));
        return w.done(p.risen());
    }

    // ---------------------------------------------------------------- Obelisk

    /** A leaning menhir with a lit rune on its face, small stones afloat round it. */
    static Being obelisk(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), OBELISK);
        double k = p.thick();
        double tall = 0.56 + 0.1 * p.tall();
        double r = (0.155 + 0.008 * p.tall()) * k;
        double shake = p.recoil() * 0.014 * Math.sin(p.seconds() * 60);
        if (p.great()) {
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(20 + 90 * i);
                w.stoneLimb(0.31 * Math.cos(a), 0.31 * Math.sin(a), z + 0.02, 0.075, 0.3 * Math.cos(a), 0.3 * Math.sin(a), z + 0.24,
                        0.055, mix(OBELISK, Color.BLACK, 0.12));
            }
        }
        w.stoneLimb(shake, 0, z + 0.05, r, 0.03 + shake, -0.01, z + tall, r * 0.74, OBELISK);
        Color rune = p.has(Pick.CHARGED) ? Color.WHITE : new Color(0xece6ff);
        double face = r * 0.9;
        double mid = z + tall * 0.55;
        double[] normal = {0, 1, 0.25};
        double stroke = (p.has(Pick.CHARGED) ? 0.042 : 0.03) * k;
        if (p.has(Pick.BURDEN)) {
            // A bar over a chevron: a weight laid on.
            w.mark(rune, stroke, normal, -0.075 * k, face, mid + 0.12, 0.095 * k, face, mid + 0.12);
            w.mark(rune, stroke, normal, -0.07 * k, face, mid + 0.04, 0.012, face, mid - 0.08, 0.09 * k, face, mid + 0.04);
        } else if (p.has(Pick.GRAVITY)) {
            // A spiral drawn inward.
            double[] path = new double[3 * 15];
            for (int i = 0; i < 15; i++) {
                double a = i * 0.62;
                double out = (0.095 - 0.0055 * i) * k;
                path[3 * i] = 0.012 + out * Math.cos(a);
                path[3 * i + 1] = face;
                path[3 * i + 2] = mid + 0.03 + out * 1.3 * Math.sin(a);
            }
            w.mark(rune, stroke * 0.85, normal, path);
        } else if (p.has(Pick.UMBRA)) {
            // An eclipsed disc: a ring of light round a dark one.
            double[] ring = new double[3 * 13];
            for (int i = 0; i < 13; i++) {
                double a = 2 * Math.PI * i / 12;
                ring[3 * i] = 0.012 + 0.085 * k * Math.cos(a);
                ring[3 * i + 1] = face;
                ring[3 * i + 2] = mid + 0.03 + 0.11 * k * Math.sin(a);
            }
            w.mark(rune, stroke, normal, ring);
            w.mark(new Color(0x2a2440), stroke * 2.6, normal, 0.03, face, mid + 0.05, 0.031, face, mid + 0.051);
        } else {
            w.mark(rune, stroke, normal, 0.012, face, mid + 0.14, 0.012, face, mid - 0.1);
            w.mark(rune, stroke, normal, -0.065 * k, face, mid + 0.05, 0.012, face, mid + 0.12, 0.09 * k, face, mid + 0.05);
        }
        if (p.tier() >= 2) {
            w.mark(rune, stroke, normal, -0.055 * k, face, mid - 0.17, 0.08 * k, face, mid - 0.17);
        }
        if (p.great()) {
            w.mark(rune, stroke, normal, -0.055 * k, face, mid - 0.25, 0.012, face, mid - 0.3, 0.08 * k, face, mid - 0.25);
        }
        w.halo(0.012, face, mid, (0.26 + 0.3 * p.recoil() + (p.has(Pick.CHARGED) ? 0.12 : 0)) * k, new Color(0xb9a8ff),
                p.glow() + 0.12 + 0.5 * p.recoil() + (p.has(Pick.CHARGED) ? 0.45 : 0));
        int floating = p.great() ? 5 : 1 + p.tall();
        for (int i = 0; i < floating; i++) {
            double a = p.seconds() * 0.6 + 2 * Math.PI * i / floating + 0.5;
            double bob = 0.03 * Math.sin(p.seconds() * 1.4 + i * 1.7);
            double ring = p.great() ? 0.38 : 0.3;
            w.stone(ring * Math.cos(a), ring * 0.8 * Math.sin(a), z + 0.36 + 0.1 * (i % 2) + bob, (0.05 + 0.008 * (i % 3)) * k,
                    mix(OBELISK, Color.WHITE, 0.14));
        }
        return w.done(p.risen());
    }

    // ---------------------------------------------------------------- Beacon

    /**
     * A small lighthouse: a stone tower tapering up from its door, a dark gallery floor round its top, a lantern room
     * of warm light behind dark mullions, a bronze cone of a roof. With the Prism, a clear crystal stands on the roof
     * with a mote turning in it for each tower type the light carries, and a bead on the footing lights in each one's
     * colour.
     */
    static Being beacon(Pose p) {
        Works w = new Works();
        double z = footing(w, p.tier(), BEACON);
        double k = p.thick();
        double tall = 0.62 + 0.13 * p.tall();
        Color stone = mix(new Color(0xc8c0ac), BEACON, 0.25);
        Color bronze = new Color(0x5a4030);
        Color warm = p.has(Pick.DAYLIGHT) ? new Color(0xffffff) : new Color(0xfff0c0);
        if (p.has(Pick.PRISM)) {
            Color[] types = {SNIPER, BURST, MORTAR, SCORCHER, AERIE, OBELISK};
            for (int i = 0; i < types.length; i++) {
                double a = Math.toRadians(30 + 60 * i);
                double out = p.great() ? 0.31 : 0.26;
                boolean carried = p.lit().contains(types[i]);
                w.lamp(out * Math.cos(a), out * Math.sin(a), z + 0.02, 0.036, carried ? mix(types[i], Color.WHITE, 0.25)
                        : new Color(0x3a3c46));
                if (carried) {
                    w.halo(out * Math.cos(a), out * Math.sin(a), z + 0.02, 0.12, types[i], 0.55);
                }
            }
        }
        w.limb(0, 0, z, 0.125 * k, 0, 0, z + tall, 0.072 * k, stone);
        w.limb(0, 0, z + tall * 0.3, 0.105 * k, 0, 0, z + tall * 0.3 + 0.05, 0.1 * k, mix(stone, new Color(0xb04030), 0.55));
        w.limb(0, 0, z + tall * 0.62, 0.09 * k, 0, 0, z + tall * 0.62 + 0.05, 0.086 * k, mix(stone, new Color(0xb04030), 0.55));
        double[] normal = {0, 1, 0.15};
        w.mark(bronze, 0.045 * k, normal, 0, 0.122 * k, z + 0.02, 0, 0.12 * k, z + 0.1);
        w.mark(mix(bronze, Color.BLACK, 0.2), 0.026, normal, 0, 0.088 * k, z + tall * 0.8, 0, 0.085 * k, z + tall * 0.8 + 0.05);
        double gallery = z + tall;
        w.drum(0, 0, gallery, gallery + 0.025, 0.125 * k, 0.125 * k, bronze, mix(bronze, Color.WHITE, 0.12));
        if (p.tier() >= 2) {
            w.limb(0, 0, gallery + 0.02, 0.127 * k, 0, 0, gallery + 0.032, 0.127 * k, p.trim());
        }
        double room = 0.058 * k;
        double roomTop = gallery + 0.025 + 0.17;
        w.flow(0, 0, gallery + 0.03, room, 0, 0, roomTop, room, warm);
        for (int i = -1; i <= 1; i += 2) {
            w.limb(i * room * 0.55, room * 0.84, gallery + 0.03, 0.008, i * room * 0.55, room * 0.84, roomTop, 0.008, bronze);
        }
        w.halo(0, 0, gallery + 0.1, (0.3 + 0.03 * p.tall() + 0.6 * p.recoil()) * k,
                p.has(Pick.DAYLIGHT) ? new Color(0xf4f8ff) : new Color(0xffe2a0),
                p.glow() * 0.6 + 0.1 + 0.4 * p.recoil());
        Color beam = p.has(Pick.SEARCHLIGHT) ? new Color(0xe8f0ff) : p.has(Pick.LAST_LIGHT) ? new Color(0xff8a5a)
                : p.has(Pick.RINGLEADER) ? new Color(0xffd040) : null;
        if (beam != null) {
            // A Spotlight pick: the lantern's own light swings to the enemy it holds and falls on it as a beam in the
            // pick's colour: white for the strongest, ember for the one about to leak, gold for the leader. The pane
            // it shines through burns in that colour; nothing is added to the tower but a gold finial for the leader.
            double at = gallery + 0.1;
            w.turned(p.aim(), lamp -> {
                lamp.lamp(room * 0.95, 0, at, room * 0.7, mix(beam, Color.WHITE, 0.45));
                lamp.halo(room, 0, at, 0.14 * k, beam, 0.85);
                // a cone of light widening from the pane to a pool on the ground, soft all along: never a solid bar
                int steps = 12;
                double reach = 0.78;
                for (int i = 1; i <= steps; i++) {
                    double t = i / (double) steps;
                    lamp.halo(room + reach * t, 0, at + (z + 0.04 - at) * t, (0.05 + 0.17 * t) * k, beam, 0.5 - 0.012 * i);
                }
                lamp.halo(room + reach, 0, z + 0.03, 0.3 * k, beam, 0.55);
                lamp.halo(room + reach, 0, z + 0.03, 0.12 * k, mix(beam, Color.WHITE, 0.5), 0.6);
            });
        }
        if (!p.lit().isEmpty() && !p.has(Pick.PRISM)) {
            // Kinship, as today's panes: the lantern's glass tinted in the colours of the tower types it lights.
            for (int i = 0; i < p.lit().size(); i++) {
                double a = Math.toRadians(200 + 140.0 * (i + 0.5) / p.lit().size());
                w.lamp(room * 1.02 * Math.cos(a), -room * 1.02 * Math.sin(a), gallery + 0.11, room * 0.36,
                        mix(p.lit().get(i), Color.WHITE, 0.2));
            }
        }
        if (p.has(Pick.DAYLIGHT)) {
            // Daylight: the lantern burns white and floods the ground round it.
            w.lamp(0, 0, gallery + 0.1, room * 0.8, Color.WHITE);
            w.halo(0, 0, gallery + 0.1, 0.6 * k, new Color(0xf4f8ff), 0.75);
        }
        if (p.has(Pick.RINGLEADER)) {
            w.ball(0, 0, roomTop + 0.17, 0.032 * k, GOLD);
        }
        w.limb(0, 0, roomTop - 0.01, 0.085 * k, 0, 0, roomTop + 0.16, 0.006, bronze);
        double crown = roomTop + 0.16;
        if (p.has(Pick.PRISM)) {
            Color clear = new Color(0xf2f6ff);
            w.shard(0, 0, crown - 0.02, 0.24, 0.07 * k, 0, 0, mix(clear, AERIE, 0.15));
            for (int i = 0; i < p.lit().size(); i++) {
                double a = p.seconds() * 0.7 + 2 * Math.PI * i / p.lit().size();
                w.lamp(0.05 * k * Math.cos(a), 0.035 * k * Math.sin(a) + 0.03, crown + 0.08 + 0.03 * Math.sin(a * 2), 0.02,
                        mix(p.lit().get(i), Color.WHITE, 0.3));
            }
            w.halo(0, 0, crown + 0.1, 0.26 * k, Color.WHITE, 0.25 + 0.3 * p.glow());
        } else {
            w.ball(0, 0, crown + 0.01, 0.026 * k, p.trim());
        }
        if (p.great()) {
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(45 + 90 * i);
                double x = 0.36 * Math.cos(a);
                double y = 0.36 * Math.sin(a);
                w.limb(x, y, z - 0.08, 0.035, x, y, z + 0.08, 0.03, mix(stone, Color.BLACK, 0.25));
                w.lamp(x, y, z + 0.12, 0.04, warm);
                w.halo(x, y, z + 0.12, 0.14, new Color(0xffe2a0), 0.5);
            }
        }
        return w.done(p.risen());
    }
}
