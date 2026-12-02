package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.BeingStamps;
import td.ui.paint.TowerLooks;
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
 * The Sniper's work: a long rifle under a green hood on a tripod of wood, a ribbon streaming behind it, its scope's
 * lens a lit sliver set flush into the hood's flank along the barrel. The tripod is its body; the rifle is a head of
 * {@link #FACINGS} turns. Asleep the barrel hangs and the lens is dark. What the fight brings and takes away (the next
 * round, the lens's focus, the hunter's reticle, Frenzy) lies over the rifle as marks and lamps.
 */
final class SniperWorks implements WorkDesign {

    /** The rifle turns in this many steps. */
    static final int FACINGS = 64;
    /** Steady Aim stacks past this show nothing more: the second Deep Breath ring is the last. */
    private static final int RETICLE_STEPS = 12;
    private static final double NOTCH_WIDTH = 0.008;
    private static final double RETICLE_WIDTH = 0.008;
    static final int MOST_STACKS = 15;
    /** An executioner's notches on the hood stop at this many. */
    static final int MOST_NOTCHES = 5;
    /** Steady Aim from this many stacks shows as focus; each this many more adds a Deep Breath ring. */
    private static final int FOCUS_STACKS = 5;
    private static final int RING_STACKS = 5;
    private static final int RINGS = 2;
    /** The magazine holds this many rounds; the last is the Fourth Shot. */
    private static final int MAGAZINE_ROUNDS = 3;
    /** Past this many kept marks every one is dropped and built again as it is needed. */
    private static final int KEPT_MARKS = 512;

    private static final Color SNIPER = TowerLooks.color(TowerLook.SNIPER);
    private static final Color WOOD = new Color(0xb5845a);
    private static final Color WOOD_DARK = new Color(0x7a543c);
    private static final Color IRON = new Color(0x667084);
    private static final Color IRON_DARK = new Color(0x343944);
    private static final Color BARREL = BeingPainter.mix(SNIPER, IRON_DARK, 0.7);
    private static final Color KEEN_GOLD = new Color(0xffc838);
    private static final Color FOCUS_GREEN = new Color(0x9cff8a);
    private static final Color HUNT = new Color(0xff7850);
    private static final Color NOTCH = new Color(0xc02828);
    private static final Color LENS = new Color(0xe8ffd0);
    private static final Color DOOMED = new Color(0xff3030);
    private static final Color SILVER = new Color(0xe4f0ff);
    private static final Color HOLLOW = new Color(0xf09a40);
    private static final Color FOURTH_GLOW = new Color(0xfff0c8);
    private static final Color RIBBON = BeingPainter.mix(SNIPER, Color.WHITE, 0.22);
    private static final Color SASH = new Color(0x5a1418);
    private static final Color FRENZY = new Color(0xff4a3a);
    private static final Color SPARK = new Color(0xff6a3a);
    /** A lamp's colour carries how strong it burns at full wake, as its alpha. */
    private static final int FOCUS_STRENGTH = 255;
    private static final int RING_STRENGTH = 90;
    private static final int FOURTH_STRENGTH = 215;
    private static final int FRENZY_STRENGTH = 115;
    /** Each Steady Aim stack under focus lights the lens this much more toward white. */
    private static final double STACK_LIGHT = 0.12;
    /** The three rounds before the Fourth Shot wind the lens this far toward white. */
    private static final double WIND_UP = 0.75;
    private static final double ASLEEP_LENS = 0.55;
    private static final double JAMMED_LENS = 0.6;
    /** A Sniper jammed this hard has a dark lens. */
    private static final float JAMMED = 0.5f;
    /** A shot swells the hood this much while it has thrown the rifle back past this far. */
    private static final double HOOD_SWELL = 0.08;
    private static final float SWOLLEN_PAST = 0.35f;
    /** A shot that is the Fourth throws the head back this many times as far. */
    private static final double FOURTH_KICK = 2;
    /** Frenzy shakes the head this far along and across the barrel, in cells, on the wall clock. */
    private static final double SHAKE_ALONG = 0.025;
    private static final double SHAKE_ACROSS = 0.02;
    private static final double SHAKE_ALONG_RATE = 41;
    private static final double SHAKE_ACROSS_RATE = 33;
    /** A frenzied ribbon whips through its poses this many times a second. */
    private static final double WHIP_RATE = 9;
    private static final int SPARKS = 4;

    private final Map<MarkKey, WorkMark> marks = new ConcurrentHashMap<>();

    /** Which mark: the ribbon, the lens, a round, a line or a sign on the rifle. */
    private enum MarkKind {
        RIBBON,
        LENS,
        RETICLE,
        SILVER,
        HOLLOW,
        KEEN_LINE,
        FOURTH,
        MAGAZINE,
        NOTCHES,
        HOOD
    }

    /** A mark as it is kept: its kind, the rifle it lies on, and its variant (a colour, a pose). */
    private record MarkKey(MarkKind kind, int tier, WorkPose.Stance stance, boolean longBarrel, int variant) {

        /** {@code kind} of {@code variant} on the rifle {@code pose} shows. */
        static MarkKey of(MarkKind kind, WorkPose pose, int variant) {
            return new MarkKey(kind, pose.tier(), pose.stance(), pose.has(TowerCue.LONG_BARREL), variant);
        }
    }

    /** Which ribbon: its colour, and whether it is limp. */
    private enum Ribbon {
        PLAIN,
        SASH,
        FRENZY
    }

    /** The Sniper's line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.SNIPER, new SniperWorks());
    }

    /**
     * The rifle's measures at a tier in a stance, in cells, before the tier grows it: the footing's top, how thick its
     * masses are, how far the tier grows it, how high the rifle rides, how far the barrel hangs, and its reach.
     */
    private record Rifle(double z, double k, double g, double h, double droop, double reach, double tipZ) {

        static Rifle of(int tier, WorkPose.Stance stance, boolean longBarrel) {
            int tall = Math.min(tier, WorkPose.TIERS - 2);
            double z = WorkFooting.top(tier);
            double k = tier == WorkPose.TIERS - 1 ? 1.26 : 1;
            double sleep = stance == WorkPose.Stance.ASLEEP ? 1 : 0;
            double h = z + 0.3 + 0.05 * tall + 0.08 - 0.03 * sleep;
            double droop = 0.26 * sleep;
            double reach = 0.56 + 0.04 * tall + (longBarrel ? 0.12 : 0);
            return new Rifle(z, k, 1 + 0.08 * tall, h, droop, reach, h + 0.05 - droop);
        }

        static Rifle of(WorkPose pose) {
            return of(pose.tier(), pose.stance(), pose.has(TowerCue.LONG_BARREL));
        }

        double lensX() {
            return 0.05;
        }

        double lensY() {
            return 0.13 * this.k;
        }

        double lensZ() {
            return this.h + 0.1 * this.k - this.droop * 0.3;
        }

        /** A height on the rifle as the tier grows it. */
        double grown(double height) {
            return this.z + (height - this.z) * this.g;
        }
    }

    @Override
    public Work built(WorkPose pose) {
        Rifle rifle = Rifle.of(pose);
        int tier = pose.tier();
        return Work.of(body(tier, rifle), anchors(rifle), WorkFooting.footprint(tier))
                .withHead(head(pose, rifle), FACINGS);
    }

    /**
     * Where the magazine is: after the Fourth Shot the spent one drops out over the first part of the reload, and a
     * fresh one slides in; else in place.
     */
    private static int magazineStep(TowerPose live) {
        if (live.beat() != 0 || live.reload() >= 1f) {
            return 0;
        }
        return live.reload() < 0.4f ? 1 : live.reload() < 0.85f ? 2 : 0;
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        Rifle rifle = Rifle.of(pose);
        boolean frenzy = live.has(TowerCue.FRENZY);
        List<WorkMark> on = new ArrayList<>(4);
        on.add(this.mark(MarkKind.RIBBON, pose, ribbonVariant(pose, tower, frenzy)));
        if (pose.has(TowerCue.MAGAZINE)) {
            on.add(this.mark(MarkKind.MAGAZINE, pose, magazineStep(live)));
        }
        if (live.recoil() > SWOLLEN_PAST) {
            on.add(this.mark(MarkKind.HOOD, pose, 0));
        }
        if (pose.has(TowerCue.EXECUTIONER) && live.tally() > 0) {
            on.add(this.mark(MarkKind.NOTCHES, pose, Math.min(live.tally(), MOST_NOTCHES)));
        }
        Color lens = lensOf(pose, live, tower.life().drained(), tower.life().blinded());
        List<Lamp> lamps = new ArrayList<>(3);
        if (pose.stance() == WorkPose.Stance.AWAKE) {
            // A lens at rest is in the head's picture and casts no glow: a lamp costs a stamp a frame.
            if (!lens.equals(restingLens(pose.tier()))) {
                on.add(this.mark(MarkKind.LENS, pose, lens.getRGB() & 0xffffff | lensSize(live) << 24));
                lamps.add(Lamp.glow(rifle.lensX() * rifle.g, rifle.lensY() * rifle.g, rifle.grown(rifle.lensZ()),
                        Math.min(LampArt.MOST_REACH, lensReach(live) * rifle.k), lens).carried());
            }
            this.dressCues(on, lamps, pose, live, rifle);
        }
        if (frenzy) {
            sparks(lamps, rifle, tower.lifeSeconds());
        }
        double kick = pose.has(TowerCue.MAGAZINE) && live.beat() == 0 && live.reload() < 1f ? FOURTH_KICK : 1;
        double s = tower.lifeSeconds();
        return WorkDress.of(on, lamps).withKick(kick).withShake(
                frenzy ? SHAKE_ALONG * Math.sin(s * SHAKE_ALONG_RATE) : 0,
                frenzy ? SHAKE_ACROSS * Math.cos(s * SHAKE_ACROSS_RATE) : 0);
    }

    /** The marks and lamps of the cues an awake rifle holds now. */
    private void dressCues(List<WorkMark> on, List<Lamp> lamps, WorkPose pose, TowerPose live, Rifle rifle) {
        boolean longBarrel = pose.has(TowerCue.LONG_BARREL);
        if (live.has(TowerCue.HEADHUNTER)) {
            on.add(this.mark(MarkKind.RETICLE, pose, lensSize(live)));
        }
        if (live.has(TowerCue.SILVER_ROUND)) {
            on.add(this.mark(MarkKind.SILVER, pose, 0));
        }
        if (live.has(TowerCue.HOLLOW_POINT)) {
            on.add(this.mark(MarkKind.HOLLOW, pose, 0));
        }
        if (live.has(TowerCue.KEEN_FOCUS)) {
            on.add(this.mark(MarkKind.KEEN_LINE, pose, 0));
        }
        if (live.has(TowerCue.FOURTH_SHOT)) {
            on.add(this.mark(MarkKind.FOURTH, pose, 0));
            lamps.add(Lamp.glow((rifle.reach + 0.02) * rifle.g, 0, rifle.grown(rifle.tipZ + 0.01), 0.26,
                    strength(FOURTH_GLOW, FOURTH_STRENGTH)).withFlame(Lamp.Flame.STEADY).carried());
        }
        // Deeper breath widens one ring of light rather than adding one: each lamp is a stamp a frame.
        int rings = Math.clamp((live.stacks() - FOCUS_STACKS) / RING_STACKS, 0, RINGS);
        if (rings > 0) {
            lamps.add(Lamp.glow(rifle.lensX() * rifle.g, rifle.lensY() * rifle.g, rifle.grown(rifle.lensZ()),
                    (0.28 + 0.12 * rings) * rifle.k, strength(FOCUS_GREEN, RING_STRENGTH * rings))
                    .withFlame(Lamp.Flame.STEADY).carried());
        }
    }

    /** Frenzy's red sparks thrown off the shaking head, and its red glow. */
    private static void sparks(List<Lamp> lamps, Rifle rifle, float seconds) {
        double h = rifle.grown(rifle.h);
        lamps.add(Lamp.glow(-0.03 * rifle.g, 0, h + 0.06, 0.3, strength(FRENZY, FRENZY_STRENGTH))
                .withFlame(Lamp.Flame.STEADY).carried());
        for (int i = 0; i < SPARKS; i++) {
            double t = seconds * 3 + i * 1.7;
            double rise = t - Math.floor(t);
            double out = 0.16 + 0.08 * rise;
            lamps.add(Lamp.glow((-0.03 + out * Math.cos(i * 1.9)) * rifle.g, out * Math.sin(i * 1.9) * rifle.g,
                    h + 0.12 + 0.12 * rise, 0.035, SPARK).withFlame(Lamp.Flame.STEADY).carried());
        }
    }

    /** The ribbon: limp asleep; awake, streaming as far as the wind blows, whipping red in a frenzy. */
    private static int ribbonVariant(WorkPose pose, TowerSpriteDraw tower, boolean frenzy) {
        Ribbon colour = frenzy ? Ribbon.FRENZY : pose.has(TowerCue.EXECUTIONER) ? Ribbon.SASH : Ribbon.PLAIN;
        int streaming = frenzy ? (int) (tower.lifeSeconds() * WHIP_RATE) % BeingStamps.POSES
                : BeingStamps.leaning(tower.life().wind());
        return colour.ordinal() * BeingStamps.POSES + streaming;
    }

    /**
     * What the lens shows now: red on an enemy it can execute; else gold at a keen focus, green at focus, a step
     * whiter for each stack below it, wound toward white over the rounds before a Fourth Shot; dark while jammed or
     * blinded.
     */
    private static Color lensOf(WorkPose pose, TowerPose live, float drained, boolean blinded) {
        Color lens;
        if (live.has(TowerCue.EXECUTABLE)) {
            lens = DOOMED;
        } else if (live.has(TowerCue.KEEN_FOCUS)) {
            lens = KEEN_GOLD;
        } else if (live.stacks() >= FOCUS_STACKS) {
            lens = FOCUS_GREEN;
        } else {
            lens = BeingPainter.mix(restingLens(pose.tier()), Color.WHITE, STACK_LIGHT * live.stacks());
        }
        if (pose.has(TowerCue.MAGAZINE) && !live.has(TowerCue.EXECUTABLE)) {
            lens = BeingPainter.mix(lens, Color.WHITE, WIND_UP * Math.min(live.beat(), MAGAZINE_ROUNDS) / MAGAZINE_ROUNDS);
        }
        return drained >= JAMMED || blinded ? BeingPainter.mix(lens, Color.BLACK, JAMMED_LENS) : lens;
    }

    /** The lens as the head's picture holds it: dark asleep. */
    private static Color lensAtRest(int tier, WorkPose.Stance stance) {
        Color resting = restingLens(tier);
        return stance == WorkPose.Stance.ASLEEP ? BeingPainter.mix(resting, Color.BLACK, ASLEEP_LENS) : resting;
    }

    private static Color restingLens(int tier) {
        return tier >= WorkPose.TIERS - 2 ? WorkFooting.GOLD : LENS;
    }

    /** 2 for a keen lens, 1 for a focused one, 0 else. */
    private static int lensSize(TowerPose live) {
        return live.has(TowerCue.KEEN_FOCUS) ? 2 : live.stacks() >= FOCUS_STACKS ? 1 : 0;
    }

    private static double lensReach(TowerPose live) {
        return switch (lensSize(live)) {
            case 2 -> 0.32;
            case 1 -> 0.28;
            default -> 0.2;
        };
    }

    private static Color strength(Color colour, int alpha) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), alpha);
    }

    private WorkMark mark(MarkKind kind, WorkPose pose, int variant) {
        MarkKey key = MarkKey.of(kind, pose, variant);
        WorkMark kept = this.marks.get(key);
        if (kept != null) {
            return kept;
        }
        if (this.marks.size() > KEPT_MARKS) {
            this.marks.clear();
        }
        WorkMark built = built(key);
        WorkMark raced = this.marks.putIfAbsent(key, built);
        return raced != null ? raced : built;
    }

    private static WorkMark built(MarkKey key) {
        Rifle r = Rifle.of(key.tier(), key.stance(), key.longBarrel());
        BeingSketch m = new BeingSketch();
        switch (key.kind()) {
            case RIBBON -> {
                ribbon(m, r, key);
                return WorkMark.trailing(grown(m, r));
            }
            case LENS -> {
                int size = key.variant() >>> 24;
                double lensR = (size == 2 ? 0.07 : size == 1 ? 0.06 : 0.05) * r.k;
                lens(m, r, lensR, new Color(key.variant() & 0xffffff));
                if (size == 2) {
                    m.lamp(r.lensX() + 0.01, r.lensY() + 0.004, r.lensZ() + 0.002, lensR * 0.22, new Color(0x2a1a04));
                }
            }
            case RETICLE -> reticle(m, r, (key.variant() == 2 ? 0.07 : key.variant() == 1 ? 0.06 : 0.05) * r.k);
            case SILVER -> {
                m.limb(r.reach * 0.62, 0, r.h + 0.035 - r.droop * 0.62, 0.06 * r.k, r.reach, 0, r.tipZ, 0.056 * r.k, SILVER);
                m.lamp(r.reach - 0.08, 0, r.tipZ + 0.04, 0.018, Color.WHITE);
            }
            case HOLLOW -> m.limb(r.reach * 0.44, 0, r.h + 0.03 - r.droop * 0.44, 0.075 * r.k, r.reach * 0.6, 0,
                    r.h + 0.033 - r.droop * 0.6, 0.075 * r.k, HOLLOW);
            case KEEN_LINE -> m.flow(0.08, 0, r.h + 0.055, 0.012, r.reach - 0.04, 0, r.tipZ + 0.04, 0.009, KEEN_GOLD);
            case FOURTH -> m.lamp(r.reach + 0.02, 0, r.tipZ + 0.01, 0.045 * r.k, Color.WHITE);
            case MAGAZINE -> {
                magazine(m, r, key.variant(), key.tier());
                return WorkMark.trailing(grown(m, r));
            }
            case NOTCHES -> notches(m, r, key.variant());
            case HOOD -> {
                m.ball(-0.03, 0, r.h + 0.03, 0.165 * r.k * (1 + HOOD_SWELL), SNIPER);
                lens(m, r, 0.05 * r.k, lensAtRest(key.tier(), key.stance()));
            }
        }
        return WorkMark.over(grown(m, r));
    }

    private static Being grown(BeingSketch m, Rifle r) {
        return m.grow(0, r.g, r.z).shadow(WorkFooting.UNSHADOWED).done();
    }

    private static void ribbon(BeingSketch m, Rifle r, MarkKey key) {
        Ribbon colour = Ribbon.values()[key.variant() / BeingStamps.POSES];
        Color tone = switch (colour) {
            case PLAIN -> RIBBON;
            case SASH -> SASH;
            case FRENZY -> FRENZY;
        };
        if (key.stance() == WorkPose.Stance.ASLEEP) {
            m.limb(-0.12, 0, r.h + 0.04, 0.045 * r.k, -0.22, 0.02, r.h - 0.12, 0.03 * r.k, tone);
            return;
        }
        double stream = (key.variant() % BeingStamps.POSES) / (double) (BeingStamps.POSES - 1);
        double wave = (key.variant() % 2 == 0 ? 0.03 : -0.03) * (0.5 + stream);
        m.limb(-0.12, 0, r.h + 0.04, 0.045 * r.k, -0.27 - 0.13 * stream, wave, r.h - 0.08 + 0.06 * stream + wave,
                0.034 * r.k, tone);
    }

    private static void lens(BeingSketch m, Rifle r, double lensR, Color colour) {
        m.flow(r.lensX() - 0.045, r.lensY(), r.lensZ() + 0.01, lensR * 0.45, r.lensX() + 0.05, r.lensY(),
                r.lensZ() - 0.012, lensR * 0.38, colour);
    }

    /**
     * A hunter's reticle round the lens: a ring and a cross line, as flat lit strokes, since a kept picture is cropped
     * to its masses and a mark alone has none.
     */
    private static void reticle(BeingSketch m, Rifle r, double lensR) {
        double z = r.lensZ() + 0.01;
        double ring = lensR * 1.9;
        for (int i = 0; i < RETICLE_STEPS; i++) {
            double from = 2 * Math.PI * i / RETICLE_STEPS;
            double to = 2 * Math.PI * (i + 1) / RETICLE_STEPS;
            m.flow(r.lensX() + ring * Math.cos(from), r.lensY() + ring * Math.sin(from), z, RETICLE_WIDTH,
                    r.lensX() + ring * Math.cos(to), r.lensY() + ring * Math.sin(to), z, RETICLE_WIDTH, HUNT);
        }
        m.flow(r.lensX() - lensR * 2.6, r.lensY(), z, RETICLE_WIDTH * 0.75, r.lensX() + lensR * 2.6, r.lensY(), z,
                RETICLE_WIDTH * 0.75, HUNT);
    }

    /** The tripod on its footing: three wooden legs, braced at Tier IV. */
    private static Being body(int tier, Rifle r) {
        BeingSketch body = new BeingSketch();
        WorkFooting.lay(body, tier, SNIPER, SNIPER);
        int work = body.count();
        double tall = r.h - r.z - 0.08;
        if (r.droop > 0) {
            tall += 0.03;
        }
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(30 + 120 * i);
            body.limb(0.25 * r.k * Math.cos(a), 0.25 * r.k * Math.sin(a), r.z + 0.03, 0.05 * r.k, 0, 0, r.z + tall,
                    0.045 * r.k, WOOD);
        }
        if (tier == WorkPose.TIERS - 1) {
            body.lamp(0, 0, r.z + tall * 0.45, 0.13, WOOD_DARK);
        }
        return body.grow(work, r.g, r.z).shadow(WorkFooting.UNSHADOWED).done();
    }

    /** The rifle along {@code +x}: the barrel, the hood, the lens at rest and its trim; its magazine is a mark. */
    private static Being head(WorkPose pose, Rifle r) {
        BeingSketch head = new BeingSketch();
        head.limb(0.04, 0, r.h, 0.07 * r.k, r.reach, 0, r.tipZ, 0.043 * r.k, BARREL);
        head.ball(-0.03, 0, r.h + 0.03, 0.165 * r.k, SNIPER);
        if (pose.great()) {
            Color shoulder = BeingPainter.mix(SNIPER, IRON_DARK, 0.45);
            head.ball(-0.02, -0.17, r.h, 0.085, shoulder);
            head.ball(-0.02, 0.17, r.h, 0.085, shoulder);
        }
        lens(head, r, 0.05 * r.k, lensAtRest(pose.tier(), pose.stance()));
        if (pose.tier() >= 2) {
            head.ball(r.reach - 0.02, 0, r.tipZ, 0.058 * r.k, WorkFooting.trim(pose.tier()));
        }
        if (pose.great()) {
            head.ball(r.reach * 0.55, 0, r.h + 0.03 - r.droop * 0.5, 0.075, WorkFooting.GOLD);
        }
        return head.grow(0, r.g, r.z).shadow(WorkFooting.UNSHADOWED).done();
    }

    /** A tally of red notches on the hood, one for each enemy it has executed. */
    private static void notches(BeingSketch m, Rifle r, int count) {
        for (int i = 0; i < count; i++) {
            double nx = -0.1 + 0.045 * i;
            m.limb(nx, -0.155 * r.k, r.h, NOTCH_WIDTH, nx, -0.155 * r.k, r.h + 0.07, NOTCH_WIDTH, NOTCH);
        }
    }

    /** A box magazine under the barrel: in place, dropping out spent, or a fresh one sliding in. */
    private static void magazine(BeingSketch head, Rifle r, int step, int tier) {
        Color face = BeingPainter.mix(IRON, Color.WHITE, 0.3);
        switch (step) {
            case 1 -> {
                double fall = 0.3 * 0.6 * 0.6;
                head.block(0.23, 0.036, r.h - 0.2 - fall, r.h - 0.01 - fall, 0.06 * r.k, IRON, face);
            }
            case 2 -> head.block(0.2, 0, r.h - 0.27, r.h - 0.08, 0.06 * r.k, IRON, WorkFooting.trim(tier));
            default -> head.block(0.2, 0, r.h - 0.2, r.h - 0.01, 0.06 * r.k, IRON, face);
        }
    }

    private static WorkAnchors anchors(Rifle r) {
        return WorkAnchors.topped(r.grown(r.h + 0.03 + 0.165 * r.k))
                .withMuzzle(r.reach * r.g, r.grown(r.tipZ), r.grown(r.h))
                .withRecoil(0.08 * r.g);
    }
}
