package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Obelisk's work and its runes': an old standing stone (`MenhirCut`), its rune cut large into its broad face, the one
 * look's own (an arrow of three strokes, two rings, a broken cross, an eclipsed disc), in light ink awake and darker asleep.
 * Violet is in the stone's grey, the rune and the footing's inlay, which from Tier III takes the colour of the field its
 * rune lays.
 *
 * <p>The footing (and at Tier IV its ring of small stones) is the body; the stone is a head that never turns, so a knell
 * shakes it on its footing. While it holds all the Toll it can give, its rune and its grooves light over the
 * stone.
 */
final class ObeliskWorks implements WorkDesign {

    private static final Color OBELISK = TowerLooks.color(TowerLook.OBELISK);
    private static final Color RUNE_LIT = new Color(0xc9b8ff);
    private static final Color AGES_FIELD = new Color(0xa08a60);
    private static final Color STILLNESS_FIELD = new Color(0x6a7ac0);
    private static final Color SHADOW_FIELD = new Color(0x494366);
    private static final Map<TowerLook, Color> INLAYS = Map.of(TowerLook.RUNE_OF_AGES, AGES_FIELD, TowerLook.RUNE_OF_STILLNESS,
            STILLNESS_FIELD, TowerLook.RUNE_OF_SHADOW, SHADOW_FIELD);
    private static final Color GLOW = new Color(0xb9a8ff);
    private static final Color[] FLARE = strengths(GLOW);

    /** How far the lit rune's glow and a knell's flare reach, in cells. */
    private static final double LIT_REACH = 0.26;
    private static final double KNELL_REACH = 0.36;
    private static final double CALL_REACH = 0.16;
    /** A knell throws the stone from side to side this far, in cells, this fast. */
    private static final double SHAKE = 0.014;
    private static final double SHAKE_RATE = 60;
    /** A knell's light in the grooves dies down over the knell in this many steps. */
    private static final int RING_STEPS = 4;

    /** Between waves the stone's shadow turns round it once in this long, kept at this many turns and lengths. */
    private static final double HOUR_SECONDS = 24;
    private static final int HOUR_STEPS = 144;
    private static final int HOUR_LENGTHS = 4;
    /** The shadow reaches this share of the footing's breadth, as wide as this share of the stone. */
    private static final double HOUR_REACH = 0.95;
    private static final double HOUR_LIFT = 0.004;
    private static final double HOUR_WIDE = 0.9;
    private static final Color HOUR_SHADE = new Color(0x17151f);
    private static final double HOUR_DEPTH = 0.42;
    /** The shadow narrows to this share of its width at its tip, as a stone's shadow does. */
    private static final double HOUR_TIP = 0.4;

    private final WorkMarks<RuneKey> runes = new WorkMarks<>();
    private final WorkMarks<HourKey> hours = new WorkMarks<>();

    /** A rune as it is kept: the look whose rune it is, at a tier, cut dark or lit. */
    private record RuneKey(TowerLook look, int tier, boolean lit, int ringing) {
    }

    /** The stone's shadow between waves as it is kept: at a tier, turned so far, grown so long. */
    private record HourKey(TowerLook look, int tier, int turn, int length) {
    }

    /** The Obelisk's and its runes' line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        ObeliskWorks works = new ObeliskWorks();
        return Map.of(TowerLook.OBELISK, works, TowerLook.RUNE_OF_AGES, works, TowerLook.RUNE_OF_STILLNESS, works, TowerLook.RUNE_OF_SHADOW,
                works);
    }

    @Override
    public Work built(WorkPose pose) {
        MenhirCut cut = MenhirCut.of(pose.tier());
        BeingSketch body = new BeingSketch();
        WorkFooting.lay(body, pose.tier(), OBELISK, INLAYS.getOrDefault(pose.look(), OBELISK));
        cut.body(body);
        BeingSketch head = new BeingSketch();
        cut.stone(head);
        double foot = cut.z() + 0.06;
        return Work.of(WorkFooting.finished(body), WorkAnchors.topped(cut.z() + cut.height()), WorkFooting.footprint(pose.tier()))
                .withHead(WorkFooting.finished(head), 1)
                .withLamps(List.of(Lamp.call(0, cut.faceY(foot) + 0.01, foot, CALL_REACH * cut.k(), WorkFooting.GOLD)));
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        MenhirCut cut = MenhirCut.of(pose.tier());
        boolean lit = live.has(TowerCue.CHARGED);
        double knell = live.recoil();
        List<WorkMark> marks = new ArrayList<>(1);
        List<Lamp> lamps = new ArrayList<>(3);
        lamps.add(work.lamps().getFirst());
        BeingPoint rune = cut.rune();
        marks.add(this.rune(pose, lit, (int) Math.ceil(knell * RING_STEPS)));
        if (live.beat() > 0) {
            int hour = live.beat() - 1;
            marks.add(this.hours.of(new HourKey(pose.look(), pose.tier(), hour / HOUR_LENGTHS, hour % HOUR_LENGTHS + 1),
                    ObeliskWorks::hourShadow));
        }
        if (lit) {
            lamps.add(Lamp.glow(rune.x(), rune.y(), rune.z(), LIT_REACH * cut.k(), GLOW).withFlame(Lamp.Flame.STEADY));
        }
        if (knell > 0) {
            lamps.add(Lamp.glow(rune.x(), rune.y(), rune.z(), KNELL_REACH * cut.k(), FLARE[step(knell)])
                    .withFlame(Lamp.Flame.STEADY));
        }
        return WorkDress.of(marks, lamps).withShake(knell * SHAKE * Math.sin(tower.lifeSeconds() * SHAKE_RATE), 0);
    }

    /**
     * The beat of the hour the stone's shadow tells at {@code seconds}, grown as far as {@code calm}, 0..1, has settled the
     * wave's end; 0 while a wave runs.
     */
    static int hourBeat(double seconds, float calm) {
        if (calm <= 0f) {
            return 0;
        }
        int turn = (int) Math.floorMod((long) Math.floor(seconds / HOUR_SECONDS * HOUR_STEPS), HOUR_STEPS);
        int length = Math.clamp((int) Math.ceil(calm * HOUR_LENGTHS), 1, HOUR_LENGTHS);
        return 1 + turn * HOUR_LENGTHS + length - 1;
    }

    /**
     * The stone's shadow, from its foot out over its flare and its footing as far as {@code key} has grown it, narrowing
     * to its tip, laid on each step it crosses as a low sun's shadow falls down a stair. Its pieces meet edge to edge, so
     * no two lie over one another; toward the viewer it lies over the stone's foot, away from the viewer under it.
     */
    private static WorkMark hourShadow(HourKey key) {
        MenhirCut cut = MenhirCut.of(key.tier());
        double a = 2 * Math.PI * key.turn() / HOUR_STEPS;
        double whole = WorkFooting.footprint(key.tier()) * HOUR_REACH;
        double reach = whole * key.length() / HOUR_LENGTHS;
        double wide = cut.wide() * HOUR_WIDE;
        Shade shade = new Shade(a, whole, wide);
        BeingSketch m = new BeingSketch();
        double foot = cut.footAt(a);
        double waist = cut.waistAt(a);
        if (foot > waist) {
            shade.lay(m, MenhirCut.STONE, waist, cut.waistZ(), Math.min(foot, reach), cut.z());
        }
        for (WorkFooting.Tread tread : WorkFooting.treads(key.tier(), a, OBELISK,
                INLAYS.getOrDefault(key.look(), OBELISK))) {
            double from = Math.max(tread.from(), foot);
            double to = Math.min(tread.to(), reach);
            if (to > from) {
                shade.lay(m, tread.color(), from, tread.z(), to, tread.z());
            }
        }
        WorkMark.Layer layer = Math.sin(a) > 0 ? WorkMark.Layer.OVER : WorkMark.Layer.BEHIND;
        return new WorkMark(WorkFooting.finished(m), layer, 0, 0, 0);
    }

    /** The hour shadow along {@code radians}, {@code wide} at the stone and narrowing to its tip {@code whole} out. */
    private record Shade(double radians, double whole, double wide) {

        /**
         * Its piece on ground of {@code ground}'s colour, from {@code from} cells out at {@code fromZ} high to {@code to}
         * out at {@code toZ}: that ground darkened, so it falls on each step in the light the step is laid in.
         */
        void lay(BeingSketch m, Color ground, double from, double fromZ, double to, double toZ) {
            double cos = Math.cos(this.radians);
            double sin = Math.sin(this.radians);
            double near = this.across(from) / 2;
            double far = this.across(to) / 2;
            double low = Math.min(fromZ, toZ) + HOUR_LIFT;
            m.flatFacet(BeingPainter.mix(ground, HOUR_SHADE, HOUR_DEPTH), new BeingPoint(0, 0, low - 1), List.of(
                    new double[] {from * cos + near * sin, from * sin - near * cos, fromZ + HOUR_LIFT},
                    new double[] {to * cos + far * sin, to * sin - far * cos, toZ + HOUR_LIFT},
                    new double[] {to * cos - far * sin, to * sin + far * cos, toZ + HOUR_LIFT},
                    new double[] {from * cos - near * sin, from * sin + near * cos, fromZ + HOUR_LIFT}));
        }

        private double across(double out) {
            return this.wide * (1 - (1 - HOUR_TIP) * Math.min(1, out / this.whole));
        }
    }

    /**
     * The stone's rune: cut dark, or lit with its grooves while it holds all the Toll it can give; its grooves lit alone,
     * {@code ringing} steps of {@link #RING_STEPS} strong, while a knell rings in them.
     */
    private WorkMark rune(WorkPose pose, boolean lit, int ringing) {
        return this.runes.of(new RuneKey(pose.look(), pose.tier(), lit, ringing), key -> {
            BeingSketch m = new BeingSketch();
            MenhirCut cut = MenhirCut.of(key.tier());
            if (key.lit()) {
                cut.litRune(m, key.look(), RUNE_LIT);
                if (key.tier() >= MenhirCut.GIRDLE_TIER) {
                    cut.litGrooves(m, RUNE_LIT);
                }
            } else {
                cut.cutRune(m, key.look());
                if (key.ringing() > 0 && key.tier() >= MenhirCut.GIRDLE_TIER) {
                    cut.litGrooves(m, BeingPainter.mix(MenhirCut.GROOVE, RUNE_LIT, key.ringing() / (double) RING_STEPS));
                }
            }
            return WorkMark.over(WorkFooting.finished(m));
        });
    }

    /** {@code colour} at each of the lamps' strength steps, so a lamp that waxes allocates no colour a frame. */
    private static Color[] strengths(Color colour) {
        Color[] steps = new Color[LampArt.STRENGTH_STEPS];
        for (int i = 0; i < steps.length; i++) {
            steps[i] = new Color(colour.getRed(), colour.getGreen(), colour.getBlue(),
                    Math.round(255f * i / (steps.length - 1)));
        }
        return steps;
    }

    private static int step(double share) {
        return (int) Math.round(Math.clamp(share, 0, 1) * (LampArt.STRENGTH_STEPS - 1));
    }
}
