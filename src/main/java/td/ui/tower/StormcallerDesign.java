package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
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
 * The Stormcaller's coil, cut flat: wire of its blue wound round a copper core on an iron foot, a wide dish on it and
 * in the dish a ball of pale light. The ball shrinks white as it gathers and lets go in a flash. A wider blast makes the ball bigger, a faster
 * one the wire heavier, and with full bars two jars stand full beside it. Shockwave hangs a leaning hoop round the
 * ball, Thunderstrike raises a spike over it. The foot calls for a tier that waits. A spell full and waiting tints
 * the ball its colour and lights round it. Between waves the ball floats up off its neck and settles.
 */
final class StormcallerDesign implements WorkDesign {

    /**
     * The ball's size at each step of a shot: at rest, drawing in over the end of its reload and holding drawn in while
     * the shot waits, letting go in a flash larger than rest, settling back. One beat: it never returns to rest
     * between drawing in and letting go.
     */
    private static final double[] SIZES = {1, 0.93, 0.86, 0.78, 0.7, 1.12, 1.08, 1.05, 1.02};
    /** How much nearer the eye than the ball a tone on it lies, for how far it is off the ball's middle. */
    private static final double TONES_NEARER = 0.4;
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
    private static final double READY_REACH = 0.4;
    private static final int READY_STRENGTH = 200;
    /** Over that light, the ball itself is lit white this far past its size: a grey spell's light would dim it. */
    private static final double READY_BALL = 1.8;
    private static final double CALL_REACH = 0.18;
    /** The rod's tip is round: cut in eight, it reads as a bolt's head. */
    private static final int TIP_SIDES = 12;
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
    /** The dish is dark inside: near the ball's own tone, the two run into one round head at true size. */
    private static final Color DISH = BeingPainter.mix(STORMCALLER, Color.BLACK, 0.68);
    private static final Color LIGHT = new Color(0xe6ecff);
    private static final Color FULL = BeingPainter.mix(STORMCALLER, Color.WHITE, 0.25);
    private static final Color GLASS = BeingPainter.mix(STORMCALLER, IRON, 0.15);
    private static final double ASLEEP_BALL = 0.5;
    /** The dish's least width on a heavy coil and on a light one, how far it stands out past a wide coil, and its rim's breadth. */
    private static final double DISH_WIDE = 0.225;
    private static final double SMALL_DISH = 0.205;
    private static final double DISH_LIP = 0.02;
    private static final double DISH_RIM = 0.035;
    /**
     * Shockwave's hoop: how far clear of the dish it hangs, its breadth, how high it is, how far under the ball's middle
     * it hangs, how steeply its near side stands over its far one, so that the eye sees it narrow and it clears the
     * footing in the row above, and how steeply it slants across.
     */
    private static final double RING_CLEAR = 0.06;
    private static final double RING_WIDE = 0.042;
    private static final double RING_HIGH = 0.04;
    private static final double RING_LOW = 0.12;
    private static final double RING_LEANS = 0.7 / BeingPainter.LIFT;
    private static final double RING_SLANTS = 0.3 / BeingPainter.LIFT;
    /** The hoop is round: in eight, its narrow far ends are blunt blocks. */
    private static final int RING_SIDES = 20;
    /** A light coil is wound this much further up toward the ball: the dish over it hides a good part of so short a coil. */
    private static final double LIGHT_COIL_UP = 0.05;
    private static final int TURNS = 2;
    /** How much of a turn's height the wire rises across the front. */
    private static final double TURN_RISES = 0.5;
    private static final double WIRE_DEEP = 0.02;
    /** The front of the coil, as the eye sees it: this many of its eight sides, from this corner. */
    private static final int FRONT_SIDES = 5;
    private static final int FRONT_FROM = 4;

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
            double seat = foot + 0.34 + 0.07 * tall;
            double top = laid >= FASTER_FROM ? seat : seat + LIGHT_COIL_UP;
            double ball = (laid >= WIDER_FROM ? 0.15 : 0.125) * (k > 1 ? 1.08 : 1);
            return new Coil(laid, z, k, foot, top, seat + 0.075 + ball * 0.9, ball);
        }

        /** How wide the coil is wound: wider for a faster blast. */
        double coil() {
            return (this.tier >= FASTER_FROM ? 0.185 : 0.17) * this.k;
        }

        /** How much of a turn's height the wire is tall: heavier wire for a faster blast. */
        double wire() {
            return this.tier >= FASTER_FROM ? 0.55 : 0.36;
        }

        /** How wide the dish is that the ball rests in: wider than coil and ball, or the two read as a bulb in its socket. */
        double dish() {
            return Math.max(this.tier >= FASTER_FROM ? DISH_WIDE : SMALL_DISH, this.coil() + DISH_LIP);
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
        windings(body, c);
        double rim = c.top() + 0.04;
        double hollow = c.dish() - DISH_RIM;
        WorkCut.post(body, 0, 0, c.top(), c.dish(), rim, c.dish(), WorkCut.GREAT_SIDES, WINDING);
        WorkCut.post(body, 0, 0, rim, hollow, rim + 0.002, hollow, WorkCut.GREAT_SIDES, DISH);
        if (pose.has(TowerCue.SHOCKWAVE)) {
            ring(body, c);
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

    /**
     * The wire wound round the copper core: turns all as wide as each other, each rising across the front as a wound
     * wire does, the copper showing between them and the last closed under the dish; wider and heavier for a faster blast.
     */
    private static void windings(BeingSketch body, Coil c) {
        double r = c.coil();
        double core = r - WIRE_DEEP;
        double each = (c.top() - c.foot()) / (TURNS + TURN_RISES + c.wire());
        Band wire = new Band(core, r, each * c.wire());
        Band bare = new Band(core - WIRE_DEEP, core, each - wire.high());
        WorkCut.post(body, 0, 0, c.foot(), core, c.foot() + each * TURN_RISES, core, WorkCut.GREAT_SIDES, COPPER);
        for (int turn = 0; turn <= TURNS; turn++) {
            double from = c.foot() + each * turn;
            for (int side = 0; side < FRONT_SIDES; side++) {
                double low = from + each * TURN_RISES * side / FRONT_SIDES;
                double high = from + each * TURN_RISES * (side + 1) / FRONT_SIDES;
                band(body, FRONT_FROM - side, wire, low, high, WINDING);
                if (turn < TURNS) {
                    band(body, FRONT_FROM - side, bare, low + wire.high(), high + wire.high(), COPPER);
                }
            }
        }
    }

    /** A flat band round the coil's axis: from {@code in} out to {@code out}, {@code high} tall. */
    private record Band(double in, double out, double high) {
    }

    /** One of {@code band}'s eight sides: from {@code corner}, {@code low} up, to the corner before it, {@code next} up. */
    private static void band(BeingSketch body, int corner, Band band, double low, double next, Color color) {
        band(body, turnOf(corner), turnOf(corner - 1), band, low, next, color);
    }

    /** A straight piece of {@code band}: from {@code a} round the axis, {@code low} up, to {@code b}, {@code next} up. */
    private static void band(BeingSketch body, double a, double b, Band band, double low, double next, Color color) {
        double middle = (band.in() + band.out()) / 2;
        double[] from = at(a, middle, low);
        double[] to = at(b, middle, next);
        BeingPoint inside = new BeingPoint((from[0] + to[0]) / 2, (from[1] + to[1]) / 2, (low + next + band.high()) / 2);
        for (double r : new double[] {band.in(), band.out()}) {
            body.flatFacet(color, inside, List.of(at(a, r, low), at(b, r, next), at(b, r, next + band.high()),
                    at(a, r, low + band.high())));
        }
        body.flatFacet(color, inside, List.of(at(a, band.in(), low + band.high()), at(a, band.out(), low + band.high()),
                at(b, band.out(), next + band.high()), at(b, band.in(), next + band.high())));
    }

    /** The place at {@code a} round the coil's axis, {@code r} out and {@code z} up. */
    private static double[] at(double a, double r, double z) {
        return new double[] {r * Math.cos(a), r * Math.sin(a), z};
    }

    /** Where round the coil's axis the {@code corner}th of its eight corners stands. */
    private static double turnOf(int corner) {
        return 2 * Math.PI * (corner + 0.5) / WorkCut.GREAT_SIDES;
    }

    /** Shockwave: a hoop hung round the ball, clear of the ball, the coil under it and the jars. */
    private static void ring(BeingSketch body, Coil c) {
        double in = c.dish() + RING_CLEAR;
        Band hoop = new Band(in, in + RING_WIDE, RING_HIGH);
        double turn = 2 * Math.PI / RING_SIDES;
        for (int side = 0; side < RING_SIDES; side++) {
            band(body, turn * side, turn * (side + 1), hoop, hung(c, in, turn * side), hung(c, in, turn * (side + 1)),
                    STORMCALLER);
        }
    }

    /**
     * How high the hoop, {@code r} wide, hangs at {@code a}: it crosses before the ball low on it and passes behind
     * it, since a hoop the eye sees whole round the ball makes a target of the two.
     */
    private static double hung(Coil c, double r, double a) {
        return c.middle() - RING_LOW + r * (RING_LEANS * Math.sin(a) + RING_SLANTS * Math.cos(a));
    }

    /** A jar beside the coil on a copper foot, full of its light to the copper rim. */
    private static void jar(BeingSketch body, double x, double y, double z) {
        WorkCut.post(body, x, y, z, 0.085, z + 0.05, 0.085, WorkCut.GREAT_SIDES, COPPER);
        WorkCut.post(body, x, y, z + 0.05, 0.08, z + 0.25, 0.08, WorkCut.GREAT_SIDES, GLASS);
        WorkCut.post(body, x, y, z + 0.25, 0.088, z + 0.27, 0.088, WorkCut.GREAT_SIDES, COPPER);
        WorkCut.post(body, x, y, z + 0.27, 0.07, z + 0.272, 0.07, WorkCut.GREAT_SIDES, FULL);
    }

    /**
     * The ball of light in three round tones, {@code lift} over its place: dim asleep, white with a spell full and waiting (whose hue is its
     * glow, never the ball's: a grey spell would dim it), shrunk white as it gathers, white as it lets go.
     */
    private static void ball(BeingSketch body, Coil c, double lift, int phase, Optional<SpellLook> ready,
                             WorkPose.Stance stance) {
        Color resting = stance == WorkPose.Stance.ASLEEP ? BeingPainter.mix(LIGHT, STORMCALLER, ASLEEP_BALL)
                : ready.isPresent() ? Color.WHITE : LIGHT;
        Color light = phase == 0 ? resting : Color.WHITE;
        double z = c.middle() + lift;
        double r = c.ball() * SIZES[phase];
        body.lamp(0, 0, z, r, BeingPainter.mix(light, STORMCALLER, 0.5));
        tone(body, z, r, 0.1, 0.86, light);
        tone(body, z, r, 0.26, 0.5, BeingPainter.mix(light, Color.WHITE, 0.6));
    }

    /**
     * A round tone on the ball {@code r} wide at {@code z}, {@code size} of it, shown {@code off} of it toward the light
     * and laid nearer the eye by as much, so a lighter one lies over a darker.
     */
    private static void tone(BeingSketch body, double z, double r, double off, double size, Color color) {
        double nearer = off * TONES_NEARER;
        body.lamp(-off * r, nearer, z + (nearer + off * r) / BeingPainter.LIFT, r * size, color);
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
        BurstCut.bead(body, x, ROD_BACK, tip, 0.028 * c.k(), TIP_SIDES, casting ? Color.WHITE : FULL);
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        Coil c = Coil.of(pose.tier());
        List<Lamp> lamps = new ArrayList<>(work.lamps());
        int step = pose.step();
        if (pose.stance() == WorkPose.Stance.AWAKE && phaseOf(step) != LETTING_GO) {
            readyOf(step).ifPresent(spell -> {
                lamps.add(Lamp.glow(0, 0, c.middle(), READY_REACH * c.k(),
                        Lamp.strength(SpellLooks.color(spell), READY_STRENGTH)).withFlame(Lamp.Flame.STEADY));
                lamps.add(Lamp.glow(0, 0, c.middle(), c.ball() * SIZES[phaseOf(step)] * READY_BALL, Color.WHITE)
                        .withFlame(Lamp.Flame.STEADY));
            });
        }
        if (phaseOf(step) == LETTING_GO) {
            lamps.add(Lamp.glow(0, 0, c.middle(), LET_GO_REACH * c.k(), LET_GO_LIGHT).withFlame(Lamp.Flame.STEADY));
        }
        return WorkDress.of(List.of(), lamps);
    }
}
