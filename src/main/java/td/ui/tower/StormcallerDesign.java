package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.paint.SpellLooks;
import td.ui.paint.TowerLooks;
import td.ui.render.SpellLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Stormcaller's coil, cut flat: windings of its blue round a copper core on an iron foot, under a ball of pale
 * light. The ball shrinks white as it gathers and lets go in a flash. A wider blast makes the ball bigger, a faster
 * one the windings thicker, and with full bars two jars stand full beside it. Shockwave spreads a wide ring round the
 * coil, Thunderstrike raises a spike over it. The foot calls for a tier that waits. A spell full and waiting tints
 * the ball its colour and lights round it. Between waves the ball floats up off its neck and settles.
 */
final class StormcallerDesign implements WorkDesign {

    /**
     * The ball's size at each step of a shot: at rest, drawing in over the end of its reload and holding drawn in while
     * the shot waits, letting go in a flash larger than rest, settling back. One beat: it never returns to rest
     * between drawing in and letting go.
     */
    private static final double[] SIZES = {1, 0.93, 0.86, 0.78, 0.7, 1.12, 1.08, 1.05, 1.02};
    private static final int GATHER_STEPS = 4;
    private static final int LETTING_GO = 1 + GATHER_STEPS;
    private static final int SETTLE_STEPS = 3;
    /** It draws in over the last part of its reload, lets go at its start and settles until this far into it. */
    private static final float GATHER_FROM = 0.7f;
    private static final float LET_GO_UNTIL = 0.06f;
    private static final float SETTLED_AT = 0.25f;
    /** A step's share of what it shows: its place in a shot, for no spell ready or for each one. */
    private static final int PHASES = SIZES.length;
    private static final int SPELLS = SpellLook.values().length;
    /** The steps of a fight, for each place in a shot and spell waiting; as many again while a storm is cast. */
    private static final int FIGHT = PHASES * (SPELLS + 1);
    /** The steps from this on are its movement between waves, one for each beat of it. */
    private static final int IDLE_FROM = 2 * FIGHT;
    /** Between waves the ball floats this far over its neck at the top of its rise. */
    private static final double FLOATS = 0.1;
    /** A spell full and waiting lights round the ball this far, in its colour. */
    private static final double READY_REACH = 0.34;
    private static final int READY_STRENGTH = 200;
    private static final double CALL_REACH = 0.18;
    /** A ball of light is round: cut in eight, it reads as a bolt's head. */
    private static final int BALL_SIDES = 12;
    /** Letting go lights round the ball this far, and no further: wider, its glow lies over the coil. */
    private static final double LET_GO_REACH = 0.3;
    /** The tiers that give a bigger ball, thicker windings and the two jars. */
    private static final int WIDER_FROM = 2;
    private static final int FASTER_FROM = 3;
    /** Thunderstrike's rod wears iron rings this far up it. */
    private static final double[] COLLARS = {0.3, 0.65};
    /** How far the rod stands from the ball's side, and behind it. */
    private static final double ROD_ASIDE = 0.07;
    private static final double ROD_BACK = -0.04;

    private static final Color STORMCALLER = TowerLooks.color(TowerLook.STORMCALLER);
    /** The flash as it lets go is near white: a glow in the coil's blue over the ball reads darker than the ball. */
    private static final Color LET_GO_LIGHT = BeingPainter.mix(STORMCALLER, Color.WHITE, 0.6);
    private static final Color COPPER = new Color(0xc98a52);
    private static final Color ROD = BeingPainter.mix(COPPER, Color.WHITE, 0.25);
    private static final Color IRON = WorkMaterials.IRON_DARK;
    private static final Color WINDING = BeingPainter.mix(STORMCALLER, IRON, 0.3);
    private static final Color LIGHT = new Color(0xe6ecff);
    private static final Color FULL = BeingPainter.mix(STORMCALLER, Color.WHITE, 0.25);
    private static final Color GLASS = BeingPainter.mix(STORMCALLER, IRON, 0.15);
    private static final double ASLEEP_BALL = 0.5;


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

        /** The rod's tip, over the ball. */
        double tip() {
            return this.middle + this.ball + 0.3;
        }
    }

    /** What the ball shows, as one step: where it stands in its reload and the spell it waits with, or its movement. */
    @Override
    public int stepOf(TowerPose pose) {
        if (pose.beat() >= BurstPoses.IDLE) {
            return IDLE_FROM + pose.beat() - BurstPoses.IDLE;
        }
        // A cast's beat carries its progress as the reload: it lets go and settles, and never draws in at its end.
        int phase = pose.beat() > 0 && pose.reload() >= SETTLED_AT ? 0 : phaseAt(pose.reload());
        return phase + PHASES * pose.ready().map(spell -> spell.ordinal() + 1).orElse(0)
                + (pose.beat() > 0 ? FIGHT : 0);
    }

    /** Whether a storm is being cast at {@code step}. */
    private static boolean castingAt(int step) {
        return step >= FIGHT && step < IDLE_FROM;
    }

    private static int phaseAt(float reload) {
        if (reload < LET_GO_UNTIL) {
            return LETTING_GO;
        }
        if (reload < SETTLED_AT) {
            return LETTING_GO + 1 + Math.min(SETTLE_STEPS - 1,
                    (int) ((reload - LET_GO_UNTIL) / (SETTLED_AT - LET_GO_UNTIL) * SETTLE_STEPS));
        }
        if (reload < GATHER_FROM) {
            return 0;
        }
        return 1 + Math.min(GATHER_STEPS - 1, (int) ((reload - GATHER_FROM) / (1 - GATHER_FROM) * GATHER_STEPS));
    }

    private static int phaseOf(int step) {
        return step >= IDLE_FROM ? 0 : step % PHASES;
    }

    /** The spell the ball waits with at {@code step}, if any. */
    private static Optional<SpellLook> readyOf(int step) {
        int spell = step >= IDLE_FROM ? 0 : step % FIGHT / PHASES;
        return spell == 0 ? Optional.empty() : Optional.of(SpellLook.values()[spell - 1]);
    }

    /** How far into its movement between waves {@code step} is, 0..1; 0 for a step of the fight. */
    private static double idleOf(int step) {
        return step >= IDLE_FROM ? (step - IDLE_FROM) / (double) (BurstPoses.FLOAT_STEPS - 1) : 0;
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
        int step = pose.step();
        double lift = FLOATS * idleOf(step);
        ball(body, c, lift, phaseOf(step), readyOf(step), pose.stance());
        if (pose.has(TowerCue.THUNDERSTRIKE)) {
            rod(body, c, castingAt(step));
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

    /**
     * The ball of light, {@code lift} over its place: dim asleep, white with a spell full and waiting (whose hue is its
     * glow, never the ball's: a grey spell would dim it), shrunk white as it gathers, white as it lets go.
     */
    private static void ball(BeingSketch body, Coil c, double lift, int phase, Optional<SpellLook> ready,
                             WorkPose.Stance stance) {
        Color resting = stance == WorkPose.Stance.ASLEEP ? BeingPainter.mix(LIGHT, STORMCALLER, ASLEEP_BALL)
                : ready.isPresent() ? Color.WHITE : LIGHT;
        BurstCut.bead(body, 0, 0, c.middle() + lift, c.ball() * SIZES[phase], BALL_SIDES,
                phase == 0 ? resting : Color.WHITE);
    }

    /**
     * Thunderstrike: a copper rod raised beside the ball, past it, ringed pale, its tip lit white while the sky answers.
     * It stands apart from the ball so that neither cuts the other.
     */
    private static void rod(BeingSketch body, Coil c, boolean casting) {
        double x = -(c.ball() + ROD_ASIDE) * c.k();
        double from = c.top() + 0.02;
        double tip = c.tip();
        WorkCut.post(body, x, ROD_BACK, from, 0.032 * c.k(), tip, 0.014 * c.k(), WorkCut.SMALL_SIDES, ROD);
        for (double share : COLLARS) {
            double at = from + (tip - from) * share;
            double r = 0.032 * c.k() * (1 - share) + 0.02 * c.k();
            WorkCut.post(body, x, ROD_BACK, at - 0.014, r, at + 0.014, r, WorkCut.SMALL_SIDES, FULL);
        }
        BurstCut.bead(body, x, ROD_BACK, tip, 0.028 * c.k(), BALL_SIDES, casting ? Color.WHITE : FULL);
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        Coil c = Coil.of(pose.tier());
        List<Lamp> lamps = new ArrayList<>(work.lamps());
        int step = pose.step();
        if (pose.stance() == WorkPose.Stance.AWAKE && phaseOf(step) != LETTING_GO) {
            readyOf(step).ifPresent(spell -> lamps.add(Lamp.glow(0, 0, c.middle(), READY_REACH * c.k(),
                    Lamp.strength(SpellLooks.color(spell), READY_STRENGTH)).withFlame(Lamp.Flame.STEADY)));
        }
        if (phaseOf(step) == LETTING_GO) {
            lamps.add(Lamp.glow(0, 0, c.middle(), LET_GO_REACH * c.k(), LET_GO_LIGHT).withFlame(Lamp.Flame.STEADY));
        }
        return WorkDress.of(List.of(), lamps);
    }
}
