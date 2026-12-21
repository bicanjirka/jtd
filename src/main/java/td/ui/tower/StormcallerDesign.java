package td.ui.tower;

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

/**
 * The Stormcaller's coil, cut flat: windings of its blue round a copper core on an iron foot, under a ball of pale
 * light. The ball shrinks white as it gathers and lets go in a flash. A wider blast makes the ball bigger, a faster
 * one the windings thicker, and with full bars two jars stand full beside it. Shockwave spreads a wide ring round the
 * coil, Thunderstrike raises a spike over it. The foot calls for a tier that waits. An Arc primed crawls round the
 * ball as jagged arcs; awake, a lone arc jumps from it now and then.
 */
final class StormcallerDesign implements WorkDesign {

    /** The ball is drawn in this many steps: at rest, gathering, letting go. */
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
    private static final double CALL_REACH = 0.18;
    /** A ball of light is round: cut in eight, it reads as a bolt's head. */
    private static final int BALL_SIDES = 12;
    /** Letting go lights round the ball this far, and no further: wider, its glow lies over the coil. */
    private static final double LET_GO_REACH = 0.3;
    /** The tiers that give a bigger ball, thicker windings and the two jars. */
    private static final int WIDER_FROM = 2;
    private static final int FASTER_FROM = 3;
    /** Thunderstrike's rod wears iron rings this far up it. */
    private static final double[] COLLARS = {0.15, 0.5};

    private static final Color STORMCALLER = TowerLooks.color(TowerLook.STORMCALLER);
    private static final Color COPPER = new Color(0xc98a52);
    private static final Color IRON = WorkMaterials.IRON_DARK;
    private static final Color WINDING = BeingPainter.mix(STORMCALLER, IRON, 0.3);
    private static final Color LIGHT = new Color(0xe6ecff);
    private static final Color FULL = BeingPainter.mix(STORMCALLER, Color.WHITE, 0.25);
    private static final Color GLASS = BeingPainter.mix(STORMCALLER, IRON, 0.15);
    private static final Color CHARGED = new Color(0xdfe6ff);
    private static final Color ARC = new Color(0xd8e6ff);
    private static final Color ARC_GLOW = Lamp.strength(new Color(0x9ab8ff), 128);
    private static final double ASLEEP_BALL = 0.5;
    /** A full ability waiting swells the ball white by this much. */
    private static final double CHARGED_BALL = 1.12;

    private final WorkMarks<ArcKey> marks = new WorkMarks<>();
    private final WorkMarks<Integer> charged = new WorkMarks<>();

    /**
     * The coil's measures at a tier, in cells: its footing's top, how thick, where its windings start and end, its
     * ball's middle and size.
     */
    private record Coil(int tier, double z, double k, double foot, double top, double middle, double ball) {

        static Coil of(int tier) {
            int laid = Math.max(1, tier);
            int tall = Math.max(1, Math.min(laid, WorkPose.TIERS - 2));
            double z = WorkFooting.top(laid);
            double k = WorkFooting.thick(laid);
            double foot = z + 0.08;
            double top = foot + 0.34 + 0.07 * tall;
            double ball = (laid >= WIDER_FROM ? 0.15 : 0.125) * (k > 1 ? 1.08 : 1);
            return new Coil(laid, z, k, foot, top, top + 0.075 + ball * 0.9, ball);
        }

        /** The forked rod's tip over the ball. */
        double tip() {
            return this.middle + this.ball + 0.55;
        }
    }

    /** Which arcs: how many crawl round the ball, in which pose, round the ball of which tier. */
    private record ArcKey(int tier, int arcs, int pose) {
    }

    @Override
    public int stepOf(TowerPose pose) {
        float reload = pose.reload();
        return reload < LET_GO_UNTIL ? LETTING_GO : reload >= GATHER_FROM && reload < 1f ? GATHERING : 0;
    }

    @Override
    public Work built(WorkPose pose) {
        Coil c = Coil.of(pose.tier());
        BeingSketch body = new BeingSketch();
        WorkFooting.lay(body, c.tier(), STORMCALLER, STORMCALLER);
        double k = c.k();
        WorkCut.post(body, 0, 0, c.z(), 0.19 * k, c.foot(), 0.17 * k, WorkCut.GREAT_SIDES, IRON);
        windings(body, c, c.tier() >= FASTER_FROM);
        WorkCut.post(body, 0, 0, c.top(), 0.1 * k, c.top() + 0.025, 0.085 * k, WorkCut.GREAT_SIDES, COPPER);
        if (pose.has(TowerCue.SHOCKWAVE)) {
            double ring = c.foot() + (c.top() - c.foot()) * 0.55;
            WorkCut.post(body, 0, 0, ring - 0.018, 0.29 * k, ring + 0.018, 0.29 * k, WorkCut.GREAT_SIDES, FULL);
            WorkCut.post(body, 0, 0, ring + 0.018, 0.21 * k, ring + 0.02, 0.21 * k, WorkCut.GREAT_SIDES, IRON);
        }
        WorkCut.post(body, 0, 0, c.top() + 0.03, 0.045 * k, c.middle() - c.ball() * 0.8, 0.03 * k, WorkCut.GREAT_SIDES,
                COPPER);
        if (pose.great()) {
            for (int side = -1; side <= 1; side += 2) {
                jar(body, 0.3 * side, 0.14, c.z());
            }
        }
        ball(body, c, pose.step(), pose.stance());
        if (pose.has(TowerCue.THUNDERSTRIKE)) {
            rod(body, c);
        }
        Lamp call = Lamp.call(0, 0.15 * k, c.z() + 0.04, CALL_REACH * k, WorkFooting.GOLD);
        return Work.of(WorkFooting.finished(body), WorkAnchors.topped(c.middle() + c.ball()),
                WorkFooting.footprint(c.tier())).withLamps(List.of(call));
    }

    /** The windings of its blue round the copper core, from the foot to the top; thicker for a faster blast. */
    private static void windings(BeingSketch body, Coil c, boolean thick) {
        double k = c.k();
        WorkCut.post(body, 0, 0, c.foot(), 0.09 * k, c.top(), 0.075 * k, WorkCut.GREAT_SIDES, COPPER);
        int turns = thick ? 4 : 5;
        double each = (c.top() - c.foot() - 0.02) / turns;
        double high = each * (thick ? 0.62 : 0.45);
        for (int i = 0; i < turns; i++) {
            double from = c.foot() + 0.02 + each * i;
            double share = i / (double) turns;
            double r = ((thick ? 0.19 : 0.145) - 0.035 * share) * k;
            WorkCut.post(body, 0, 0, from, r, from + high, r, WorkCut.GREAT_SIDES, WINDING);
        }
    }

    /** A jar beside the coil on a copper foot, full of its light to the copper rim. */
    private static void jar(BeingSketch body, double x, double y, double z) {
        WorkCut.post(body, x, y, z, 0.085, z + 0.05, 0.085, WorkCut.GREAT_SIDES, COPPER);
        WorkCut.post(body, x, y, z + 0.05, 0.08, z + 0.25, 0.08, WorkCut.GREAT_SIDES, GLASS);
        WorkCut.post(body, x, y, z + 0.25, 0.088, z + 0.27, 0.088, WorkCut.GREAT_SIDES, COPPER);
        WorkCut.post(body, x, y, z + 0.27, 0.07, z + 0.272, 0.07, WorkCut.GREAT_SIDES, FULL);
    }

    /** The ball of light: dim asleep, shrunk white as it gathers, white as it lets go. */
    private static void ball(BeingSketch body, Coil c, int phase, WorkPose.Stance stance) {
        Color resting = stance == WorkPose.Stance.ASLEEP ? BeingPainter.mix(LIGHT, STORMCALLER, ASLEEP_BALL) : LIGHT;
        BurstCut.bead(body, 0, 0, c.middle(), c.ball() * (phase == GATHERING ? GATHERED : 1), BALL_SIDES,
                phase == 0 ? resting : Color.WHITE);
    }

    /** Thunderstrike: an iron spike over the ball, ringed with copper. */
    private static void rod(BeingSketch body, Coil c) {
        double from = c.middle() + c.ball() * 0.9;
        double tip = c.tip();
        WorkCut.post(body, 0, 0, from, 0.04 * c.k(), tip, 0.006, WorkCut.SMALL_SIDES, IRON);
        for (double share : COLLARS) {
            double at = from + (tip - from) * share;
            double r = 0.04 * c.k() * (1 - share) + 0.016;
            WorkCut.post(body, 0, 0, at - 0.014, r, at + 0.014, r, WorkCut.SMALL_SIDES, COPPER);
        }
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        Coil c = Coil.of(pose.tier());
        List<Lamp> lamps = new ArrayList<>(work.lamps());
        List<WorkMark> on = new ArrayList<>(1);
        if (live.has(TowerCue.CHARGED)) {
            lamps.add(Lamp.glow(0, 0, c.middle(), 0.55 * c.k(), CHARGED).withFlame(Lamp.Flame.STEADY));
            if (pose.step() == 0) {
                on.add(this.charged.of(c.tier(), StormcallerDesign::chargedBuilt));
            }
        }
        if (pose.step() == LETTING_GO) {
            lamps.add(Lamp.glow(0, 0, c.middle(), LET_GO_REACH * c.k(), STORMCALLER).withFlame(Lamp.Flame.STEADY));
        }
        if (pose.stance() == WorkPose.Stance.AWAKE) {
            double s = tower.lifeSeconds();
            if (live.has(TowerCue.ARC_PRIMED)) {
                on.add(this.arcs(c, PRIMED_ARCS, (int) (s * ARC_RATE) % ARC_POSES));
                lamps.add(Lamp.glow(0, 0, c.middle(), 0.48, ARC_GLOW).withFlame(Lamp.Flame.STEADY));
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
        BurstCut.bead(m, 0, 0, c.middle(), c.ball() * CHARGED_BALL, BALL_SIDES, Color.WHITE);
        return WorkMark.over(WorkFooting.finished(m));
    }

    private WorkMark arcs(Coil c, int count, int arcPose) {
        return this.marks.of(new ArcKey(c.tier(), count, arcPose), StormcallerDesign::arcsBuilt);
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
                double[] at = {out * Math.cos(a), out * Math.sin(a), c.middle() + 0.06 * Math.sin(a * 1.7 + arc)};
                if (last.length > 0) {
                    m.flow(last[0], last[1], last[2], ARC_WIDTH, at[0], at[1], at[2], ARC_WIDTH, ARC);
                }
                last = at;
            }
        }
        return WorkMark.over(WorkFooting.finished(m));
    }
}
