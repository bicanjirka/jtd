package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SpellLooks;
import td.ui.paint.TowerLooks;
import td.ui.render.MarkerLook;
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
 * The Hexer's work, cut flat round a ball of see-through violet glass held in brass claws on a dark stem. The first
 * hex it owns curls in the glass as wisps of its colour, and between waves a mote circles in it. A spell full and
 * waiting tints the glass and lights round it, and a cast turns it the hex's colour for a beat; Backlash reddens the
 * claws, Choking Hexes closes them over the glass. On a shot the claws open. A
 * wider blast makes the glass bigger, a faster one the claws thicker, and with full bars two urns stand full of souls
 * beside it. The foot calls for a tier that waits.
 */
final class HexerDesign implements WorkDesign {

    /** The claws spring open with a shot, and settle half open while it has thrown them back past this. */
    private static final float OPEN_PAST = 0.5f;
    private static final float SETTLE_PAST = 0.15f;
    private static final int CLAW_STEPS = 3;
    /** A cast's hex rises into the glass over the first share of its beat and drains out from the second, in steps. */
    private static final float CAST_RISEN = 0.2f;
    private static final float CAST_DRAINS = 0.45f;
    private static final int CAST_LEVELS = 3;
    private static final int HEXES = 4;
    /** A cast turns the glass this far to the hex's colour. */
    private static final double CAST_TINT = 0.35;
    /** A spell full and waiting lightens the glass this far, and lights round it this far in its own colour. */
    private static final double READY_TINT = 0.6;
    private static final double READY_REACH = 0.3;
    private static final int READY_STRENGTH = 120;
    /**
     * A step's share of what it shows: how far the claws are open, and the hex a cast flares the glass in and how
     * strongly, for no spell ready or for each one.
     */
    private static final int MOMENTS = CLAW_STEPS * (1 + HEXES * CAST_LEVELS);
    private static final int SPELLS = SpellLook.values().length;
    /** The steps from this on are its movement between waves, one for each beat of it. */
    private static final int IDLE_FROM = MOMENTS * (SPELLS + 1);
    /** Between waves a mote circles this far out of the glass's middle, as a share of it, this big. */
    private static final double MOTE_RING = 0.55;
    private static final double MOTE_SIZE = 0.2;
    /** The glass is this opaque, and sorted this far nearer the eye than its middle, so what is in it shows under it. */
    private static final double GLASS_ALPHA = 0.5;
    /** The seat the glass rests in, as a share of the glass. */
    private static final double SEAT = 1.15;
    private static final double GLASS_AHEAD = 0.3;
    /** The hex curls in the glass as this many wisps, round a ring this share of it out, from this turn, this far. */
    private static final int WISPS = 3;
    private static final double WISP_RING = 0.56;
    private static final double WISP_FROM = 0.3;
    private static final double WISP_CURL = 1.25;
    private static final double CALL_REACH = 0.18;
    /** A cast lights round the glass this far, and no further: wider, its glow lies over the claws. */
    private static final double CAST_REACH = 0.32;
    /**
     * The claws stand to the front at each side: none straight ahead, where it reads as a nose, and none behind, which
     * the glass would show standing over its crown.
     */
    private static final double[] IN_FRONT = {Math.toRadians(30), Math.toRadians(150)};
    /** The tiers that give a bigger glass, thicker claws and the two urns. */
    private static final int WIDER_FROM = 2;
    private static final int FASTER_FROM = 3;

    private static final Color HEXER = TowerLooks.color(TowerLook.HEXER);
    private static final Color GLASS = BeingPainter.mix(HEXER, new Color(0x5a2ca0), 0.45);
    /** A lit glass is its own violet, brighter: toward white it greys. */
    private static final Color LIT_GLASS = BeingPainter.mix(HEXER, Color.WHITE, 0.2);
    private static final Color DARK = new Color(0x4a4260);
    private static final Color SOUL = BeingPainter.mix(HEXER, Color.WHITE, 0.3);
    private static final Color DOOM = MarkerLooks.color(MarkerLook.DOOM);
    /** A Doom curls in the glass darker than its colour: a demon's shadow, which stands out of the violet. */
    private static final Color DOOM_WISP = BeingPainter.mix(DOOM, new Color(0x120818), 0.65);
    private static final Color BLIGHT = MarkerLooks.color(MarkerLook.BLIGHT);
    private static final Color BACKLASH = MarkerLooks.color(MarkerLook.BACKLASH);
    private static final Color BACKLASH_BRASS = BeingPainter.mix(WorkFooting.BRASS, BACKLASH, 0.6);
    private static final double ASLEEP_GLASS = 0.35;

    /** The orb's measures at a tier, in cells: its footing's top, how thick, its foot's top, its glass's size and middle. */
    private record Orb(int tier, double z, double k, double foot, double ball, double middle) {

        static Orb of(int tier) {
            int laid = Math.max(1, tier);
            int tall = Math.max(1, Math.min(laid, WorkPose.TIERS - 2));
            double z = WorkFooting.top(laid);
            double k = WorkFooting.thick(laid);
            double foot = z + 0.08 + 0.05 * tall;
            double ball = (laid >= WIDER_FROM ? 0.19 : 0.16) * k;
            return new Orb(laid, z, k, foot, ball, foot + 0.1 + ball);
        }
    }

    /**
     * Whether the claws are open, the hex a cast flares the glass in and the spell it waits with, as one step; or its
     * movement between waves.
     */
    @Override
    public int stepOf(TowerPose pose) {
        if (pose.beat() >= BurstPoses.IDLE) {
            return IDLE_FROM + pose.beat() - BurstPoses.IDLE;
        }
        int claws = pose.recoil() > OPEN_PAST ? 2 : pose.recoil() > SETTLE_PAST ? 1 : 0;
        int cast = pose.beat() == 0 ? 0 : 1 + (pose.beat() - 1) * CAST_LEVELS + castLevel(pose.reload()) - 1;
        return claws + CLAW_STEPS * cast + MOMENTS * pose.ready().map(spell -> spell.ordinal() + 1).orElse(0);
    }

    /** How strongly a cast shows {@code progress} into its beat, 1 to {@link #CAST_LEVELS}. */
    private static int castLevel(float progress) {
        double strength = progress < CAST_RISEN ? progress / CAST_RISEN
                : progress < CAST_DRAINS ? 1 : (1 - progress) / (1 - CAST_DRAINS);
        return Math.max(1, Math.min(CAST_LEVELS, (int) Math.ceil(strength * CAST_LEVELS)));
    }

    /** How far the claws are open at {@code step}: 0 shut, 1 open. */
    private static double openAt(int step) {
        return step < IDLE_FROM ? step % CLAW_STEPS / (double) (CLAW_STEPS - 1) : 0;
    }

    /** The hex a cast flares the glass in at {@code step}, as its beat names it; 0 for none. */
    private static int castOf(int step) {
        int cast = step < IDLE_FROM ? step % MOMENTS / CLAW_STEPS : 0;
        return cast == 0 ? 0 : 1 + (cast - 1) / CAST_LEVELS;
    }

    /** How strongly the cast at {@code step} shows, 0..1. */
    private static double castShareOf(int step) {
        int cast = step < IDLE_FROM ? step % MOMENTS / CLAW_STEPS : 0;
        return cast == 0 ? 0 : (1 + (cast - 1) % CAST_LEVELS) / (double) CAST_LEVELS;
    }

    private static Optional<SpellLook> readyOf(int step) {
        return step < MOMENTS || step >= IDLE_FROM ? Optional.empty() : Optional.of(SpellLook.values()[step / MOMENTS - 1]);
    }

    @Override
    public Work built(WorkPose pose) {
        Orb o = Orb.of(pose.tier());
        BeingSketch body = new BeingSketch();
        WorkFooting.lay(body, o.tier(), HEXER, HEXER);
        double k = o.k();
        WorkCut.post(body, 0, 0, o.z(), 0.17 * k, o.foot(), 0.11 * k, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, 0, 0, o.foot(), 0.05 * k, o.middle() - o.ball() * 1.1, 0.04 * k, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, 0, 0, o.foot(), 0.135 * k, o.foot() + 0.03, 0.12 * k, WorkCut.GREAT_SIDES, WorkFooting.BRASS);
        // A dark seat under the glass: through it, the stem's end and the cup's rim below would read as an eye.
        WorkCut.post(body, 0, 0, o.middle() - o.ball() * 1.1, 0.06 * k, o.middle() - o.ball() * 0.7, o.ball() * SEAT,
                WorkCut.GREAT_SIDES, DARK);
        if (pose.great()) {
            for (int side = -1; side <= 1; side += 2) {
                urn(body, 0.3 * side, 0.14, o.z());
            }
        }
        int step = pose.step();
        Grip grip = new Grip(openAt(step), pose.has(TowerCue.CHOKING_HEXES), o.tier() >= FASTER_FROM,
                pose.has(TowerCue.HEX_BACKLASH) ? BACKLASH_BRASS : WorkFooting.BRASS);
        Color glass = glassColour(pose);
        hexOf(pose).ifPresent(hex -> wisps(body, o, asleep(pose, hex)));
        if (step >= IDLE_FROM) {
            mote(body, o, step - IDLE_FROM, hexOf(pose).map(hex -> BeingPainter.mix(hex, SOUL, 0.5)).orElse(SOUL));
        }
        body.glass(0, 0, o.middle(), o.ball(), glass, GLASS_ALPHA, GLASS_AHEAD);
        for (double a : IN_FRONT) {
            claw(body, o, a, grip);
        }
        Lamp call = Lamp.call(0, 0.13 * k, o.z() + 0.04, CALL_REACH * k, WorkFooting.GOLD);
        return Work.of(WorkFooting.finished(body), WorkAnchors.topped(o.middle() + o.ball()),
                WorkFooting.footprint(o.tier())).withLamps(List.of(call));
    }

    /**
     * How the claws hold the glass: thrown open by a shot, closed over its crown when every hex chokes, thick for a
     * faster blast, in {@code brass}.
     */
    private record Grip(double open, boolean choking, boolean thick, Color brass) {
    }

    /** A claw out of the foot at {@code a}, holding the glass from its side. */
    private static void claw(BeingSketch body, Orb o, double a, Grip grip) {
        double k = o.k();
        double r = (grip.thick() ? 0.055 : 0.026) * k;
        double cos = Math.cos(a);
        double sin = Math.sin(a);
        double root = 0.1 * k;
        double hug = o.ball() + r * 0.6;
        double rests = grip.choking() ? 0.42 : 0.8;
        double restsHigh = grip.choking() ? 0.95 : 0.62;
        double tip = o.ball() * (rests + (1.2 - rests) * grip.open()) + r * 0.6;
        double high = restsHigh + (0.55 - restsHigh) * grip.open();
        BeingPoint from = new BeingPoint(root * cos, root * sin, o.foot() + 0.01);
        BeingPoint under = new BeingPoint(hug * 0.75 * cos, hug * 0.75 * sin, o.middle() - o.ball() * 0.7);
        BeingPoint side = new BeingPoint(hug * cos, hug * sin, o.middle() + o.ball() * 0.05);
        BeingPoint end = new BeingPoint(tip * cos, tip * sin, o.middle() + o.ball() * high);
        WorkCut.bar(body, from, r, under, r, 4, grip.brass());
        WorkCut.bar(body, under, r, side, r * 0.85, 4, grip.brass());
        WorkCut.bar(body, side, r * 0.85, end, r * 0.5, 4, grip.brass());
    }

    /** Wisps of the hex curling round inside the glass. */
    private static void wisps(BeingSketch body, Orb o, Color color) {
        double ring = o.ball() * WISP_RING;
        for (int i = 0; i < WISPS; i++) {
            double a = WISP_FROM + 2 * Math.PI * i / WISPS;
            double b = a + WISP_CURL;
            double tilt = 0.8 * i + 0.4;
            body.flow(ring * Math.cos(a), ring * 0.7 * Math.sin(a), o.middle() + ring * 0.55 * Math.sin(a + tilt),
                    o.ball() * 0.2, ring * Math.cos(b), ring * 0.7 * Math.sin(b),
                    o.middle() + ring * 0.55 * Math.sin(b + tilt), o.ball() * 0.05, color);
        }
    }

    /** A mote circling inside the glass, at place {@code at} of its round. */
    private static void mote(BeingSketch body, Orb o, int at, Color color) {
        double a = 2 * Math.PI * at / BurstPoses.CIRCLE_STEPS;
        double ring = o.ball() * MOTE_RING;
        body.lamp(ring * Math.cos(a), ring * 0.7 * Math.sin(a), o.middle() + ring * 0.35 * Math.sin(a + 1),
                o.ball() * MOTE_SIZE, color);
    }

    /** The colour of the first hex it owns, which curls in the glass. */
    private static Optional<Color> hexOf(WorkPose pose) {
        return pose.has(TowerCue.HEX_DOOM) ? Optional.of(DOOM_WISP)
                : pose.has(TowerCue.HEX_BLIGHT) ? Optional.of(BLIGHT) : Optional.empty();
    }

    private static Color asleep(WorkPose pose, Color color) {
        return pose.stance() == WorkPose.Stance.ASLEEP ? BeingPainter.mix(color, DARK, ASLEEP_GLASS) : color;
    }

    /** An urn beside the glass, dark under a brass lip, full of souls' pale light to the brim. */
    private static void urn(BeingSketch body, double x, double y, double z) {
        WorkCut.post(body, x, y, z, 0.06, z + 0.04, 0.07, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, x, y, z + 0.04, 0.07, z + 0.15, 0.1, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, x, y, z + 0.15, 0.1, z + 0.23, 0.07, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, x, y, z + 0.23, 0.075, z + 0.255, 0.085, WorkCut.GREAT_SIDES, WorkFooting.BRASS);
        WorkCut.post(body, x, y, z + 0.255, 0.068, z + 0.257, 0.068, WorkCut.GREAT_SIDES, SOUL);
    }

    /**
     * The colour of the glass: its own, lighter with a spell full and waiting, leaning to the cast hex's; dimmer asleep.
     * A spell's hue is in its glow, never mixed into the glass: gold into violet makes brown.
     */
    private static Color glassColour(WorkPose pose) {
        int cast = castOf(pose.step());
        Color glass = cast > 0 ? BeingPainter.mix(GLASS, castColour(cast), CAST_TINT * castShareOf(pose.step()))
                : readyOf(pose.step()).isPresent() ? BeingPainter.mix(GLASS, LIT_GLASS, READY_TINT) : GLASS;
        return asleep(pose, glass);
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        Orb o = Orb.of(pose.tier());
        List<Lamp> lamps = new ArrayList<>(work.lamps());
        int cast = castOf(pose.step());
        if (cast > 0) {
            lamps.add(Lamp.glow(0, 0, o.middle(), CAST_REACH * o.k(),
                    Lamp.strength(castColour(cast), (int) (255 * castShareOf(pose.step())))).withFlame(Lamp.Flame.STEADY));
        } else if (pose.stance() == WorkPose.Stance.AWAKE) {
            readyOf(pose.step()).ifPresent(spell -> lamps.add(Lamp.glow(0, 0, o.middle(), READY_REACH * o.k(),
                    Lamp.strength(SpellLooks.color(spell), READY_STRENGTH)).withFlame(Lamp.Flame.STEADY)));
        }
        return WorkDress.of(List.of(), lamps);
    }

    /** The colour of the hex cast now, as its beat names it; the Hexer's own else. */
    private static Color castColour(int beat) {
        if (beat == BurstPoses.DOOM_CAST) {
            return DOOM;
        }
        if (beat == BurstPoses.BLIGHT_CAST) {
            return BLIGHT;
        }
        if (beat == BurstPoses.BACKLASH_CAST) {
            return BACKLASH;
        }
        return beat == BurstPoses.EFFIGY_CAST ? SpellLooks.color(SpellLook.EFFIGY) : HEXER;
    }
}
