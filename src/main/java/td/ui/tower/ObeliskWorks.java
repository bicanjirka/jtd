package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.EffectLooks;
import td.ui.paint.TowerLooks;
import td.ui.render.EffectLook;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Obelisk's work and its runes': an old standing stone (`MenhirCut`), its rune cut large into its broad face, the one
 * look's own (an arrow of three strokes, two rings, four wedges round a point, an eclipsed disc), in light ink awake and
 * darker asleep. Violet is in the stone's grey, the rune and the footing's inlay, which from Tier III takes the colour of
 * the field its rune lays.
 *
 * <p>The footing (and at Tier IV its ring of small stones) is the body; the stone is a head that never turns, so a knell
 * shakes it on its footing. While it holds all the Toll it can give, its rune and its grooves light over the
 * stone. Jammed, it stands bound: a cord of what jams it is wound over its rune.
 */
final class ObeliskWorks implements WorkDesign {

    private static final Color OBELISK = TowerLooks.color(TowerLook.OBELISK);
    static final Color RUNE_LIT = new Color(0xc9b8ff);
    /**
     * Half lit, a rune's light is deep: halfway from its dark straight to its light it would be the grey of the stone it is
     * cut into, and be gone for a moment.
     */
    private static final Color RUNE_WAKING = new Color(0x6a52c4);
    private static final Color AGES_FIELD = new Color(0xa08a60);
    private static final Color STILLNESS_FIELD = new Color(0x6a7ac0);
    private static final Color SHADOW_FIELD = new Color(0x494366);
    private static final Map<TowerLook, Color> INLAYS = Map.of(TowerLook.RUNE_OF_AGES, AGES_FIELD, TowerLook.RUNE_OF_STILLNESS,
            STILLNESS_FIELD, TowerLook.RUNE_OF_SHADOW, SHADOW_FIELD);
    static final Color GLOW = new Color(0xb9a8ff);
    private static final Color[] FLARE = strengths(GLOW);
    /** The cord a jam winds round the stone, in the tones of the stings that hold it. */
    private static final Color CORD = EffectLooks.color(EffectLook.STING_LIT);
    private static final Color CORD_SHADE = EffectLooks.color(EffectLook.STING);

    /** How far the lit rune's glow and a knell's flare reach, in cells. */
    private static final double LIT_REACH = 0.26;
    private static final double KNELL_REACH = 0.36;
    private static final double CALL_REACH = 0.16;
    /** A knell throws the stone from side to side this far, in cells, this fast. */
    private static final double SHAKE = 0.014;
    private static final double SHAKE_RATE = 60;
    /** The rune's light grows and dies down in this many steps, a knell's in the grooves in half as many. */
    private static final int LIGHT_STEPS = 8;
    private static final int RING_STEPS = LIGHT_STEPS / 2;

    /**
     * Between waves the stone's shadow tells a day in this long, kept at this many hours and lengths: it sweeps from this
     * far on one side of the way every shadow on the board falls to as far on the other, growing out of the stone over
     * this share of the day and drawn back into it over the last.
     */
    private static final double HOUR_SECONDS = 24;
    private static final int HOUR_STEPS = 144;
    private static final int HOUR_LENGTHS = 12;
    private static final double HOUR_NOON = Math.toRadians(30);
    private static final double HOUR_SWEEP = Math.toRadians(55);
    private static final double HOUR_DAWN = 0.1;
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
    private final WorkMarks<Integer> cords = new WorkMarks<>();

    /** A rune as it is kept: the look whose rune it is, at a tier, how many steps it and the grooves are lit. */
    private record RuneKey(TowerLook look, int tier, int lit, int grooves) {
    }

    /** The stone's shadow between waves as it is kept: at a tier, at an hour, grown so long. */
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
        int lit = live.stacks();
        double knell = live.recoil();
        List<WorkMark> marks = new ArrayList<>(3);
        List<Lamp> lamps = new ArrayList<>(3);
        lamps.add(work.lamps().getFirst());
        BeingPoint rune = cut.rune();
        int ringing = (int) Math.ceil(knell * RING_STEPS) * LIGHT_STEPS / RING_STEPS;
        marks.add(this.runes.of(new RuneKey(pose.look(), pose.tier(), lit, Math.max(lit, ringing)), ObeliskWorks::rune));
        if (tower.life().jammed()) {
            marks.add(this.cords.of(pose.tier(), ObeliskWorks::cord));
        }
        if (live.beat() > 0) {
            int hour = live.beat() - 1;
            marks.add(this.hours.of(new HourKey(pose.look(), pose.tier(), hour / HOUR_LENGTHS, hour % HOUR_LENGTHS + 1),
                    ObeliskWorks::hourShadow));
        }
        if (lit > 0) {
            lamps.add(Lamp.glow(rune.x(), rune.y(), rune.z(), LIT_REACH * cut.k(), FLARE[step(lit / (double) LIGHT_STEPS)]).withFlame(Lamp.Flame.STEADY));
        }
        if (knell > 0) {
            lamps.add(Lamp.glow(rune.x(), rune.y(), rune.z(), KNELL_REACH * cut.k(), FLARE[step(knell)])
                    .withFlame(Lamp.Flame.STEADY));
        }
        return WorkDress.of(marks, lamps).withShake(knell * SHAKE * Math.sin(tower.lifeSeconds() * SHAKE_RATE), 0);
    }

    /**
     * The beat of the hour the stone's shadow tells at {@code seconds}, grown as far as {@code calm}, 0..1, has settled the
     * wave's end; 0 while a wave runs, and at night.
     */
    static int hourBeat(double seconds, float calm) {
        int turn = (int) Math.floorMod((long) Math.floor(seconds / HOUR_SECONDS * HOUR_STEPS), HOUR_STEPS);
        double day = turn / (double) HOUR_STEPS;
        double risen = Math.min(1, Math.min(day, 1 - day) / HOUR_DAWN);
        int length = (int) Math.round(calm * risen * HOUR_LENGTHS);
        return length == 0 ? 0 : turn * HOUR_LENGTHS + length;
    }

    /** How many steps the rune is lit when it is lit {@code share} of the way, 0..1. */
    static int litStep(float share) {
        return Math.round(share * LIGHT_STEPS);
    }

    /**
     * The stone's shadow, from its foot out over its flare and its footing as far as {@code key} has grown it, narrowing
     * to its tip, laid on each step it crosses as a low sun's shadow falls down a stair. Its pieces meet edge to edge, so
     * no two lie over one another; toward the viewer it lies over the stone's foot, away from the viewer under it.
     */
    private static WorkMark hourShadow(HourKey key) {
        MenhirCut cut = MenhirCut.of(key.tier());
        double a = HOUR_NOON + HOUR_SWEEP * (2.0 * key.turn() / HOUR_STEPS - 1);
        double whole = WorkFooting.footprint(key.tier()) * HOUR_REACH;
        double wide = cut.wide() * HOUR_WIDE;
        Shade shade = new Shade(a, whole, wide);
        BeingSketch m = new BeingSketch();
        double foot = cut.footAt(a);
        double waist = cut.waistAt(a);
        double reach = waist + (whole - waist) * key.length() / HOUR_LENGTHS;
        if (foot > waist) {
            shade.layOnFlare(m, cut, waist, Math.min(foot, reach), cut.frontFrom());
        }
        for (WorkFooting.Tread tread : WorkFooting.treads(key.tier(), a, OBELISK,
                INLAYS.getOrDefault(key.look(), OBELISK))) {
            double from = Math.max(tread.from(), foot);
            double to = Math.min(tread.to(), reach);
            if (to > from) {
                shade.lay(m, tread.color(), from, to, tread.z());
            }
        }
        WorkMark.Layer layer = Math.sin(a) > 0 ? WorkMark.Layer.OVER : WorkMark.Layer.BEHIND;
        return new WorkMark(WorkFooting.finished(m), layer, 0, 0, 0);
    }

    /** The hour shadow along {@code radians}, {@code wide} at the stone and narrowing to its tip {@code whole} out. */
    private record Shade(double radians, double whole, double wide) {

        /**
         * Its piece on a step of {@code ground}'s colour {@code z} high, from {@code from} cells out to {@code to}: that
         * ground darkened, so it falls on each step in the light the step is laid in.
         */
        void lay(BeingSketch m, Color ground, double from, double to, double z) {
            m.flatFacet(darkened(ground), new BeingPoint(0, 0, z - 1), this.piece(from, z, to, z));
        }

        /**
         * Its piece down the stone's flare, from the waist to {@code to} cells out: dark on the flare's side and lighter on
         * its front, parted at the edge between them, which stands {@code edge} radians round.
         */
        void layOnFlare(BeingSketch m, MenhirCut cut, double from, double to, double edge) {
            List<double[]> piece = this.piece(from, cut.waistZ(), to, cut.z());
            List<double[]> side = beside(piece, edge, -1);
            List<double[]> front = beside(piece, edge, 1);
            BeingPoint under = new BeingPoint(0, 0, cut.z() - 1);
            if (side.size() > 2) {
                m.flatFacet(darkened(MenhirCut.STONE), under, side);
            }
            if (front.size() > 2) {
                m.facet(darkened(MenhirCut.LIT_STONE), true, under.x(), under.y(), under.z(), front);
            }
        }

        private static Color darkened(Color ground) {
            return BeingPainter.mix(ground, HOUR_SHADE, HOUR_DEPTH);
        }

        private List<double[]> piece(double from, double fromZ, double to, double toZ) {
            double cos = Math.cos(this.radians);
            double sin = Math.sin(this.radians);
            double near = this.across(from) / 2;
            double far = this.across(to) / 2;
            return List.of(
                    new double[] {from * cos + near * sin, from * sin - near * cos, fromZ + HOUR_LIFT},
                    new double[] {to * cos + far * sin, to * sin - far * cos, toZ + HOUR_LIFT},
                    new double[] {to * cos - far * sin, to * sin + far * cos, toZ + HOUR_LIFT},
                    new double[] {from * cos - near * sin, from * sin + near * cos, fromZ + HOUR_LIFT});
        }

        /** What of {@code piece} lies past the ray {@code edge} radians round, on the side {@code way} (1 onward, -1 back). */
        private static List<double[]> beside(List<double[]> piece, double edge, int way) {
            List<double[]> kept = new ArrayList<>(piece.size() + 1);
            for (int i = 0; i < piece.size(); i++) {
                double[] at = piece.get(i);
                double[] next = piece.get((i + 1) % piece.size());
                double past = way * (at[1] * Math.cos(edge) - at[0] * Math.sin(edge));
                double nextPast = way * (next[1] * Math.cos(edge) - next[0] * Math.sin(edge));
                if (past >= 0) {
                    kept.add(at);
                }
                if (past >= 0 != nextPast >= 0) {
                    double t = past / (past - nextPast);
                    kept.add(new double[] {at[0] + (next[0] - at[0]) * t, at[1] + (next[1] - at[1]) * t,
                            at[2] + (next[2] - at[2]) * t});
                }
            }
            return kept;
        }

        private double across(double out) {
            return this.wide * (1 - (1 - HOUR_TIP) * Math.min(1, out / this.whole));
        }
    }

    /** The stone's rune, cut dark and filled with light as far as {@code key} has lit it, and its grooves with it. */
    private static WorkMark rune(RuneKey key) {
        BeingSketch m = new BeingSketch();
        MenhirCut cut = MenhirCut.of(key.tier());
        double lit = key.lit() / (double) LIGHT_STEPS;
        cut.rune(m, key.look(), lightOf(key.lit()), lit);
        if (key.grooves() > 0 && key.tier() >= MenhirCut.GIRDLE_TIER) {
            cut.litGrooves(m, lightOf(key.grooves()), key.grooves() / (double) LIGHT_STEPS);
        }
        return WorkMark.over(WorkFooting.finished(m));
    }

    /** What a groove holds that is lit {@code steps} of {@link #LIGHT_STEPS}. */
    private static Color lightOf(int steps) {
        double lit = steps / (double) LIGHT_STEPS;
        return lit < 0.5 ? BeingPainter.mix(MenhirCut.GROOVE, RUNE_WAKING, 2 * lit)
                : BeingPainter.mix(RUNE_WAKING, RUNE_LIT, 2 * lit - 1);
    }

    private static WorkMark cord(int tier) {
        BeingSketch m = new BeingSketch();
        MenhirCut.of(tier).cord(m, CORD, CORD_SHADE);
        return WorkMark.over(WorkFooting.finished(m));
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
