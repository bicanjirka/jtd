package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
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
 * The Obelisk's work and its runes': a cut stone, a square shaft of dark slate standing straight, its top cut flat with a
 * bevel, turned so one broad face lit from the left meets the eye; its rune on that face, the one look's own (a bar
 * over a chevron, a spiral, an eclipsed disc); small slate chips afloat round it. Violet is only in the rune, its glow
 * and the footing's inlay, which from Tier III takes the colour of the field its rune lays.
 *
 * <p>The footing (and at Tier IV its ring of standing stones) is the body; the shaft is a head that never turns, so a
 * knell shakes it on its footing. Asleep, the chips rest on the footing in the body's picture; awake, each is one kept
 * stone moved round the shaft on the wall clock, beyond the shaft while it passes behind it. A rune that holds a full
 * Toll lies over the shaft white and bold.
 */
final class ObeliskWorks implements WorkDesign {

    /** A shadow turning: its chips line up along it, the shadow's heading the tower's. */
    static final int SHADOW_BEAT = 1;

    private static final Color OBELISK = TowerLooks.color(TowerLook.OBELISK);
    private static final Color SLATE = new Color(0x373b48);
    private static final Color SLATE_LIT = new Color(0x4a4f5f);
    private static final Color SLATE_SHADE = new Color(0x23262f);
    private static final Color SLATE_TOP = new Color(0x6c7284);
    private static final Color RUNE = new Color(0xd6c8ff);
    /** Asleep, the rune is cut dark into the stone. */
    private static final Color RUNE_ASLEEP = BeingPainter.mix(RUNE, SLATE, 0.62);
    private static final Color RUNE_BOLD = Color.WHITE;
    private static final Color SHADOW_CORE = new Color(0x1e2030);
    private static final Color AGES_FIELD = new Color(0xa08a60);
    private static final Color STILLNESS_FIELD = new Color(0x6a7ac0);
    private static final Color SHADOW_FIELD = new Color(0x494366);
    private static final Map<TowerLook, Color> INLAYS = Map.of(TowerLook.RUNE_OF_AGES, AGES_FIELD, TowerLook.RUNE_OF_STILLNESS,
            STILLNESS_FIELD, TowerLook.RUNE_OF_SHADOW, SHADOW_FIELD);
    private static final Color GLOW = new Color(0xb9a8ff);
    /** Held past a plain field's Toll the rune burns hotter: whiter, toward rose. */
    private static final Color GLOW_HOT = new Color(0xffc4ee);
    private static final Color[] CLIMB = strengths(new Color(0xe4dcff));
    private static final Color[] FLARE = strengths(GLOW);

    /** The shaft is turned this far from square to the eye, in radians. */
    private static final double TURN = Math.toRadians(20);
    private static final double LIFT_OFF_FOOTING = 0.02;
    private static final double STROKE = 0.028;
    private static final double STROKE_BOLD = 0.04;
    /** The rune's glow idle, and how much wider a knell and a full Toll throw it, in cells. */
    private static final double GLOW_REACH = 0.2;
    private static final double KNELL_REACH = 0.36;
    private static final double CHARGED_REACH = 0.16;
    private static final double HOT_REACH = 0.42;
    /** A wave of light climbs the rune this often while it is awake, this far either side of its middle. */
    private static final double CLIMB_SECONDS = 2.4;
    private static final double CLIMB_SPAN = 0.16;
    private static final double CLIMB_REACH = 0.09;
    /** A knell throws the shaft from side to side this far, in cells, this fast. */
    private static final double SHAKE = 0.014;
    private static final double SHAKE_RATE = 60;
    /** A knell drops the chips this far, in cells, and they rise again over its moment. */
    private static final double KNELL_DROP = 0.08;
    /** The chips float this high over the footing, alternate ones higher, and bob. */
    private static final double FLOAT = 0.36;
    private static final double FLOAT_STEP = 0.1;
    private static final double BOB = 0.03;
    private static final double TURN_RATE = 0.6;
    private static final double RING = 0.3;
    private static final double RING_GREAT = 0.38;
    /** An orbit seen in plan: its depth is squashed against its breadth. */
    private static final double RING_DEPTH = 0.8;
    /** Asleep, the chips rest this far out on the footing. */
    private static final double RESTING = 0.22;
    /** A Stillness stone's chips snap inward by this share of their ring once a beat, then drift out again. */
    private static final double SNAP = 0.45;
    private static final double SNAP_SECONDS = 1.2;
    private static final double SNAP_IN = 0.12;
    private static final double SNAP_OUT = 0.5;
    /** Along a turning shadow the chips stand from this far out, this far apart. */
    private static final double LINE_FROM = 0.17;
    private static final double LINE_STEP = 0.07;
    private static final int CHIP_SIZES = 3;
    private static final int MOST_CHIPS = 5;

    private static final WorkMark[][] CHIPS = chips();

    private final WorkMarks<RuneKey> bold = new WorkMarks<>();

    /** A bold rune as it is kept: the look whose rune it is, at a tier. */
    private record RuneKey(TowerLook look, int tier) {
    }

    /** The Obelisk's and its runes' line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        ObeliskWorks works = new ObeliskWorks();
        return Map.of(TowerLook.OBELISK, works, TowerLook.RUNE_OF_AGES, works, TowerLook.RUNE_OF_STILLNESS, works, TowerLook.RUNE_OF_SHADOW,
                works);
    }

    /**
     * The stone's measures at a tier, in cells: the footing's top, how thick Tier IV makes it, how tall the shaft stands
     * and how far its faces lie from its middle.
     */
    private record Stone(double z, double k, double height, double half) {

        static Stone of(int tier) {
            int tall = Math.min(tier, WorkPose.TIERS - 2);
            double k = WorkFooting.thick(tier);
            return new Stone(WorkFooting.top(tier), k, 0.7 + 0.12 * tall, (0.1 + 0.004 * tall) * k);
        }

        /** The height of the rune's middle. */
        double mid() {
            return this.z + this.height * 0.55;
        }

        /** The broad face's middle in plan: out of the shaft along its face's normal. */
        double faceX() {
            return Math.cos(TURN + Math.PI / 2) * (this.half + 0.004);
        }

        double faceY() {
            return Math.sin(TURN + Math.PI / 2) * (this.half + 0.004);
        }
    }

    @Override
    public Work built(WorkPose pose) {
        Stone st = Stone.of(pose.tier());
        return Work.of(body(pose, st), WorkAnchors.topped(st.z() + st.height()), WorkFooting.footprint(pose.tier()))
                .withHead(shaft(pose, st), 1)
                .withLamps(List.of(Lamp.glow(st.faceX(), st.faceY(), st.mid(), GLOW_REACH * st.k(), GLOW)));
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        Stone st = Stone.of(pose.tier());
        boolean charged = live.has(TowerCue.CHARGED);
        boolean hot = live.has(TowerCue.DEEP_TOLL);
        double knell = live.recoil();
        float seconds = tower.lifeSeconds();
        boolean awake = pose.stance() == WorkPose.Stance.AWAKE;
        List<WorkMark> marks = new ArrayList<>(MOST_CHIPS + 1);
        List<Lamp> lamps = new ArrayList<>(3);
        double reach = (GLOW_REACH + KNELL_REACH * knell + (charged ? CHARGED_REACH : 0)) * st.k();
        lamps.add(Lamp.glow(st.faceX(), st.faceY(), st.mid(), hot ? HOT_REACH * st.k() : reach, hot ? GLOW_HOT : GLOW));
        if (charged || hot) {
            marks.add(this.boldRune(pose));
            lamps.add(Lamp.glow(st.faceX(), st.faceY(), st.mid(), reach * 0.5, RUNE_BOLD).withFlame(Lamp.Flame.STEADY));
        } else if (awake) {
            double phase = seconds % CLIMB_SECONDS / CLIMB_SECONDS;
            double lit = Math.sin(Math.PI * phase);
            lamps.add(Lamp.glow(st.faceX(), st.faceY(), st.mid() + CLIMB_SPAN * (2 * phase - 1), CLIMB_REACH * st.k(),
                    CLIMB[step(lit * lit)]).withFlame(Lamp.Flame.STEADY));
        }
        if (knell > 0) {
            lamps.add(Lamp.glow(st.faceX(), st.faceY(), st.mid(), reach, FLARE[step(knell)]).withFlame(Lamp.Flame.STEADY));
        }
        if (awake) {
            floating(marks, pose, st, tower, seconds);
        }
        return WorkDress.of(marks, lamps).withShake(knell * SHAKE * Math.sin(seconds * SHAKE_RATE), 0);
    }

    /**
     * The chips afloat: turning round the shaft and bobbing, snapping inward on a Stillness stone's beat, lined up along a
     * turning shadow; a knell drops them and they rise again.
     */
    private static void floating(List<WorkMark> marks, WorkPose pose, Stone st, TowerSpriteDraw tower, float seconds) {
        TowerPose live = tower.pose();
        int count = chipsOf(pose);
        double ring = (pose.great() ? RING_GREAT : RING)
                * (pose.look() == TowerLook.RUNE_OF_STILLNESS ? 1 - SNAP * snapped(seconds) : 1);
        double drop = KNELL_DROP * Math.sin(Math.PI * live.reload());
        boolean lined = live.beat() == SHADOW_BEAT;
        double heading = tower.headingRadians();
        for (int i = 0; i < count; i++) {
            double x;
            double y;
            if (lined) {
                double out = LINE_FROM + LINE_STEP * i;
                x = out * Math.cos(heading);
                y = out * Math.sin(heading);
            } else {
                double a = seconds * TURN_RATE + 2 * Math.PI * i / count + 0.5;
                x = ring * Math.cos(a);
                y = ring * RING_DEPTH * Math.sin(a);
            }
            double z = st.z() + FLOAT + FLOAT_STEP * (i % 2) + BOB * Math.sin(seconds * 1.4 + i * 1.7) - drop;
            WorkMark chip = CHIPS[pose.great() ? 1 : 0][i % CHIP_SIZES];
            marks.add(new WorkMark(chip.being(), y < 0 ? WorkMark.Layer.BEHIND : WorkMark.Layer.OVER, x, y,
                    z - chipRadius(pose.great(), i % CHIP_SIZES)));
        }
    }

    /** How far a Gravity stone's chips are drawn in now, 0..1: snapped in fast once a beat, drifting out after. */
    private static double snapped(float seconds) {
        double phase = seconds % SNAP_SECONDS / SNAP_SECONDS;
        if (phase < SNAP_IN) {
            return phase / SNAP_IN;
        }
        return Math.max(0, 1 - (phase - SNAP_IN) / SNAP_OUT);
    }

    /** How many chips float round it: one and one a tier to Tier III, five at Tier IV. */
    private static int chipsOf(WorkPose pose) {
        return pose.great() ? MOST_CHIPS : 1 + pose.tall();
    }

    private static double chipRadius(boolean great, int size) {
        return (0.042 + 0.006 * size) * (great ? 1.26 : 1);
    }

    /** One kept chip per size, standing on the ground at its place, for Tier IV's thicker ones and the rest. */
    private static WorkMark[][] chips() {
        WorkMark[][] chips = new WorkMark[2][CHIP_SIZES];
        for (int great = 0; great < 2; great++) {
            for (int size = 0; size < CHIP_SIZES; size++) {
                double r = chipRadius(great == 1, size);
                chips[great][size] = WorkMark.over(new BeingSketch().stone(0, 0, r, r, SLATE_LIT)
                        .shadow(WorkFooting.UNSHADOWED).done());
            }
        }
        return chips;
    }

    private WorkMark boldRune(WorkPose pose) {
        return this.bold.of(new RuneKey(pose.look(), pose.tier()), _ -> {
            BeingSketch m = new BeingSketch();
            runes(m, pose, Stone.of(pose.tier()), RUNE_BOLD, STROKE_BOLD);
            return WorkMark.over(WorkFooting.finished(m));
        });
    }

    /** The footing, its inlay in the colour of the field the rune lays; Tier IV's standing stones; chips at rest asleep. */
    private static Being body(WorkPose pose, Stone st) {
        BeingSketch b = new BeingSketch();
        WorkFooting.lay(b, pose.tier(), OBELISK, inlayOf(pose.look()));
        if (pose.great()) {
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(20 + 90 * i);
                prism(b, 0.32 * Math.cos(a), 0.32 * Math.sin(a), st.z(), st.z() + 0.2, 0.04, 0.35);
            }
        }
        if (pose.stance() == WorkPose.Stance.ASLEEP) {
            int count = chipsOf(pose);
            for (int i = 0; i < count; i++) {
                double a = 2 * Math.PI * i / count + 0.5;
                double r = chipRadius(pose.great(), i % CHIP_SIZES);
                b.stone(RESTING * Math.cos(a), RESTING * RING_DEPTH * Math.sin(a), st.z() + r, r, SLATE_LIT);
            }
        }
        return b.shadow(WorkFooting.UNSHADOWED).done();
    }

    /** The shaft and its rune, cut dark asleep and lit awake. */
    private static Being shaft(WorkPose pose, Stone st) {
        BeingSketch h = new BeingSketch();
        prism(h, 0, 0, st.z() + LIFT_OFF_FOOTING, st.z() + st.height(), st.half(), TURN);
        runes(h, pose, st, pose.stance() == WorkPose.Stance.AWAKE ? RUNE : RUNE_ASLEEP, STROKE);
        return h.shadow(WorkFooting.UNSHADOWED).done();
    }

    private static Color inlayOf(TowerLook look) {
        return INLAYS.getOrDefault(look, OBELISK);
    }

    /**
     * The runes on the broad face in {@code ink}, {@code stroke} wide: the look's own at its middle, a bar under it from
     * Tier II and a chevron under that at Tier IV.
     */
    private static void runes(BeingSketch sketch, WorkPose pose, Stone st, Color ink, double stroke) {
        Face face = new Face(st);
        double w = stroke * st.k();
        double s = 0.82 * st.k();
        double mid = st.mid();
        TowerLook look = pose.look();
        if (look == TowerLook.RUNE_OF_AGES) {
            face.line(sketch, ink, w, ring(0.075 * s, 0.11 * s, mid + 0.03));
            face.line(sketch, ink, w * 0.85, ring(0.035 * s, 0.05 * s, mid + 0.03));
        } else if (look == TowerLook.RUNE_OF_STILLNESS) {
            face.line(sketch, ink, w, 0, mid + 0.14, 0, mid + 0.08);
            face.line(sketch, ink, w, 0, mid - 0.02, 0, mid - 0.08);
            face.line(sketch, ink, w, -0.075 * s, mid + 0.03, -0.035 * s, mid + 0.03);
            face.line(sketch, ink, w, 0.035 * s, mid + 0.03, 0.075 * s, mid + 0.03);
            face.line(sketch, ink, STROKE * st.k() * 1.6, 0, mid + 0.03, 0.001, mid + 0.031);
        } else if (look == TowerLook.RUNE_OF_SHADOW) {
            face.line(sketch, ink, w, ring(0.065 * s, 0.1 * s, mid + 0.03));
            face.line(sketch, SHADOW_CORE, STROKE * st.k() * 2.4, 0.012, mid + 0.05, 0.013, mid + 0.051);
        } else {
            face.line(sketch, ink, w, 0, mid + 0.14, 0, mid - 0.1);
            face.line(sketch, ink, w, -0.06 * s, mid + 0.05, 0, mid + 0.12, 0.06 * s, mid + 0.05);
        }
        if (pose.tier() >= 2) {
            face.line(sketch, ink, w, -0.055 * s, mid - 0.17, 0.055 * s, mid - 0.17);
        }
        if (pose.great()) {
            face.line(sketch, ink, w, -0.055 * s, mid - 0.25, 0, mid - 0.3, 0.055 * s, mid - 0.25);
        }
    }

    /** A closed ring on the face, {@code across} wide and {@code up} tall either side of its middle at {@code middle}. */
    private static double[] ring(double across, double up, double middle) {
        double[] ring = new double[2 * 13];
        for (int i = 0; i < 13; i++) {
            double a = 2 * Math.PI * i / 12;
            ring[2 * i] = across * Math.cos(a);
            ring[2 * i + 1] = middle + up * Math.sin(a);
        }
        return ring;
    }

    /** The broad face, to cut lines in: across it and up it, round its middle. */
    private record Face(double x, double y) {

        Face(Stone st) {
            this(st.faceX(), st.faceY());
        }

        /** A line through {@code acrossUp} pairs: how far across the face from its middle, and how high. */
        void line(BeingSketch sketch, Color ink, double width, double... acrossUp) {
            double[] path = new double[acrossUp.length / 2 * 3];
            for (int i = 0; i < acrossUp.length / 2; i++) {
                path[3 * i] = this.x + Math.cos(TURN) * acrossUp[2 * i];
                path[3 * i + 1] = this.y + Math.sin(TURN) * acrossUp[2 * i];
                path[3 * i + 2] = acrossUp[2 * i + 1];
            }
            double normal = TURN + Math.PI / 2;
            sketch.mark(ink, width, new double[] {Math.cos(normal), Math.sin(normal), 0.25}, path);
        }
    }

    /**
     * A square shaft of slate from {@code z0} to {@code z1}, {@code half} wide each way, turned {@code turn} in plan: the
     * faces that meet the eye, lit on the left and shaded on the right, and a flat top cut with a bevel round it.
     */
    private static void prism(BeingSketch b, double x, double y, double z0, double z1, double half, double turn) {
        double r = half * Math.sqrt(2);
        double bevel = Math.min(0.016, half * 0.16);
        double rise = (z1 - bevel - z0) / 2;
        for (int i = 0; i < 4; i++) {
            double a0 = turn + Math.toRadians(45 + 90 * i);
            double a1 = a0 + Math.toRadians(90);
            double na = turn + Math.toRadians(90 * (i + 1));
            if (Math.sin(na) <= 0.05) {
                continue;
            }
            boolean lit = Math.cos(na) < 0.3;
            double nx = Math.cos(na);
            double ny = Math.sin(na);
            double mx = x + half * nx;
            double my = y + half * ny;
            double[] across = {r * (Math.cos(a1) - Math.cos(a0)) / 2, r * (Math.sin(a1) - Math.sin(a0)) / 2, 0};
            b.plate(mx, my, z0 + rise, across, new double[] {0, 0, rise}, 0.08, lit ? SLATE : SLATE_SHADE, SLATE_SHADE);
            // the bevel: a narrow face leaning back from the wall's top edge to the cut top
            double narrow = 1 - bevel / half * 0.5;
            b.plate(mx - nx * bevel * 0.5, my - ny * bevel * 0.5, z1 - bevel * 0.5,
                    new double[] {across[0] * narrow, across[1] * narrow, 0},
                    new double[] {-nx * bevel * 0.5, -ny * bevel * 0.5, bevel * 0.5}, 0.08, lit ? SLATE_LIT : SLATE,
                    SLATE);
        }
        double inner = half - bevel;
        b.plate(x, y, z1, new double[] {inner * Math.cos(turn), inner * Math.sin(turn), 0},
                new double[] {-inner * Math.sin(turn), inner * Math.cos(turn), 0}, 0.08, SLATE_TOP, SLATE_TOP);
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
