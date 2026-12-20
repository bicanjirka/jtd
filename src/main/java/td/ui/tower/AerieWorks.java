package td.ui.tower;

import td.ui.being.BeingPainter;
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
 * The works of the Aerie and its crystals: the plain Aerie's faceted spire out of a dark socket, the Ruby's geode
 * broken open round its ember, the Shade's dark stepped tower, and the two stones of Tier IV, the Moonstone's white
 * tower and Bloodstone, the Shade's tower grown out of the Ruby's geode. Nothing of theirs aims. Their nest is not part
 * of the work: it lies at the foot as eggs of its own. Each lamp flashes white as a missile leaves and while a Release
 * waits; the plain Aerie's socket counts the freezes toward a Release in notches.
 */
final class AerieWorks implements WorkDesign {

    static final Color AERIE = TowerLooks.color(TowerLook.AERIE);
    /** The gem on the board, its missile's red: the look's own colour is softer, as it fills a panel. */
    static final Color RUBY = EffectLooks.color(EffectLook.RUBY);
    /** The Shade's dark stone: its biggest mass, under the pale green of its lights. */
    static final Color SHADE_STONE = new Color(0x5a5e70);
    static final Color MARBLE = new Color(0xd8d6cc);
    static final Color HOLLOW = new Color(0x0b1a2c);
    static final Color AERIE_DEEP = new Color(0x10202c);
    static final Color RUBY_ROCK = new Color(0x3a2c34);
    static final Color RUBY_EMBER = new Color(0xff7a5a);
    static final Color RUBY_ROSE = new Color(0xffd0d8);
    static final Color RUBY_CUP = new Color(0x3a0a16);
    static final Color SHADE_DARK = new Color(0x2e3240);
    static final Color SHADE_DARKER = new Color(0x1a1c24);
    static final Color SHADE_TOP = new Color(0x5e6479);
    static final Color SHADE_LIGHT = new Color(0xc8fadf);
    /** The lit edges that keep the Shade's dark stone apart from a dark ground. */
    private static final Color SHADE_EDGE = mix(SHADE_TOP, SHADE_LIGHT, 0.4);
    static final Color MARBLE_SHADOW = new Color(0x5a6480);
    private static final Color MOONSTONE_ROOF = new Color(0x8fa9d6);
    private static final Color MOONSTONE_LIGHT = new Color(0xfff4d6);
    private static final Color WINDOW = new Color(0x4a5a80);
    private static final Color TIP = new Color(0xeaffff);
    private static final Color RUBY_DEEP = new Color(0x3a0818);
    private static final Color NOTCH_LIT = new Color(0xdff6ff);
    private static final Color NOTCH_DARK = new Color(0x1c2c3a);

    /** How high the plain Aerie's socket stands over its footing. */
    private static final double SOCKET = 0.07;
    /** The socket's lip is the tier's trim from Tier II. */
    private static final int TRIM_FROM = 2;
    /** A tip flashes while a shot has thrown it back this far: the first moments after a missile left. */
    private static final float FLASH_RECOIL = 0.6f;
    /** A tip that flashes or waits on a Release glows this far, and its white core is this wide, in cells. */
    private static final double BRIGHT_REACH = 0.4;
    private static final double BRIGHT_CORE = 0.065;
    /** The notches round the plain Aerie's socket. */
    private static final double NOTCH_RING = 0.145;
    private static final double NOTCH = 0.02;
    /** A notch behind the spire is hidden by it: it lies this far or less to either side of the spire's middle. */
    private static final double HIDDEN_ACROSS = 0.6;
    /** The ember's light kept in the Ruby's cup, and the horns' tips' own light. */
    private static final double EMBER_LIGHT = 0.25;
    private static final double HORN_LIGHT = 0.5;

    private final Function<WorkPose, Work> build;
    private final boolean notched;
    private final WorkMarks<MarkKey> marks = new WorkMarks<>();

    /** Which mark: the white core of a bright tip, or the notches round the socket. */
    private enum MarkKind {
        CORE,
        NOTCHES
    }

    /** A mark as it is kept: its kind, the tier it lies on, and for notches how many there are and how many are lit. */
    private record MarkKey(MarkKind kind, int tier, int notches, int lit) {
    }

    private AerieWorks(Function<WorkPose, Work> build, boolean notched) {
        this.build = build;
        this.notched = notched;
    }

    /** The looks this family draws, each with its design: {@link TowerWorks}' line for the family. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.AERIE, new AerieWorks(AerieWorks::aerie, true),
                TowerLook.RUBY, new AerieWorks(AerieWorks::ruby, false),
                TowerLook.SHADE, new AerieWorks(AerieWorks::shade, false),
                TowerLook.MOONSTONE, new AerieWorks(AerieWorks::moonstone, false),
                TowerLook.BLOODSTONE, new AerieWorks(AerieWorks::bloodstone, false));
    }

    @Override
    public Work built(WorkPose pose) {
        return this.build.apply(pose);
    }

    /**
     * Its lamp at rest, or flashing white with a wide glow as a missile leaves and while a Release waits; on the plain
     * Aerie, the notches lit toward a Release.
     */
    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        boolean notches = this.notched && live.tally() > 0;
        boolean bright = live.has(TowerCue.RELEASE_READY) || live.recoil() > FLASH_RECOIL;
        if (!notches && !bright) {
            return WorkDress.plain(work);
        }
        List<WorkMark> on = new ArrayList<>(2);
        List<Lamp> lamps = work.lamps();
        if (notches) {
            on.add(this.marks.of(new MarkKey(MarkKind.NOTCHES, pose.tier(), live.tally(),
                    Math.clamp(live.stacks(), 0, live.tally())), AerieWorks::notchesBuilt));
        }
        if (bright) {
            Lamp tip = lamps.getFirst();
            double k = WorkFooting.thick(pose.tier());
            on.add(this.marks.of(new MarkKey(MarkKind.CORE, pose.tier(), 0, 0), _ -> coreBuilt(tip, k)));
            List<Lamp> lit = new ArrayList<>(lamps);
            lit.set(0, tip.lit(Lamp.strength(tip.color(), 255), BRIGHT_REACH * k).withFlame(Lamp.Flame.STEADY));
            lamps = lit;
        }
        return WorkDress.of(on, lamps);
    }

    /** The white core a bright tip burns with, over its own small light. */
    private static WorkMark coreBuilt(Lamp tip, double k) {
        BeingSketch core = new BeingSketch();
        core.lamp(tip.x(), tip.y(), tip.z(), BRIGHT_CORE * k, Color.WHITE);
        return WorkMark.over(WorkFooting.finished(core));
    }

    /**
     * The freezes toward a Release: notches round the socket, lit one by one from its front; those behind the spire
     * are hidden by it, and laid in no mark.
     */
    private static WorkMark notchesBuilt(MarkKey key) {
        int notches = key.notches();
        double k = WorkFooting.thick(key.tier());
        double z = WorkFooting.top(key.tier()) + SOCKET + 0.005;
        BeingSketch ring = new BeingSketch();
        for (int i = 0; i < notches; i++) {
            double a = Math.toRadians(90 + 360.0 * i / notches);
            if (Math.sin(a) < 0 && Math.abs(Math.cos(a)) < HIDDEN_ACROSS) {
                continue;
            }
            ring.lamp(NOTCH_RING * k * Math.cos(a), NOTCH_RING * k * Math.sin(a), z, NOTCH,
                    i < key.lit() ? NOTCH_LIT : NOTCH_DARK);
        }
        return WorkMark.over(WorkFooting.finished(ring));
    }

    /** An idle glow's reach, held to what lets a board of towers never out-shine its enemies. */
    private static double idle(double reach) {
        return Math.min(reach, Lamp.IDLE_REACH);
    }

    private static Color mix(Color a, Color b, double share) {
        return BeingPainter.mix(a, b, share);
    }

    /** A work of {@code body} whose lamp is {@code tip}, its top that lamp's height. */
    private static Work finished(BeingSketch body, int tier, Lamp tip) {
        return Work.of(WorkFooting.finished(body), WorkAnchors.topped(tip.z()), WorkFooting.footprint(tier))
                .withLamps(List.of(tip));
    }

    /**
     * A crystal spire of pale blue that narrows as it climbs, out of a small dark socket, a light at its tip; from
     * Tier II small shards ring its foot, at Tier IV four great shards lean in on it as buttresses, turned off the
     * diagonals so none stands in the clutch.
     */
    private static Work aerie(WorkPose p) {
        BeingSketch w = new BeingSketch();
        double z = WorkFooting.lay(w, p.tier(), AERIE, AERIE);
        double k = WorkFooting.thick(p.tier());
        Color deep = mix(AERIE, AERIE_DEEP, 0.55);
        w.lamp(0, 0, z + 0.004, 0.19 * k, HOLLOW);
        w.drum(0, 0, z, z + SOCKET, 0.15 * k, 0.13 * k, deep, mix(deep, Color.WHITE, 0.12));
        if (p.tier() >= TRIM_FROM) {
            w.limb(0, 0, z + SOCKET - 0.012, 0.134 * k, 0, 0, z + SOCKET + 0.004, 0.132 * k, WorkFooting.trim(p.tier()));
        }
        z += SOCKET;
        if (p.tier() >= 2) {
            int ring = p.tier() >= 3 ? 6 : 4;
            for (int i = 0; i < ring; i++) {
                double a = Math.toRadians(60 + 360.0 * i / ring);
                w.shard(0.17 * k * Math.cos(a), 0.17 * k * Math.sin(a), z - 0.03, (0.2 + 0.05 * (i % 2)) * k, 0.045 * k,
                        0.35, a, mix(AERIE, Color.WHITE, 0.2), 1);
            }
        }
        if (p.great()) {
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(20 + 90 * i);
                w.shard(0.33 * Math.cos(a), 0.33 * Math.sin(a), z - 0.05, 0.62, 0.065, -0.28, a, mix(AERIE, deep, 0.25),
                        2);
            }
        }
        double h = 0.95 + 0.38 * p.tall();
        w.shard(0, 0, z, h, 0.11 * k, 0, 0, AERIE, 3);
        w.shard(0, 0, z + h * 0.62, h * 0.4, 0.06 * k, 0, 0, mix(AERIE, Color.WHITE, 0.45), 1);
        double tip = z + h + 0.02;
        w.lamp(0, 0, tip, 0.04 * k, TIP);
        return finished(w, p.tier(), Lamp.glow(0, 0, tip, idle(0.2 * k), AERIE));
    }

    /**
     * A geode broken open, seen from above: a bowl of dark rock, its back broken into jagged pieces of shell, its cup
     * lined with small ruby crystals round an ember held deep inside; one great shard rises out of the cup, joined by a
     * second and a third as it grows.
     */
    private static Work ruby(WorkPose p) {
        BeingSketch w = new BeingSketch();
        double z = WorkFooting.lay(w, p.tier(), RUBY, RUBY);
        double k = WorkFooting.thick(p.tier());
        geode(w, z, k, p.tall(), 3 + p.tall() * 2);
        double h = 0.74 + 0.28 * p.tall();
        double floor = z + 0.035;
        if (p.tier() >= 2) {
            w.shard(-0.06 * k, -0.04, floor, h * 0.5, 0.06 * k, 0.32, Math.toRadians(205), mix(RUBY, RUBY_DEEP, 0.25),
                    1);
        }
        if (p.tier() >= 3) {
            w.shard(0.06 * k, -0.05, floor, h * 0.42, 0.055 * k, 0.32, Math.toRadians(-25), mix(RUBY, RUBY_ROSE, 0.25),
                    1);
        }
        double lean = 0.07;
        double bearing = Math.toRadians(-70);
        w.shard(0, 0, floor, h, 0.1 * k, lean, bearing, RUBY, 3);
        double tipX = Math.cos(bearing) * lean * h;
        double tipY = Math.sin(bearing) * lean * h;
        double tip = floor + h - 0.02;
        w.lamp(tipX, tipY, tip, 0.032 * k, RUBY_ROSE);
        return finished(w, p.tier(), Lamp.glow(tipX, tipY, tip, idle(0.2 * k), RUBY));
    }

    /**
     * The geode's bowl from {@code z}: a ring of dark rock, broken jagged at the back, a dark cup inside lined with
     * {@code crystals} small ruby points that lean in, and the ember low in the middle, its light kept in the cup.
     */
    private static void geode(BeingSketch w, double z, double k, int tall, int crystals) {
        double rim = 0.2 * k;
        int stones = 14;
        for (int i = 0; i < stones; i++) {
            double a0 = 2 * Math.PI * i / stones;
            double a1 = 2 * Math.PI * (i + 1) / stones;
            Color rock = mix(RUBY_ROCK, Color.WHITE, 0.05 * (i % 3));
            w.stoneLimb(rim * Math.cos(a0), rim * Math.sin(a0), z + 0.045, 0.044 * k, rim * Math.cos(a1),
                    rim * Math.sin(a1), z + 0.045, 0.044 * k, rock);
        }
        w.lamp(0, 0, z + 0.03, 0.16 * k, RUBY_CUP);
        w.lamp(0, 0.01, z + 0.032, 0.1 * k, mix(RUBY_EMBER, RUBY_CUP, 0.55));
        w.halo(0, 0.01, z + 0.04, 0.17 * k, RUBY_EMBER, EMBER_LIGHT);
        double[] shell = {200, 236, 270, 304, 340};
        double[] high = {0.13, 0.2, 0.16, 0.22, 0.12};
        for (int i = 0; i < shell.length; i++) {
            double a = Math.toRadians(shell[i]);
            w.shard(rim * Math.cos(a), rim * Math.sin(a), z + 0.05, high[i] * (0.8 + 0.12 * tall) * k, 0.05 * k, 0.22, a,
                    mix(RUBY_ROCK, Color.WHITE, 0.08 * (i % 2)), 1);
        }
        for (int i = 0; i < crystals; i++) {
            double a = Math.toRadians(170 + 200.0 * i / Math.max(1, crystals - 1));
            Color tone = i % 2 == 0 ? mix(RUBY, RUBY_ROSE, 0.3) : RUBY;
            w.shard(0.13 * k * Math.cos(a), 0.13 * k * Math.sin(a), z + 0.035, 0.1 + 0.02 * (i % 3), 0.026 * k, -0.3, a,
                    tone, 1);
        }
    }

    private static double shadeHeight(int tall) {
        return 0.86 + 0.32 * tall;
    }

    /**
     * A dark tower: four fins at its foot, a square shaft stepping in with spikes on its ledges, two horns at its top
     * with nothing between them. Its only light is pale green: slits down its face, the tips of its horns.
     */
    private static Work shade(WorkPose p) {
        BeingSketch w = new BeingSketch();
        double z = WorkFooting.lay(w, p.tier(), SHADE_STONE, SHADE_STONE);
        double k = WorkFooting.thick(p.tier());
        double reach = p.great() ? 0.3 : 0.24;
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(45 + 90 * i);
            double c = Math.cos(a);
            double s = Math.sin(a);
            w.plate(c * reach * 0.55, s * reach * 0.55, z + 0.08, new double[] {c * reach * 0.5 * k, s * reach * 0.5 * k, 0},
                    new double[] {0, 0, 0.13}, 1.7, SHADE_DARK, SHADE_DARKER);
        }
        double top = shaft(w, z + 0.1, k, shadeHeight(p.tall()), p.tier() >= 2);
        horns(w, top, k, p.tall(), SHADE_LIGHT);
        w.lamp(0, 0.02, top + 0.005, 0.035 * k, SHADE_LIGHT);
        return finished(w, p.tier(), Lamp.glow(0, 0.02, top + 0.06, idle(0.22 * k), SHADE_LIGHT));
    }

    /** The square shaft in three steps from {@code z}, {@code height} tall; spikes on its ledges. Returns its top. */
    private static double shaft(BeingSketch w, double from, double k, double height, boolean spikes) {
        double[] half = {0.13, 0.096, 0.064};
        double[] share = {0.46, 0.32, 0.22};
        double[] normal = {0, 1, 0.1};
        double z = from;
        for (int i = 0; i < half.length; i++) {
            double z1 = z + height * share[i];
            double hw = half[i] * k;
            w.block(0, 0, z, z1, hw, mix(SHADE_DARK, Color.WHITE, 0.04 * i), SHADE_TOP);
            w.mark(SHADE_LIGHT, 0.024 * k, normal, 0, hw + 0.002, z + (z1 - z) * 0.3, 0, hw + 0.002, z + (z1 - z) * 0.72);
            w.mark(SHADE_EDGE, 0.018 * k, normal, -hw + 0.008, hw + 0.002, z, -hw + 0.008, hw + 0.002, z1);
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
    private static void horns(BeingSketch w, double top, double k, int tall, Color light) {
        double horn = (0.3 + 0.05 * tall) * k;
        for (int s = -1; s <= 1; s += 2) {
            w.limb(s * 0.05 * k, 0, top - 0.01, 0.04 * k, s * 0.12 * k, 0, top + horn * 0.45, 0.028 * k, SHADE_DARK);
            w.limb(s * 0.12 * k, 0, top + horn * 0.45, 0.028 * k, s * 0.09 * k, 0, top + horn, 0.004, SHADE_DARK);
            w.lamp(s * 0.09 * k, 0, top + horn + 0.012, 0.016 * k, light);
            w.halo(s * 0.09 * k, 0, top + horn + 0.012, 0.08, light, HORN_LIGHT);
        }
    }

    /**
     * The Moonstone's white tower: a slender marble shaft over a ring of small pointed turrets, a balcony banded in gold, a lit
     * lantern room under a tall silver-blue roof drawn to a gold needle with a pennant. Its base keeps the shaft's
     * slender width, leaving the footing room for the clutch.
     */
    private static Work moonstone(WorkPose p) {
        BeingSketch w = new BeingSketch();
        double z = WorkFooting.lay(w, p.tier(), MARBLE, MARBLE);
        double k = WorkFooting.thick(p.tier());
        Color shadow = mix(MARBLE, MARBLE_SHADOW, 0.35);
        w.drum(0, 0, z, z + 0.08, 0.27, 0.25, shadow, MARBLE);
        z += 0.08;
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(30 + 60 * i);
            double x = 0.205 * Math.cos(a);
            double y = 0.205 * Math.sin(a);
            w.limb(x, y, z, 0.036, x, y, z + 0.34, 0.032, MARBLE);
            w.limb(x, y, z + 0.33, 0.044, x, y, z + 0.52, 0.003, MOONSTONE_ROOF);
        }
        w.limb(0, 0, z, 0.085 * k, 0, 0, z + 1.3, 0.07 * k, MARBLE);
        double[] normal = {0, 1, 0.1};
        for (int i = 0; i < 3; i++) {
            double v = z + 0.42 + 0.26 * i;
            w.mark(WINDOW, 0.02, normal, 0, 0.08 * k, v, 0, 0.08 * k, v + 0.1);
        }
        z += 1.3;
        w.limb(0, 0, z, 0.115 * k, 0, 0, z + 0.03, 0.115 * k, MARBLE);
        w.limb(0, 0, z + 0.026, 0.117 * k, 0, 0, z + 0.04, 0.117 * k, WorkFooting.GOLD);
        z += 0.04;
        w.limb(0, 0, z, 0.058 * k, 0, 0, z + 0.24, 0.056 * k, MARBLE);
        w.flow(0, 0.056 * k, z + 0.05, 0.026, 0, 0.056 * k, z + 0.18, 0.026, MOONSTONE_LIGHT);
        double lantern = z + 0.12;
        z += 0.24;
        w.limb(0, 0, z - 0.02, 0.085 * k, 0, 0, z + 0.5, 0.005, MOONSTONE_ROOF);
        w.limb(0, 0, z + 0.46, 0.011, 0, 0, z + 0.66, 0.005, WorkFooting.GOLD);
        w.plate(0.055, 0, z + 0.62, new double[] {0.05, 0, 0}, new double[] {0, 0, 0.022}, 1.6, WorkFooting.GOLD,
                mix(WorkFooting.GOLD, Color.BLACK, 0.3));
        return finished(w, p.tier(), Lamp.glow(0, 0.056 * k, lantern, 0.2, MOONSTONE_LIGHT));
    }

    /**
     * Bloodstone, the Ruby and the Shade grown into one work: the Shade's dark tower grows out of the Ruby's broken
     * geode, the ember's light at its root, and between its horns the Ruby's heart, a small shard glowing rose. No fins,
     * no spikes, no great shards round it: the geode is its foot.
     */
    private static Work bloodstone(WorkPose p) {
        BeingSketch w = new BeingSketch();
        Color blend = mix(RUBY, SHADE_STONE, 0.5);
        double z = WorkFooting.lay(w, p.tier(), blend, blend);
        double k = WorkFooting.thick(p.tier());
        geode(w, z, k * 1.05, p.tall(), 4);
        double top = shaft(w, z + 0.035, k * 0.9, shadeHeight(p.tall()), false);
        horns(w, top, k, p.tall(), RUBY_ROSE);
        w.shard(0, 0.01, top - 0.02, 0.24 * k, 0.05 * k, 0, 0, RUBY, 1);
        double tip = top + 0.22 * k;
        w.lamp(0, 0.01, tip, 0.03 * k, RUBY_ROSE);
        return finished(w, p.tier(), Lamp.glow(0, 0.01, tip - 0.08, idle(0.24 * k), RUBY));
    }
}
