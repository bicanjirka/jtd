package td.ui.tower;

import td.tower.ability.AbilityBar;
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
 * The Stormcaller's coil: a copper coil with blue collars under a ball of pale light, gold prongs turning round the
 * ball from Tier III. The Sparks it holds light its collars from the bottom, so the coil is its own meter. The ball
 * shrinks white as it gathers and lets go in a flash. Shockwave turns the collars into thin rings of light widening to
 * its foot; Thunderstrike sets a forked gold rod over the ball under a small pale storm. An Arc primed crawls round the
 * ball as jagged arcs; awake, a lone arc jumps from it now and then.
 */
final class StormcallerDesign implements WorkDesign {

    /** The prongs turn in this many steps. */
    static final int FACINGS = 32;
    /** The ball is drawn in this many steps: at rest, gathering, letting go. */
    private static final int PHASES = 3;
    private static final int GATHERING = 1;
    private static final int LETTING_GO = 2;
    /** It gathers over the last part of its reload and lets go over the first. */
    private static final float GATHER_FROM = 0.75f;
    private static final float LET_GO_UNTIL = 0.2f;
    private static final double GATHERED = 0.7;
    /** Arcs crawl round the ball in this many kept poses, this many a second; each runs through this many joints. */
    private static final int ARC_POSES = 6;
    private static final double ARC_RATE = 7;
    private static final int ARC_JOINTS = 7;
    private static final int PRIMED_ARCS = 3;
    private static final double ARC_WIDTH = 0.008;
    /** Awake, a lone arc jumps from the ball once in this many seconds, and shows for this long. */
    private static final double JUMP_SECONDS = 1.3;
    private static final double JUMP_SHOWS = 0.22;

    private static final Color STORMCALLER = TowerLooks.color(TowerLook.STORMCALLER);
    private static final Color COPPER = new Color(0xc98a52);
    private static final Color LIGHT = new Color(0xe6ecff);
    private static final Color LIT_COLLAR = BeingPainter.mix(STORMCALLER, Color.WHITE, 0.85);
    private static final Color RING = new Color(0xc8d4ff);
    private static final Color RING_HOLLOW = BeingPainter.mix(COPPER, new Color(0x2a2e48), 0.55);
    private static final Color RING_LIT = BeingPainter.mix(STORMCALLER, Color.WHITE, 0.35);
    private static final Color CHARGED = new Color(0xdfe6ff);
    private static final Color ARC = new Color(0xd8e6ff);
    private static final Color ARC_GLOW = BurstWorks.strength(new Color(0x9ab8ff), 128);
    private static final Color CLOUD = new Color(0x8e96b8);
    private static final double ASLEEP_BALL = 0.5;
    /** A full ability waiting swells the ball white by this much. */
    private static final double CHARGED_BALL = 1.12;
    /** The trim capping the coil under its ball, from Tier II. */
    private static final int TRIM_FROM = 2;

    private final Map<ArcKey, WorkMark> marks = BurstWorks.marks();
    private final Map<Integer, WorkMark> charged = BurstWorks.marks();

    /** The coil's measures at a tier, in cells: its footing's top, how thick, how tall, its ball's height and size. */
    private record Coil(int tier, double z, double k, int tall, double height, double top, double ball) {

        static Coil of(int tier) {
            int laid = Math.max(1, tier);
            int tall = Math.max(1, Math.min(laid, WorkPose.TIERS - 2));
            double z = WorkFooting.top(laid);
            double k = BurstWorks.thick(laid);
            double height = 0.36 + 0.1 * tall;
            return new Coil(laid, z, k, tall, height, z + height + 0.12 * k, (0.12 + 0.008 * tall) * k);
        }

        /** The forked rod's tip over the ball. */
        double tip() {
            return this.top + 0.48;
        }
    }

    /** Which arcs: how many crawl round the ball, in which pose, round the ball of which tier. */
    private record ArcKey(int tier, int arcs, int pose) {
    }

    @Override
    public int stepOf(TowerPose pose) {
        float reload = pose.reload();
        int phase = reload < LET_GO_UNTIL ? LETTING_GO : reload >= GATHER_FROM && reload < 1f ? GATHERING : 0;
        return Math.clamp(pose.stacks(), 0, AbilityBar.CAPACITY) * PHASES + phase;
    }

    @Override
    public Work built(WorkPose pose) {
        Coil c = Coil.of(pose.tier());
        BeingSketch body = new BeingSketch();
        WorkFooting.lay(body, c.tier(), STORMCALLER, STORMCALLER);
        body.drum(0, 0, c.z(), c.z() + c.height(), 0.16 * c.k(), 0.095 * c.k(), COPPER,
                BeingPainter.mix(COPPER, Color.WHITE, 0.2));
        int sparks = pose.step() / PHASES;
        if (pose.has(TowerCue.SHOCKWAVE)) {
            rings(body, c, sparks);
        } else {
            collars(body, c, sparks);
        }
        if (c.tier() >= TRIM_FROM) {
            double cap = c.z() + c.height();
            body.limb(0, 0, cap - 0.01, 0.1 * c.k(), 0, 0, cap + 0.012, 0.098 * c.k(), WorkFooting.trim(c.tier()));
        }
        ball(body, c, pose.step() % PHASES, pose.stance());
        if (pose.has(TowerCue.THUNDERSTRIKE)) {
            rod(body, c);
        }
        if (pose.great()) {
            for (int side = -1; side <= 1; side += 2) {
                body.limb(0.3 * side, 0.12, c.z(), 0.07, 0.3 * side, 0.12, c.z() + 0.22, 0.045, COPPER);
                body.lamp(0.3 * side, 0.12, c.z() + 0.3, 0.06, LIGHT);
            }
        }
        List<Lamp> lamps = new ArrayList<>(2);
        lamps.add(Lamp.glow(0, 0, c.top(), Math.min(0.28 * c.k(), BurstWorks.IDLE_REACH), STORMCALLER));
        if (pose.has(TowerCue.THUNDERSTRIKE)) {
            lamps.add(Lamp.glow(0, 0, c.tip() + 0.04, 0.26, STORMCALLER));
        }
        Work work = Work.of(BurstWorks.done(body), WorkAnchors.topped(c.top() + c.ball()),
                WorkFooting.footprint(c.tier())).withLamps(lamps);
        boolean storm = pose.has(TowerCue.SHOCKWAVE) || pose.has(TowerCue.THUNDERSTRIKE);
        return c.tier() >= WorkPose.TIERS - 2 && !storm ? work.withHead(prongs(c, pose.great()), FACINGS) : work;
    }

    /** How many of {@code count} rings a coil holding {@code sparks} lights from its foot. */
    private static int lit(int sparks, int count) {
        return sparks <= 0 ? 0 : Math.max(1, (int) Math.round(sparks * count / (double) AbilityBar.CAPACITY));
    }

    private static void collars(BeingSketch body, Coil c, int sparks) {
        int collars = 1 + c.tall();
        int lit = lit(sparks, collars);
        for (int i = 0; i < collars; i++) {
            double share = (i + 0.6) / (collars + 0.4);
            double r = (0.215 - 0.09 * share) * c.k();
            double level = c.z() + c.height() * share;
            body.limb(0, 0, level - 0.012, r, 0, 0, level + 0.012, r, i < lit ? LIT_COLLAR : STORMCALLER);
        }
    }

    /** Shockwave's coil: more and thinner rings of light, widening toward its foot. */
    private static void rings(BeingSketch body, Coil c, int sparks) {
        int rings = 3 + c.tall();
        int lit = lit(sparks, rings);
        for (int i = 0; i < rings; i++) {
            double share = (i + 0.4) / (rings + 0.1);
            double r = (0.29 - 0.17 * share) * c.k();
            double level = c.z() + c.height() * share;
            Color rim = i < lit ? Color.WHITE : BeingPainter.mix(RING, STORMCALLER, 0.25 * (i % 2));
            body.limb(0, 0, level - 0.008, r, 0, 0, level + 0.008, r, rim);
            body.lamp(0, 0, level + 0.009, r - 0.024 * c.k(), i < lit ? RING_LIT : RING_HOLLOW);
        }
    }

    /** The ball of light: dim asleep, shrunk white as it gathers, swollen white as it lets go. */
    private static void ball(BeingSketch body, Coil c, int phase, WorkPose.Stance stance) {
        Color resting = stance == WorkPose.Stance.ASLEEP ? BeingPainter.mix(LIGHT, STORMCALLER, ASLEEP_BALL) : LIGHT;
        body.lamp(0, 0, c.top(), c.ball() * (phase == GATHERING ? GATHERED : 1), phase == 0 ? resting : Color.WHITE);
        if (phase == LETTING_GO) {
            body.lamp(0, 0, c.top(), 0.2 * c.k(), Color.WHITE);
        }
    }

    /** Thunderstrike: a gold rod over the ball, forked at its tip, under a small pale storm lit blue from below. */
    private static void rod(BeingSketch body, Coil c) {
        double tip = c.tip();
        body.limb(0, 0, c.top() + 0.06 * c.k(), 0.055 * c.k(), 0, 0, tip, 0.018, WorkFooting.GOLD);
        for (int side = -1; side <= 1; side += 2) {
            body.limb(0, 0, tip - 0.2, 0.03, 0.15 * side, 0, tip - 0.02, 0.012, WorkFooting.GOLD);
        }
        body.lamp(0, 0, tip + 0.04, 0.05 * c.k(), LIGHT);
        double cloud = tip + 0.22;
        body.lamp(0, 0.03, cloud - 0.1, 0.15 * c.k(), BeingPainter.mix(STORMCALLER, Color.WHITE, 0.35));
        body.ball(-0.11, 0, cloud, 0.085 * c.k(), CLOUD);
        body.ball(0.1, 0.01, cloud - 0.01, 0.08 * c.k(), CLOUD);
        body.ball(0, -0.01, cloud + 0.04, 0.11 * c.k(), BeingPainter.mix(CLOUD, Color.WHITE, 0.25));
    }

    /** The gold prongs round the ball, three or four, built along {@code +x}: the head that turns. */
    private static Being prongs(Coil c, boolean great) {
        BeingSketch head = new BeingSketch();
        int prongs = great ? 4 : 3;
        for (int i = 0; i < prongs; i++) {
            double a = Math.toRadians(90 + 360.0 * i / prongs);
            head.ball(0.25 * c.k() * Math.cos(a), 0.25 * c.k() * Math.sin(a), c.top() - 0.05, 0.045 * c.k(),
                    WorkFooting.GOLD);
        }
        return BurstWorks.done(head);
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        Coil c = Coil.of(pose.tier());
        List<Lamp> lamps = new ArrayList<>(work.lamps());
        List<WorkMark> on = new ArrayList<>(1);
        Lamp ball = lamps.getFirst();
        if (live.has(TowerCue.CHARGED)) {
            ball = ball.lit(CHARGED, 0.55 * c.k()).withFlame(Lamp.Flame.STEADY);
            if (pose.step() % PHASES == 0) {
                on.add(BurstWorks.kept(this.charged, c.tier(), StormcallerDesign::chargedBuilt));
            }
        }
        if (pose.step() % PHASES == LETTING_GO) {
            ball = ball.lit(STORMCALLER, LampArt.MOST_REACH);
        }
        lamps.set(0, ball);
        if (pose.stance() == WorkPose.Stance.AWAKE) {
            double s = tower.lifeSeconds();
            if (live.has(TowerCue.ARC_PRIMED)) {
                on.add(this.arcs(c, PRIMED_ARCS, (int) (s * ARC_RATE) % ARC_POSES));
                lamps.add(Lamp.glow(0, 0, c.top(), 0.48, ARC_GLOW).withFlame(Lamp.Flame.STEADY));
            } else if (s % JUMP_SECONDS < JUMP_SHOWS) {
                on.add(this.arcs(c, 1, (int) (s / JUMP_SECONDS) % ARC_POSES));
            }
        }
        return WorkDress.of(on, lamps);
    }

    /** A full ability waiting: the ball of {@code tier} swollen white. */
    private static WorkMark chargedBuilt(int tier) {
        Coil c = Coil.of(tier);
        BeingSketch m = new BeingSketch();
        m.lamp(0, 0, c.top(), c.ball() * CHARGED_BALL, Color.WHITE);
        return WorkMark.over(BurstWorks.done(m));
    }

    private WorkMark arcs(Coil c, int count, int arcPose) {
        return BurstWorks.kept(this.marks, new ArcKey(c.tier(), count, arcPose), StormcallerDesign::arcsBuilt);
    }

    /** Jagged arcs of light crawling round the ball, as lit bars, since a kept picture is cropped to its masses. */
    private static WorkMark arcsBuilt(ArcKey key) {
        Coil c = Coil.of(key.tier());
        BeingSketch m = new BeingSketch();
        double turn = 2 * Math.PI * key.pose() / ARC_POSES;
        for (int arc = 0; arc < key.arcs(); arc++) {
            double[] last = {};
            for (int i = 0; i < ARC_JOINTS; i++) {
                double a = turn + arc * 2.1 + i * 0.32;
                double out = (0.17 + 0.04 * (i % 2)) * c.k();
                double[] at = {out * Math.cos(a), out * Math.sin(a), c.top() + 0.06 * Math.sin(a * 1.7 + arc)};
                if (last.length > 0) {
                    m.flow(last[0], last[1], last[2], ARC_WIDTH, at[0], at[1], at[2], ARC_WIDTH, ARC);
                }
                last = at;
            }
        }
        return WorkMark.over(BurstWorks.done(m));
    }
}
