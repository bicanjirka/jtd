package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.LoadedShell;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Mortar's work: a steep barrel of dark iron, brass only in its bands, on a hip in its tan and three braced legs,
 * the rack of every kind of shell it loads at its feet (with Quick Load, a hopper of shells on a post instead), and the
 * pump rod and gauge on its hip. The legs, hip, pump and rack are its body, kept in a few steps of its squat and of the
 * rod as it cocks ({@link MortarPump}); the barrel is a head of {@link #FACINGS} turns, slid down its length as the
 * body squats. What is in its bore (the loaded kind's top, a volley's band of noses, a Nuke's glow) lies over the
 * barrel as marks; its lamp is the glow in the bore.
 */
final class MortarWorks implements WorkDesign {

    /** The barrel turns in this many steps. */
    static final int FACINGS = 32;
    /** It stands on this many legs. */
    static final int FEET = 3;
    /** The radius, in cells, of a shell on its rack: the size of every shell it shows round the tower. */
    static final double RACK_SHELL = 0.05;
    /** Where Quick Load's hopper stands in plan, how high its lip is over the hip, and how far its shells stand out. */
    private static final double HOPPER_X = -0.31;
    private static final double HOPPER_Y = 0.16;
    private static final double HOPPER_TOP = 0.34;
    private static final double HOPPER_SHELL = 0.14;

    private static final Color MORTAR = TowerLooks.color(TowerLook.MORTAR);
    private static final Color IRON = new Color(0x667084);
    private static final Color IRON_DARK = new Color(0x343944);
    private static final Color WOOD = new Color(0xb5845a);
    private static final Color WOOD_DARK = new Color(0x7a543c);
    /** The barrel is cast dark iron so it parts by value from warm floors as from grey ones. */
    private static final Color BARREL = new Color(0x3c414e);
    private static final Color MUZZLE = BeingPainter.mix(BARREL, Color.WHITE, 0.14);
    private static final Color BORE = new Color(0x15161a);
    private static final Color BORE_GLOW = new Color(0xff9a50);
    private static final Color GAUGE = new Color(0xe9e2cc);
    private static final Color NEEDLE = new Color(0x2a2620);
    private static final Color NEEDLE_COCKED = new Color(0xd0402a);
    private static final Color HOPPER = BeingPainter.mix(WorkFooting.BRASS, IRON_DARK, 0.5);
    private static final Color HOPPER_INSIDE = BeingPainter.mix(WorkFooting.BRASS, IRON_DARK, 0.78);
    private static final Color HOPPER_LIP = BeingPainter.mix(WorkFooting.BRASS, Color.WHITE, 0.3);
    private static final Color SHELL_NORMAL = new Color(0x8a90a0);
    private static final Color SHELL_HEAVY = new Color(0xf2d28a);
    private static final Color SHELL_NUKE = new Color(0xc8f04a);
    private static final Color SHELL_NAPALM = new Color(0xff7a2a);
    private static final Color SHELL_TAR = new Color(0x6a5a80);
    private static final Color SHELL_CRYO = new Color(0xaae6ff);
    private static final Color SHELL_FLARE = new Color(0xfff2a8);
    private static final Color NAPALM_SPOT = new Color(0xffd34d);
    private static final Color NUKE_TOP = new Color(0xe8e8dc);
    private static final Color NUKE_SIGN = new Color(0x2a2a20);
    /** A shell top's drawing, as shares of its radius: a Heavy's larger top, its band's and the signs' strokes. */
    private static final double HEAVY_TOP = 1.2;
    private static final double TOP_STROKE = 0.26;
    private static final double STAR = 0.75;
    private static final double FLARE_STAR = 1.3;
    private static final double FLARE_GLOW = 2.2;
    private static final double FLARE_GLOW_ALPHA = 0.7;
    /** A loaded Nuke's glow in the bore: its colour carries how strong it burns, as its alpha. */
    private static final Color NUKE_GLOW = new Color(0xc8, 0xf0, 0x4a, 210);
    private static final double NUKE_REACH = 0.24;
    private static final double BORE_REACH = 0.16;

    /** How far a full squat lowers the hip, and how far a shot slides the barrel down its own length, in cells. */
    private static final double HIP_DROP = 0.14;
    private static final double KICK = 0.1;
    /** A full squat spreads the feet this much further out, in cells. */
    private static final double SPREAD = 0.04;
    /** The needle's sweep from slack to cocked, in degrees, and how far cocked it turns red. */
    private static final double NEEDLE_FROM = -210;
    private static final double NEEDLE_SWEEP = 240;
    private static final double NEEDLE_RED = 0.85;
    /** A volley is shown in the bore once this many of its shells are in, of how many it holds. */
    private static final int VOLLEY_SHELLS = 3;

    private final Map<MarkKey, WorkMark> marks = new ConcurrentHashMap<>();

    /** Which mark lies in the bore: a loaded kind's top, a volley's band of noses, a Nuke's glow. */
    private enum MarkKind {
        SHELL,
        VOLLEY,
        NUKE
    }

    /** A mark as it is kept: its kind, the barrel it lies in, and its variant (the shell kind). */
    private record MarkKey(MarkKind kind, int tier, boolean longBarrel, int variant) {
    }

    /** The Mortar's line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.MORTAR, new MortarWorks());
    }

    /**
     * The Strider's measures at a tier, in cells: the footing's top, how thick Tier IV makes its masses, how much the tier
     * grows it, where its hip stands, and its barrel at rest: how wide, how far out and up it reaches, where it starts.
     */
    private record Strider(double z, double k, double grown, double hip, double wide, double reach, double rise,
                           double baseZ) {

        static Strider of(int tier, boolean longBarrel) {
            int tall = Math.min(tier, WorkPose.TIERS - 2);
            double z = WorkFooting.top(tier);
            double k = tier == WorkPose.TIERS - 1 ? 1.26 : 1;
            double grown = 1 + 0.06 * tall;
            double hip = z + 0.22 * grown;
            double rise = (0.4 + (longBarrel ? 0.12 : 0)) * grown;
            return new Strider(z, k, grown, hip, 0.13 * grown * k, 0.1 * grown, rise, hip + 0.05);
        }

        static Strider of(WorkPose pose) {
            return of(pose.tier(), pose.has(TowerCue.LONG_BARREL));
        }

        double mouthX() {
            return this.reach;
        }

        double mouthZ() {
            return this.baseZ + this.rise;
        }

        /** How far out a foot stands, {@code squat} of the way down. */
        double feet(boolean great, double squat) {
            return 0.27 * this.grown * (great ? 1.12 : 1) + SPREAD * squat;
        }

        /** How far a shot that has thrown it back all the way slides the barrel in plan, and down. */
        double slideBack() {
            return KICK * this.reach / Math.hypot(this.reach, this.rise);
        }

        double slideDown() {
            return KICK * this.rise / Math.hypot(this.reach, this.rise);
        }
    }

    @Override
    public Work built(WorkPose pose) {
        Strider s = Strider.of(pose);
        Work work = Work.of(body(pose, s), anchors(s), WorkFooting.footprint(pose.tier()))
                .withHead(head(pose, s), FACINGS)
                .withLamps(List.of(Lamp.glow(s.mouthX(), 0, s.mouthZ() + 0.02, BORE_REACH, BORE_GLOW).carried()));
        return pose.has(TowerCue.QUICK_LOAD) ? work.withFront(hopper(pose, s)) : work;
    }

    @Override
    public int stepOf(TowerPose pose) {
        return MortarPump.of(pose).step();
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        Strider s = Strider.of(pose);
        List<WorkMark> on = new ArrayList<>(1);
        Lamp bore = work.lamps().getFirst();
        List<Lamp> lamps;
        if (live.has(TowerCue.NUKE_LOADED)) {
            on.add(this.mark(MarkKind.NUKE, pose, 0));
            lamps = List.of(bore.lit(NUKE_GLOW, NUKE_REACH * s.k()).withFlame(Lamp.Flame.STEADY));
        } else {
            lamps = work.lamps();
            boolean volley = live.has(TowerCue.VOLLEY);
            int in = loadedCount(live, volley);
            if (in > 0) {
                on.add(volley ? this.mark(MarkKind.VOLLEY, pose, 0)
                        : this.mark(MarkKind.SHELL, pose, showing(live, in).ordinal()));
            }
        }
        double sink = HIP_DROP * MortarPump.of(live).squat() + s.slideDown() * live.recoil();
        return WorkDress.of(on, lamps).withSink(sink);
    }

    /** How many shells are in the bore as {@code pose} reloads: a single load's late in the reload, a volley's one by one. */
    private static int loadedCount(TowerPose pose, boolean volley) {
        if (volley) {
            return Math.min(VOLLEY_SHELLS, (int) Math.floor(pose.reload() * (VOLLEY_SHELLS + 1)));
        }
        return pose.reload() >= MortarPump.LOADED_AT ? 1 : 0;
    }

    /** The kind whose top shows in the bore: the shell dropped in last; a volley loads its front shell last. */
    private static LoadedShell showing(TowerPose pose, int in) {
        List<LoadedShell> load = pose.load();
        return load.isEmpty() ? LoadedShell.NORMAL : load.get(Math.max(0, load.size() - in));
    }

    private WorkMark mark(MarkKind kind, WorkPose pose, int variant) {
        MarkKey key = new MarkKey(kind, pose.tier(), pose.has(TowerCue.LONG_BARREL), variant);
        WorkMark kept = this.marks.get(key);
        if (kept != null) {
            return kept;
        }
        WorkMark built = built(key);
        WorkMark raced = this.marks.putIfAbsent(key, built);
        return raced != null ? raced : built;
    }

    private static WorkMark built(MarkKey key) {
        Strider s = Strider.of(key.tier(), key.longBarrel());
        BeingSketch m = new BeingSketch();
        double x = s.mouthX() + 0.006;
        double z = s.mouthZ() + 0.016;
        switch (key.kind()) {
            case SHELL -> shellTop(m, LoadedShell.values()[key.variant()], x, z, s.wide() * 0.34);
            case VOLLEY -> m.flow(x, -s.wide() * 0.36, z + 0.004, s.wide() * 0.25, x, s.wide() * 0.36, z + 0.004,
                    s.wide() * 0.25, BeingPainter.mix(WorkFooting.trim(key.tier()), Color.WHITE, 0.3));
            case NUKE -> m.lamp(x, 0, z - 0.002, s.wide() * 0.62, BeingPainter.mix(SHELL_NUKE, BORE, 0.35));
        }
        return WorkMark.over(m.shadow(WorkFooting.UNSHADOWED).done());
    }

    /**
     * The top of a shell of {@code kind} in the bore, {@code r} round at {@code x, z}, in that kind's own drawing: a
     * Heavy's gold band, a Cryo's white star, a Flare's pale star in its glow, a Nuke's dark sign, else a light spot.
     */
    private static void shellTop(BeingSketch m, LoadedShell kind, double x, double z, double r) {
        Color colour = shellColour(kind);
        double[] up = {0, 0, 1};
        switch (kind) {
            case HEAVY -> {
                m.lamp(x, 0, z, r * HEAVY_TOP, SHELL_NORMAL);
                m.mark(BeingPainter.mix(colour, Color.WHITE, 0.4), r * TOP_STROKE * 2, up, x, -r * HEAVY_TOP * 0.9, z + 0.004, x, r * HEAVY_TOP * 0.9,
                        z + 0.004);
            }
            case CRYO -> {
                m.lamp(x, 0, z, r, colour);
                star(m, x, z + 0.004, r * STAR, 0, Color.WHITE);
            }
            case FLARE -> {
                m.halo(x, 0, z, r * FLARE_GLOW, colour, FLARE_GLOW_ALPHA);
                m.lamp(x, 0, z, r * 0.6, colour);
                star(m, x, z + 0.004, r * STAR * FLARE_STAR, Math.PI / 4, BeingPainter.mix(colour, Color.WHITE, 0.6));
            }
            case NUKE -> {
                m.lamp(x, 0, z, r, NUKE_TOP);
                double[] sign = new double[3 * 4];
                for (int i = 0; i <= 3; i++) {
                    double a = -Math.PI / 2 + 2 * Math.PI * i / 3;
                    sign[3 * i] = x + r * 0.55 * Math.cos(a);
                    sign[3 * i + 1] = r * 0.55 * Math.sin(a);
                    sign[3 * i + 2] = z + 0.004;
                }
                m.mark(NUKE_SIGN, r * TOP_STROKE * 0.6, up, sign);
            }
            case NORMAL, NAPALM, TAR -> {
                m.lamp(x, 0, z, r, colour);
                m.lamp(x - r * 0.3, -r * 0.3, z + 0.004, r * 0.32, spotOf(kind));
            }
        }
    }

    /** A four-point star of two crossed strokes, {@code reach} out, turned {@code turn}. */
    private static void star(BeingSketch m, double x, double z, double reach, double turn, Color colour) {
        double[] up = {0, 0, 1};
        for (int i = 0; i < 2; i++) {
            double a = turn + Math.PI / 2 * i;
            m.mark(colour, reach * 0.35, up, x - reach * Math.cos(a), -reach * Math.sin(a), z, x + reach * Math.cos(a),
                    reach * Math.sin(a), z);
        }
    }

    /** The light spot on a plain top: a Napalm's yellow, a Tar's pale lilac, a Normal's pale grey. */
    private static Color spotOf(LoadedShell kind) {
        return kind == LoadedShell.NAPALM ? NAPALM_SPOT : BeingPainter.mix(shellColour(kind), Color.WHITE, 0.6);
    }

    /** The colour a shell of {@code kind} is known by: on its rack, in the bore. */
    static Color shellColour(LoadedShell kind) {
        return switch (kind) {
            case NORMAL -> SHELL_NORMAL;
            case HEAVY -> SHELL_HEAVY;
            case NUKE -> SHELL_NUKE;
            case NAPALM -> SHELL_NAPALM;
            case TAR -> SHELL_TAR;
            case CRYO -> SHELL_CRYO;
            case FLARE -> SHELL_FLARE;
        };
    }

    /**
     * The legs, the hip and the pump on the footing, squatting and cocked as {@code pose}'s step keeps them, and the rack
     * at its feet unless a hopper feeds it.
     */
    private static Being body(WorkPose pose, Strider s) {
        BeingSketch b = new BeingSketch();
        WorkFooting.lay(b, pose.tier(), MORTAR, MORTAR);
        double squat = MortarPump.squatOf(pose.step());
        double hip = s.hip() - HIP_DROP * squat;
        double z = s.z();
        double k = s.k();
        double out = s.feet(pose.great(), squat);
        for (int i = 0; i < FEET; i++) {
            double a = bearing(i);
            b.limb(out * Math.cos(a), out * Math.sin(a), z + 0.04, 0.05 * k, 0.1 * Math.cos(a), 0.1 * Math.sin(a), hip,
                    0.062 * k, IRON);
            b.ball(out * Math.cos(a), out * Math.sin(a), z + 0.045, 0.065 * k, IRON_DARK);
        }
        b.ball(0, 0, hip + 0.02, 0.19 * s.grown() * k, MORTAR);
        pump(b, s, hip, MortarPump.cockedOf(pose.step()));
        if (!pose.has(TowerCue.QUICK_LOAD)) {
            rack(b, pose, s);
        }
        return b.shadow(WorkFooting.UNSHADOWED).done();
    }

    /** The pump on the hip: a rod pushed down as it cocks, and a gauge whose needle swings red once it is cocked. */
    private static void pump(BeingSketch b, Strider s, double hip, double cocked) {
        BeingPoint rod = rodAt(hip, cocked);
        double k = s.k();
        b.limb(rod.x(), rod.y(), s.z() + 0.03, 0.04 * k, rod.x(), rod.y(), hip + 0.02, 0.036 * k, WorkFooting.BRASS);
        b.limb(rod.x(), rod.y(), hip, 0.012, rod.x(), rod.y(), rod.z(), 0.012, IRON);
        b.limb(rod.x() - 0.05, rod.y(), rod.z(), 0.016, rod.x() + 0.05, rod.y(), rod.z(), 0.016, WOOD_DARK);
        // The gauge sits on the hip's near face, where no aim of the barrel hides it for long.
        double gx = 0.07 * s.grown();
        double gy = 0.17 * s.grown();
        double gz = hip + 0.04;
        b.lamp(gx, gy, gz, 0.042, GAUGE);
        double needle = Math.toRadians(NEEDLE_FROM + NEEDLE_SWEEP * cocked);
        b.mark(cocked > NEEDLE_RED ? NEEDLE_COCKED : NEEDLE, 0.012, new double[] {0, 1, 0.3}, gx, gy + 0.03, gz,
                gx + 0.03 * Math.cos(needle), gy + 0.03, gz + 0.03 * Math.sin(needle));
    }

    /** The top of the pump's rod, {@code cocked} of the way down, on a hip at {@code hip}. */
    private static BeingPoint rodAt(double hip, double cocked) {
        return new BeingPoint(0.22, -0.05, hip + 0.06 + 0.12 * (1 - cocked));
    }

    /** One shell of each kind it can load, in that kind's colour, on a tray at its feet; at Tier IV a gold one too. */
    private static void rack(BeingSketch b, WorkPose pose, Strider s) {
        List<Color> kinds = new ArrayList<>(rackOf(pose.stock()).stream().map(MortarWorks::shellColour).toList());
        if (pose.great()) {
            kinds.add(WorkFooting.GOLD);
        }
        double span = rackSpan(kinds.size());
        b.limb(-0.08 - span / 2, 0.27, s.z() + 0.03, 0.035, span / 2, 0.27, s.z() + 0.03, 0.035, WOOD);
        for (int i = 0; i < kinds.size(); i++) {
            Color kind = kinds.get(i);
            BeingPoint at = rackPlace(s, i, kinds.size());
            b.ball(at.x(), at.y(), at.z(), RACK_SHELL, kind);
            if (kind.equals(SHELL_NUKE) || kind.equals(SHELL_FLARE)) {
                b.halo(at.x(), at.y(), at.z() + 0.005, 0.14, kind, 0.6);
            }
        }
    }

    private static List<LoadedShell> rackOf(List<LoadedShell> stock) {
        return stock.isEmpty() ? List.of(LoadedShell.NORMAL, LoadedShell.HEAVY) : stock;
    }

    private static double rackSpan(int count) {
        return 0.1 * (count - 1);
    }

    private static BeingPoint rackPlace(Strider s, int place, int count) {
        return new BeingPoint(-0.04 - rackSpan(count) / 2 + 0.1 * place, 0.27, s.z() + 0.075);
    }

    /**
     * Quick Load's hopper on a post beside the barrel: an open box wider than the barrel, three shells standing nose up
     * in a row with their tops over its pale lip, and a chute angled into the breech. Round dark openings or dots in it
     * read as eyes; upright shells in a row read as ammunition.
     */
    private static Being hopper(WorkPose pose, Strider s) {
        BeingSketch f = new BeingSketch();
        double k = s.k();
        double hx = HOPPER_X;
        double hy = HOPPER_Y;
        double half = 0.15 * k;
        double low = s.hip() + 0.13;
        double high = s.hip() + HOPPER_TOP;
        f.limb(hx, hy, s.z() + 0.03, 0.04, hx, hy, low + 0.02, 0.035, IRON);
        f.plate(hx, hy + half, (low + high) / 2, new double[] {-half, 0, 0}, new double[] {0, 0, (high - low) / 2}, 0.12,
                HOPPER, BeingPainter.mix(HOPPER, Color.BLACK, 0.3));
        // the open top: a pale lip round the dark inside, both under the shells that stand in it
        double back = 0.08;
        f.plate(hx, hy - back, high - back / BeingPainter.LIFT, new double[] {half, 0, 0}, new double[] {0, half, 0},
                0.12, HOPPER_LIP, HOPPER_LIP);
        back = 0.07;
        f.plate(hx, hy - back, high + 0.002 - back / BeingPainter.LIFT, new double[] {half * 0.78, 0, 0},
                new double[] {0, half * 0.78, 0}, 0.12, HOPPER_INSIDE, HOPPER_INSIDE);
        for (int i = 0; i < VOLLEY_SHELLS; i++) {
            double x = hx + (i - 1) * 0.088 * k;
            Color tone = BeingPainter.mix(WorkFooting.BRASS, Color.WHITE, 0.52 - 0.08 * (i % 2));
            f.limb(x, hy, high - 0.03, 0.042 * k, x, hy, high + HOPPER_SHELL, 0.024 * k, tone);
        }
        f.limb(hx + half * 0.85, hy + half * 0.2, high - 0.04, 0.034, -0.1, 0.08, s.hip() + 0.06, 0.03, HOPPER);
        return f.shadow(WorkFooting.UNSHADOWED).done();
    }

    /** The barrel along {@code +x}, leaning steeply up from the hip: its bands, its muzzle ring and its dark bore. */
    private static Being head(WorkPose pose, Strider s) {
        BeingSketch head = new BeingSketch();
        double wide = s.wide();
        double reach = s.reach();
        double rise = s.rise();
        double bz = s.baseZ();
        head.limb(-0.04, 0, bz - 0.04, wide * 1.12, s.mouthX(), 0, s.mouthZ(), wide * 0.92, BARREL);
        head.limb(s.mouthX() - 0.012, 0, s.mouthZ() - 0.02, wide * 1.05, s.mouthX() + 0.004, 0, s.mouthZ() + 0.008,
                wide * 1.05, MUZZLE);
        if (pose.tier() >= 2) {
            head.limb(reach * 0.42, 0, bz + rise * 0.42, wide * 1.08, reach * 0.5, 0, bz + rise * 0.5, wide * 1.06,
                    WorkFooting.trim(pose.tier()));
        }
        if (pose.great()) {
            head.limb(reach * 0.72, 0, bz + rise * 0.72, wide * 1.02, reach * 0.8, 0, bz + rise * 0.8, wide,
                    WorkFooting.GOLD);
        }
        head.lamp(s.mouthX() + 0.006, 0, s.mouthZ() + 0.012, wide * 0.62, BORE);
        return head.shadow(WorkFooting.UNSHADOWED).done();
    }

    private static WorkAnchors anchors(Strider s) {
        return WorkAnchors.topped(s.mouthZ() + s.wide() * 0.5)
                .withMuzzle(s.mouthX(), s.mouthZ(), s.baseZ())
                .withRecoil(s.slideBack());
    }

    private static double bearing(int foot) {
        return Math.toRadians(30 + 120.0 * foot);
    }

    /** Foot {@code i} of a Mortar of {@code tier} standing, in cells round its ground centre. */
    static BeingPoint footAt(int tier, int i) {
        Strider s = Strider.of(tier, false);
        double out = s.feet(tier == WorkPose.TIERS - 1, 0);
        double a = bearing(i);
        return new BeingPoint(out * Math.cos(a), out * Math.sin(a), s.z());
    }

    /** The bearing foot {@code i} stands out on, in radians: east is 0. */
    static double footBearing(int i) {
        return bearing(i);
    }

    /** The middle of rack place {@code place} among {@code count} kinds on the rack of {@code tier}, in cells. */
    static BeingPoint rackAt(int tier, int place, int count) {
        int shown = Math.max(1, count) + (tier == WorkPose.TIERS - 1 ? 1 : 0);
        return rackPlace(Strider.of(tier, false), place, shown);
    }

    /** How far out in plan the mouth of a Mortar of {@code tier} at rest stands from its centre, in cells. */
    static double mouthReach(int tier, boolean longBarrel) {
        return Strider.of(tier, longBarrel).mouthX();
    }

    /** The top of the middle shell in Quick Load's hopper on a Mortar of {@code tier}, in cells. */
    static BeingPoint hopperAt(int tier) {
        Strider s = Strider.of(tier, false);
        return new BeingPoint(HOPPER_X, HOPPER_Y, s.hip() + HOPPER_TOP + HOPPER_SHELL);
    }

    /** The height of the mouth of a Mortar of {@code tier} at rest, in cells. */
    static double mouthHeight(int tier, boolean longBarrel) {
        return Strider.of(tier, longBarrel).mouthZ();
    }

    /** The top of the pump's rod of a Mortar of {@code tier}, cocked, standing: where its steam is let off. */
    static BeingPoint rodTopAt(int tier) {
        Strider s = Strider.of(tier, false);
        return rodAt(s.hip(), 1);
    }

    /** The height of the footing a Mortar of {@code tier} stands on, in cells. */
    static double floor(int tier) {
        return WorkFooting.top(tier);
    }
}
