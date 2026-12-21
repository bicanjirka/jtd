package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.EffectLooks;
import td.ui.paint.TowerLooks;
import td.ui.render.EffectLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The works of the Aerie: a spire in each look's own matter, the plain one of frost, the Ruby's of ruby out of a broken
 * geode, the Shade's a dark horned tower, Bloodstone that tower in blood-dark stone, the Moonstone's of white marble
 * holding its stone. Nothing of theirs aims; the missiles leave each spire's point, which burns white while a Release
 * waits.
 */

final class AerieWorks implements WorkDesign {

    private static final Color AERIE = TowerLooks.color(TowerLook.AERIE);
    /** The gem on the board, its missile's red: the look's own colour is softer, as it fills a panel. */
    private static final Color RUBY = EffectLooks.color(EffectLook.RUBY);
    /** The Shade's dark stone: its biggest mass, under the pale green of its lights. */
    private static final Color SHADE_STONE = new Color(0x6c7086);
    private static final Color MARBLE = new Color(0xd8d6cc);
    private static final Color AERIE_DEEP = new Color(0x10202c);
    private static final Color RUBY_ROCK = new Color(0x4a4050);
    private static final Color RUBY_ROSE = new Color(0xffd0d8);
    private static final Color RUBY_CUP = new Color(0x3a0a16);
    private static final Color SHADE_DARK = new Color(0x2e3240);
    private static final Color SHADE_DARKER = new Color(0x1a1c24);
    private static final Color SHADE_LIGHT = new Color(0xc8fadf);
    private static final Color MARBLE_SHADOW = new Color(0x5a6480);
    private static final Color MOONSTONE = new Color(0x5c8fe0);
    private static final Color RUBY_DEEP = new Color(0x3a0818);

    /**
     * The blades frost grew on the plain spire: bearing in degrees, where on the shaft it starts and how far it climbs, as
     * shares of its height, and how far out it reaches, in cells.
     */
    private static final double[][] FROST_BLADES = {{20, 0, 0.32, 0.22}, {115, 0, 0.46, 0.2}, {200, 0, 0.24, 0.2},
        {300, 0, 0.38, 0.21}, {55, 0.38, 0.26, 0.16}, {240, 0.5, 0.22, 0.15}};
    /** The ruby shards at the Ruby's foot: bearing and lean in degrees, length in cells. */
    private static final double[][] RUBY_SHARDS = {{30, 34, 0.14}, {150, 30, 0.18}, {230, 26, 0.2}, {320, 32, 0.16}};
    /** The rubies breaking out at Bloodstone's foot, past its walls: bearing and lean in degrees, length in cells. */
    private static final double[][] BLOOD_SHARDS = {{30, 16, 0.24}, {150, 12, 0.3}, {225, 18, 0.22}, {320, 14, 0.27}};
    /**
     * A dark tower's horns: how far out from the middle they root at its crown and bend, and how high the bend, in cells;
     * they turn in over the point, so that they crown it rather than splay like arms.
     */
    private static final double HORN_ROOT = 0.1;
    private static final double HORN_BEND = 0.17;
    private static final double HORN_BEND_HIGH = 0.22;
    /** How high the Moonstone's raised foot stands over its footing. */
    private static final double MOON_FOOT = 0.1;
    /** How high the Ruby's geode rises at its front corners, where birds sit, in cells. */
    private static final double RUBY_ROCK_POINT = 0.26;
    /** Birds past the two high ones sit on the footing's front corners, at these bearings in degrees, this far out. */
    private static final double[] FOOT_PERCHES = {55, 125};
    private static final double PERCH_OUT = 0.8;

    /** A tip that waits on a Release glows this far, and its white core is this wide, in cells. */
    private static final double BRIGHT_REACH = 0.4;
    private static final double BRIGHT_CORE = 0.065;
    /** A tip's lamp, dark until a tier waits, reaches this far, in cells. */
    private static final double CALL_REACH = 0.2;
    /** A ringing Alarm's window glows this far, in cells. */
    private static final double WINDOW_REACH = 0.08;

    private final Function<WorkPose, Work> build;
    private final Function<AerieCut, Pane> pane;
    private final WorkMarks<MarkKey> marks = new WorkMarks<>();

    /** Which mark: the white core of a lit tip, or the lit window of a ringing Alarm. */
    private enum MarkKind {
        CORE,
        WINDOW
    }

    /** A mark as it is kept: its kind and the tier it lies on. */
    private record MarkKey(MarkKind kind, int tier) {
    }

    /**
     * Where a look's window lies: at height {@code at} on a face {@code wide} out toward the viewer, and the light it is
     * lit in.
     */
    private record Pane(double at, double wide, Color light) {
    }

    private AerieWorks(Function<WorkPose, Work> build, Function<AerieCut, Pane> pane) {
        this.build = build;
        this.pane = pane;
    }

    /** The looks this family draws, each with its design: {@link TowerWorks}' line for the family. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.AERIE, new AerieWorks(AerieWorks::aerie, AerieWorks::aeriePane),
                TowerLook.RUBY, new AerieWorks(AerieWorks::ruby, AerieWorks::rubyPane),
                TowerLook.SHADE, new AerieWorks(AerieWorks::shade, AerieWorks::shadePane),
                TowerLook.MOONSTONE, new AerieWorks(AerieWorks::moonstone, AerieWorks::moonstonePane),
                TowerLook.BLOODSTONE, new AerieWorks(AerieWorks::bloodstone, AerieWorks::bloodstonePane));
    }

    @Override
    public Work built(WorkPose pose) {
        return this.build.apply(pose);
    }

    /** Its tip white with a wide glow while a Release waits; its window lit while its Alarm rings. */
    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        boolean bright = live.has(TowerCue.RELEASE_READY);
        boolean ringing = live.has(TowerCue.ALARM_RINGING) && pose.tier() >= WorkPose.TIERS - 1;
        if (!bright && !ringing) {
            return WorkDress.plain(work);
        }
        List<WorkMark> on = new ArrayList<>(2);
        List<Lamp> lamps = new ArrayList<>(work.lamps());
        double k = WorkFooting.thick(pose.tier());
        if (bright) {
            Lamp tip = lamps.getFirst();
            on.add(this.marks.of(new MarkKey(MarkKind.CORE, pose.tier()), _ -> coreBuilt(tip, k)));
            lamps.set(0, tip.lit(Lamp.strength(tip.color(), 255), BRIGHT_REACH * k).withFlame(Lamp.Flame.STEADY));
        }
        if (ringing) {
            AerieCut c = AerieCut.of(pose.tier());
            Pane at = this.pane.apply(c);
            on.add(this.marks.of(new MarkKey(MarkKind.WINDOW, pose.tier()), _ -> windowBuilt(c, at)));
            lamps.add(new Lamp(0, at.wide(), at.at(), WINDOW_REACH * k, at.light(), false, Lamp.Flame.STEADY));
        }
        return WorkDress.of(on, lamps);
    }

    /** The white core a bright tip burns with, over its own small light. */
    private static WorkMark coreBuilt(Lamp tip, double k) {
        BeingSketch core = new BeingSketch();
        core.lamp(tip.x(), tip.y(), tip.z(), BRIGHT_CORE * k, Color.WHITE);
        return WorkMark.over(WorkFooting.finished(core));
    }

    /** The window of a ringing Alarm, lit in its look's light. */
    private static WorkMark windowBuilt(AerieCut c, Pane at) {
        BeingSketch window = new BeingSketch();
        c.window(window, at.at(), at.wide(), at.light(), at.light());
        return WorkMark.over(WorkFooting.finished(window));
    }

    private static Color mix(Color a, Color b, double share) {
        return BeingPainter.mix(a, b, share);
    }

    /**
     * A work of {@code body} whose lamp, at its point {@code tip}, is dark until a tier waits; its top that point's
     * height. Its birds sit first at {@code high}, on its own matter, where they stand against the board, then on the
     * front corners of its footing.
     */
    private static Work finished(BeingSketch body, int tier, BeingPoint tip, Color light, List<BeingPoint> high) {
        Lamp call = Lamp.call(tip.x(), tip.y(), tip.z(), CALL_REACH * WorkFooting.thick(tier), light);
        double out = WorkFooting.topReach(tier) * PERCH_OUT;
        double z = AerieCut.of(tier).z();
        List<BeingPoint> perches = new ArrayList<>(high);
        for (double bearing : FOOT_PERCHES) {
            double a = Math.toRadians(bearing);
            perches.add(new BeingPoint(out * Math.cos(a), out * Math.sin(a), z));
        }
        return Work.of(WorkFooting.finished(body), WorkAnchors.topped(tip.z()).withPerches(perches),
                WorkFooting.footprint(tier)).withLamps(List.of(call));
    }

    /** Two perches, one each side of the middle, {@code x} out, {@code y} toward the viewer, {@code z} up. */
    private static List<BeingPoint> sides(double x, double y, double z) {
        return List.of(new BeingPoint(x, y, z), new BeingPoint(-x, y, z));
    }

    /** The bends of a dark tower's two horns. */
    private static List<BeingPoint> hornPerches(AerieCut c) {
        return sides(HORN_BEND * c.k(), 0, c.z() + shadeHeight(c) + HORN_BEND_HIGH * c.k() + 0.02);
    }

    private static double aerieHeight(AerieCut c) {
        return 0.56 + c.grown() * 1.25;
    }

    private static Pane aeriePane(AerieCut c) {
        return new Pane(c.z() + aerieHeight(c) * 0.5, 0.112 * c.k(), mix(AERIE, Color.WHITE, 0.7));
    }

    private static double rubyHeight(AerieCut c) {
        return 0.62 + c.grown() * 1.1;
    }

    private static Pane rubyPane(AerieCut c) {
        return new Pane(c.z() + AerieCut.CUP + rubyHeight(c) * 0.5, 0.12 * c.k(), RUBY_ROSE);
    }

    private static Pane shadePane(AerieCut c) {
        return new Pane(c.z() + shadeHeight(c) * 0.5, 0.135 * c.k(), SHADE_LIGHT);
    }

    private static double moonstoneHeight(AerieCut c) {
        return 1.0 + c.grown() * 0.6;
    }

    private static Pane moonstonePane(AerieCut c) {
        return new Pane(c.z() + MOON_FOOT + moonstoneHeight(c) * 0.5, 0.112 * c.k(), WorkFooting.GOLD);
    }

    private static Pane bloodstonePane(AerieCut c) {
        return new Pane(c.z() + shadeHeight(c) * 0.5, 0.135 * c.k(), RUBY_ROSE);
    }

    /**
     * A spire built of frost: a round shaft of ice that frost has grown blades on, unevenly and up its sides, a crown wider
     * than the shaft with icicles hanging from it, and out of the crown a needle of ice whose point the missiles leave
     * from.
     */
    private static Work aerie(WorkPose p) {
        BeingSketch w = new BeingSketch();
        AerieCut c = AerieCut.of(p.tier());
        double z = WorkFooting.lay(w, p.tier(), AERIE, AERIE);
        double k = c.k();
        Color frost = mix(AERIE, Color.WHITE, 0.45);
        Color pale = mix(AERIE, Color.WHITE, 0.7);
        c.rime(w, 0.25 * k, frost, pale);
        double high = aerieHeight(c);
        WorkCut.post(w, 0, 0, z, 0.12 * k, z + high, 0.078 * k, WorkCut.GREAT_SIDES, AERIE);
        for (double[] blade : FROST_BLADES) {
            double low = z + high * blade[1];
            double wall = (0.12 - 0.042 * blade[1]) * k * 0.92;
            blade(w, Math.toRadians(blade[0]), wall, blade[3] * k, low, low + high * blade[2], 0.012 * k, frost);
        }
        double crown = z + high;
        WorkCut.post(w, 0, 0, crown, 0.078 * k, crown + 0.06, 0.13 * k, WorkCut.GREAT_SIDES, frost);
        for (int i = 0; i < WorkCut.GREAT_SIDES; i++) {
            double a = 2 * Math.PI * (i + 0.5) / WorkCut.GREAT_SIDES;
            c.crystal(w, new BeingPoint(0.115 * k * Math.cos(a), 0.115 * k * Math.sin(a), crown + 0.05), Math.toRadians(172),
                    a, 0.017 * k, 0.02, i % 2 == 0 ? 0.13 : 0.08, AerieCut.ICE_SIDES, false, Color.WHITE, Color.WHITE);
        }
        BeingPoint tip = c.crystal(w, new BeingPoint(0, 0, crown + 0.06), 0, 0, 0.05 * k,
                0.2 + c.grown() * 0.35 + (c.fine() ? 0.1 : 0), 0.26, AerieCut.ICE_SIDES, true, frost, pale);
        Pane pane = aeriePane(c);
        c.window(w, pane.at(), pane.wide(), mix(AERIE, AERIE_DEEP, 0.55), pale);
        return finished(w, p.tier(), tip, AERIE, sides(0.145 * k, 0.01, c.z() + aerieHeight(c) + 0.06));
    }

    /**
     * A spire carved from ruby where a red gem took root: it broke the foot of the ice open like a geode, jagged dark rock
     * round it, shards of ruby breaking out at its foot where the others grow rime, a shorter twin grown against it, and
     * it rises in six faces tapering into the faceted point the missiles leave from.
     */
    private static Work ruby(WorkPose p) {
        BeingSketch w = new BeingSketch();
        AerieCut c = AerieCut.of(p.tier());
        WorkFooting.lay(w, p.tier(), RUBY, RUBY);
        double k = c.k();
        Color rose = mix(RUBY, RUBY_ROSE, 0.45);
        Color deep = mix(RUBY, RUBY_DEEP, 0.25);
        double cup = c.geode(w, 0.23 * k, 1.3, RUBY_ROCK, RUBY_CUP, mix(RUBY_CUP, RUBY, 0.3));
        double high = rubyHeight(c);
        for (double[] shard : RUBY_SHARDS) {
            double a = Math.toRadians(shard[0]);
            c.crystal(w, new BeingPoint(0.1 * k * Math.cos(a), 0.1 * k * Math.sin(a), cup), Math.toRadians(shard[1]), a,
                    0.05 * k, shard[2], 0.14, AerieCut.ICE_SIDES, false, deep, rose);
        }
        c.crystal(w, new BeingPoint(-0.075 * k, -0.035 * k, cup), Math.toRadians(12), Math.toRadians(200), 0.065 * k,
                high * 0.45, 0.2, AerieCut.ICE_SIDES, false, deep, rose);
        WorkCut.post(w, 0, 0, cup, 0.15 * k, cup + high, 0.07 * k, AerieCut.ICE_SIDES, RUBY);
        BeingPoint tip = c.crystal(w, new BeingPoint(0, 0, cup + high), 0, 0, 0.07 * k, 0.001,
                0.3 + (c.fine() ? 0.04 : 0), AerieCut.ICE_SIDES, true, RUBY, rose);
        Pane pane = rubyPane(c);
        c.window(w, pane.at(), pane.wide(), mix(RUBY, RUBY_DEEP, 0.6), rose);
        return finished(w, p.tier(), tip, RUBY,
                sides(0.21 * c.k(), 0.09 * c.k(), c.z() + RUBY_ROCK_POINT * c.k()));
    }

    private static double shadeHeight(AerieCut c) {
        return 0.9 + c.grown();
    }

    /**
     * The spire turned to dark stone where a dark gem took root: a sheer tower of smoky stone, square and turned a corner
     * to the viewer, buttressed by blades at its foot, flaring at its crown, pale green slits down its faces, and two
     * horns rising and turning in toward a green point the missiles leave from.
     */
    private static Work shade(WorkPose p) {
        BeingSketch w = new BeingSketch();
        AerieCut c = AerieCut.of(p.tier());
        double z = WorkFooting.lay(w, p.tier(), SHADE_STONE, SHADE_STONE);
        double k = c.k();
        c.rime(w, 0.26 * k, mix(SHADE_STONE, Color.WHITE, 0.12), mix(SHADE_STONE, SHADE_LIGHT, 0.45));
        double top = tower(w, z, k, shadeHeight(c), SHADE_STONE, SHADE_LIGHT);
        BeingPoint tip = c.crystal(w, new BeingPoint(0, 0, top), 0, 0, 0.035 * k, 0.05, 0.14, AerieCut.ICE_SIDES, true,
                SHADE_DARK, SHADE_LIGHT);
        Pane pane = shadePane(c);
        c.window(w, pane.at(), pane.wide(), SHADE_DARKER, mix(SHADE_STONE, Color.WHITE, 0.35));
        return finished(w, p.tier(), tip, SHADE_LIGHT, hornPerches(c));
    }

    /**
     * The dark tower from {@code from}, {@code height} tall to its crown, in {@code stone}, its slits in {@code light}:
     * four blades at its foot, a sheer square shaft, a flaring crown, two horns. Returns the height of its crown.
     */
    private static double tower(BeingSketch w, double from, double k, double height, Color stone, Color light) {
        Color dark = mix(stone, Color.BLACK, 0.35);
        Color horn = mix(stone, Color.WHITE, 0.16);
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(90 * i);
            blade(w, a, 0.14 * k, 0.24 * k, from, from + height * 0.26, 0.014 * k, stone);
        }
        double waist = from + height * 0.6;
        double crown = from + height;
        diamond(w, from, waist, 0.17 * k, 0.125 * k, stone);
        diamond(w, waist, crown, 0.125 * k, 0.095 * k, stone);
        diamond(w, crown, crown + 0.1, 0.1 * k, 0.14 * k, dark);
        for (double[] corner : new double[][] {{1, 0}, {-1, 0}, {0, 1}}) {
            WorkCut.post(w, corner[0] * 0.125 * k, corner[1] * 0.125 * k, crown + 0.1, 0.022 * k, crown + 0.22, 0.002, 4, dark);
        }
        double[] slant = {-1, 1, 0.05};
        for (double at : new double[] {0.22, 0.48, 0.74}) {
            double half = (0.17 - 0.075 * at) * k;
            double h = from + height * at;
            w.mark(light, 0.016 * k, slant, -half * 0.64, half * 0.36 + 0.003, h - 0.05, -half * 0.64, half * 0.36 + 0.003,
                    h + 0.05);
        }
        for (int s = -1; s <= 1; s += 2) {
            BeingPoint root = new BeingPoint(s * HORN_ROOT * k, 0, crown + 0.08);
            BeingPoint bend = new BeingPoint(s * HORN_BEND * k, 0, crown + HORN_BEND_HIGH * k);
            BeingPoint end = new BeingPoint(s * 0.05 * k, 0, crown + 0.44 * k);
            WorkCut.bar(w, root, 0.044 * k, bend, 0.032 * k, 4, horn);
            WorkCut.bar(w, bend, 0.032 * k, end, 0.003, 4, horn);
        }
        return crown + 0.1;
    }

    /**
     * A blade of stone standing out from a wall along bearing {@code a}: from {@code in} at its foot out to {@code out},
     * and up the wall to {@code high}, {@code thick} through.
     */
    private static void blade(BeingSketch w, double a, double in, double out, double low, double high, double thick,
            Color color) {
        double c = Math.cos(a);
        double s = Math.sin(a);
        double px = -s * thick;
        double py = c * thick;
        double[][] edge = {{in * c, in * s, high}, {out * c, out * s, low}, {in * 0.6 * c, in * 0.6 * s, low}};
        for (int side = -1; side <= 1; side += 2) {
            List<double[]> face = new ArrayList<>(edge.length);
            for (double[] p : edge) {
                face.add(new double[] {p[0] + side * px, p[1] + side * py, p[2]});
            }
            w.flatFacet(color, new BeingPoint(edge[0][0] - side * px, edge[0][1] - side * py, (low + high) / 2), face);
        }
        w.flatFacet(color, new BeingPoint(0, 0, low), List.of(new double[] {edge[0][0] + px, edge[0][1] + py, high},
                new double[] {edge[1][0] + px, edge[1][1] + py, low}, new double[] {edge[1][0] - px, edge[1][1] - py, low},
                new double[] {edge[0][0] - px, edge[0][1] - py, high}));
    }

    /** A square mass turned a corner toward the viewer, from {@code half0} to each corner at {@code z0} to {@code half1}. */
    private static void diamond(BeingSketch w, double z0, double z1, double half0, double half1, Color color) {
        double[][] plan = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        BeingPoint middle = new BeingPoint(0, 0, (z0 + z1) / 2);
        List<double[]> top = new ArrayList<>(plan.length);
        for (int i = 0; i < plan.length; i++) {
            double[] p = plan[i];
            double[] q = plan[(i + 1) % plan.length];
            top.add(new double[] {p[0] * half1, p[1] * half1, z1});
            w.flatFacet(color, middle, List.of(new double[] {p[0] * half0, p[1] * half0, z0},
                    new double[] {q[0] * half0, q[1] * half0, z0}, new double[] {q[0] * half1, q[1] * half1, z1}, top.get(i)));
        }
        w.flatFacet(color, middle, top);
    }

    /**
     * The Moonstone: the spire made pure, carved from white marble on a raised foot, parted by a dark joint and banded in
     * gold at its foot, four gold prongs at its top holding a moonstone, whose point the missiles leave from.
     */
    private static Work moonstone(WorkPose p) {
        BeingSketch w = new BeingSketch();
        AerieCut c = AerieCut.of(p.tier());
        double z = WorkFooting.lay(w, p.tier(), mix(MARBLE, MARBLE_SHADOW, 0.55), MARBLE);
        double k = c.k();
        Color stone = mix(MOONSTONE, Color.WHITE, 0.3);
        Color white = mix(MARBLE, Color.WHITE, 0.3);
        c.rime(w, 0.28 * k, MOONSTONE, stone);
        WorkCut.post(w, 0, 0, z, 0.2 * k, z + 0.08, 0.19 * k, WorkCut.GREAT_SIDES, mix(MARBLE, MARBLE_SHADOW, 0.25));
        WorkCut.post(w, 0, 0, z + 0.08, 0.135 * k, z + 0.1, 0.13 * k, WorkCut.GREAT_SIDES, MARBLE_SHADOW);
        double foot = z + MOON_FOOT;
        for (int i = 0; i < 4; i++) {
            blade(w, Math.toRadians(45 + 90 * i), 0.1 * k, 0.17 * k, foot, foot + 0.3, 0.014 * k, white);
        }
        double high = moonstoneHeight(c);
        double top = foot + high;
        WorkCut.post(w, 0, 0, foot + 0.03, 0.118 * k, top, 0.072 * k, WorkCut.GREAT_SIDES, white);
        WorkCut.post(w, 0, 0, foot, 0.125 * k, foot + 0.03, 0.123 * k, WorkCut.GREAT_SIDES, WorkFooting.GOLD);
        WorkCut.post(w, 0, 0, top, 0.075 * k, top + 0.025, 0.088 * k, WorkCut.GREAT_SIDES, WorkFooting.GOLD);
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(45 + 90 * i);
            BeingPoint root = new BeingPoint(0.08 * k * Math.cos(a), 0.08 * k * Math.sin(a), top + 0.025);
            BeingPoint end = new BeingPoint(0.1 * k * Math.cos(a), 0.1 * k * Math.sin(a), top + 0.2);
            WorkCut.bar(w, root, 0.03 * k, end, 0.008, 4, WorkFooting.GOLD);
        }
        WorkCut.bar(w, new BeingPoint(0, 0, top + 0.025), 0.06 * k, new BeingPoint(0, 0, top + 0.1), 0.1 * k,
                WorkCut.GREAT_SIDES, MOONSTONE);
        BeingPoint tip = c.crystal(w, new BeingPoint(0, 0, top + 0.1), 0, 0, 0.1 * k, 0.04, 0.13 + (c.fine() ? 0.05 : 0),
                WorkCut.GREAT_SIDES, true, MOONSTONE, stone);
        Pane pane = moonstonePane(c);
        c.window(w, pane.at(), pane.wide(), MARBLE_SHADOW, WorkFooting.GOLD);
        return finished(w, p.tier(), tip, MOONSTONE, sides(WorkFooting.topReach(p.tier()) * PERCH_OUT, 0, c.z()));
    }

    /**
     * Bloodstone: the dark tower and the ruby in one, an evil spire of blood-dark stone, ruby crystals breaking out at
     * its foot, red slits down it, and between its horns the ruby heart, the point the missiles leave from.
     */
    private static Work bloodstone(WorkPose p) {
        BeingSketch w = new BeingSketch();
        AerieCut c = AerieCut.of(p.tier());
        Color blend = mix(RUBY, SHADE_STONE, 0.5);
        WorkFooting.lay(w, p.tier(), blend, blend);
        double k = c.k();
        Color rose = mix(RUBY, RUBY_ROSE, 0.45);
        c.rime(w, 0.27 * k, mix(RUBY, RUBY_DEEP, 0.25), rose);
        Color stone = mix(SHADE_STONE, RUBY_DEEP, 0.5);
        double top = tower(w, c.z(), k, shadeHeight(c), stone, RUBY_ROSE);
        for (double[] shard : BLOOD_SHARDS) {
            double a = Math.toRadians(shard[0]);
            c.crystal(w, new BeingPoint(0.17 * k * Math.cos(a), 0.17 * k * Math.sin(a), c.z()), Math.toRadians(shard[1]), a,
                    0.045 * k, shard[2], 0.14, AerieCut.ICE_SIDES, false, RUBY, rose);
        }
        BeingPoint tip = c.crystal(w, new BeingPoint(0, 0, top), 0, 0, 0.05 * k, 0.07, 0.14, AerieCut.ICE_SIDES, true, RUBY,
                RUBY_ROSE);
        Pane pane = bloodstonePane(c);
        c.window(w, pane.at(), pane.wide(), mix(stone, Color.BLACK, 0.45), mix(stone, Color.WHITE, 0.35));
        return finished(w, p.tier(), tip, RUBY, hornPerches(c));
    }
}
