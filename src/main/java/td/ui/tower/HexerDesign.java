package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.MarkerLooks;
import td.ui.paint.TowerLooks;
import td.ui.render.MarkerLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * The Hexer's work, cut flat: a ball of violet glass held in brass claws on a dark stem. The first hex it owns tints the
 * glass, and a cast turns it the hex's colour for a beat; Backlash reddens the claws. On a shot the claws open. A
 * wider blast makes the glass bigger, a faster one the claws thicker, and with full bars two urns stand full of souls
 * beside it. The foot calls for a tier that waits.
 */
final class HexerDesign implements WorkDesign {

    /** The claws open while a shot has thrown them back past this. */
    private static final float OPEN_PAST = 0.25f;
    /** A cast turns the glass this far to the hex's colour. */
    private static final double CAST_TINT = 0.8;
    /** A full ability waiting fills the glass with a pale light this share of it wide. */
    private static final double CHARGED_CORE = 0.55;
    private static final double CALL_REACH = 0.18;
    /** A cast lights round the glass this far, and no further: wider, its glow lies over the claws. */
    private static final double CAST_REACH = 0.32;
    /** Blown glass, rounder than a cut stone, which would make a gem of it. */
    private static final int GLASS_SIDES = 12;
    /** The claws stand to the front at each side and one behind; none straight ahead, where it reads as a nose. */
    private static final double[] IN_FRONT = {Math.toRadians(30), Math.toRadians(150)};
    private static final double BEHIND = Math.toRadians(270);
    /** The tiers that give a bigger glass, thicker claws and the two urns. */
    private static final int WIDER_FROM = 2;
    private static final int FASTER_FROM = 3;

    private static final Color HEXER = TowerLooks.color(TowerLook.HEXER);
    private static final Color GLASS = BeingPainter.mix(HEXER, new Color(0x5a2ca0), 0.45);
    private static final Color DARK = new Color(0x4a4260);
    private static final Color SOUL = BeingPainter.mix(HEXER, Color.WHITE, 0.3);
    private static final Color CHARGED = new Color(0xf4eaff);
    private static final Color DOOM = MarkerLooks.color(MarkerLook.DOOM);
    private static final Color BLIGHT = MarkerLooks.color(MarkerLook.BLIGHT);
    private static final Color BACKLASH = MarkerLooks.color(MarkerLook.BACKLASH);
    private static final Color BACKLASH_BRASS = BeingPainter.mix(WorkFooting.BRASS, BACKLASH, 0.6);
    private static final double GLASS_TINT = 0.65;
    private static final double ASLEEP_GLASS = 0.35;

    private final WorkMarks<Integer> charged = new WorkMarks<>();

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

    /** Whether the claws are open, and the hex a cast flares the glass in, as one step. */
    @Override
    public int stepOf(TowerPose pose) {
        return (pose.recoil() > OPEN_PAST ? 1 : 0) + 2 * pose.beat();
    }

    private static int castOf(WorkPose pose) {
        return pose.step() / 2;
    }

    @Override
    public Work built(WorkPose pose) {
        Orb o = Orb.of(pose.tier());
        BeingSketch body = new BeingSketch();
        WorkFooting.lay(body, o.tier(), HEXER, HEXER);
        double k = o.k();
        WorkCut.post(body, 0, 0, o.z(), 0.17 * k, o.foot(), 0.11 * k, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, 0, 0, o.foot(), 0.05 * k, o.middle() - o.ball() * 0.9, 0.04 * k, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, 0, 0, o.foot(), 0.135 * k, o.foot() + 0.03, 0.12 * k, WorkCut.GREAT_SIDES, WorkFooting.BRASS);
        if (pose.great()) {
            for (int side = -1; side <= 1; side += 2) {
                urn(body, 0.3 * side, 0.14, o.z());
            }
        }
        boolean open = pose.step() % 2 > 0;
        boolean thick = o.tier() >= FASTER_FROM;
        boolean backlash = pose.has(TowerCue.HEX_BACKLASH);
        Color brass = backlash ? BACKLASH_BRASS : WorkFooting.BRASS;
        claw(body, o, BEHIND, open, thick, brass);
        BurstCut.bead(body, 0, 0, o.middle(), o.ball(), GLASS_SIDES, glassColour(pose));
        for (double a : IN_FRONT) {
            claw(body, o, a, open, thick, brass);
        }
        Lamp call = Lamp.call(0, 0.13 * k, o.z() + 0.04, CALL_REACH * k, WorkFooting.GOLD);
        return Work.of(WorkFooting.finished(body), WorkAnchors.topped(o.middle() + o.ball()),
                WorkFooting.footprint(o.tier())).withLamps(List.of(call));
    }

    /** A claw out of the foot at {@code a}, holding the glass from its side. */
    private static void claw(BeingSketch body, Orb o, double a, boolean open, boolean thick, Color brass) {
        double k = o.k();
        double r = (thick ? 0.055 : 0.026) * k;
        double cos = Math.cos(a);
        double sin = Math.sin(a);
        double root = 0.1 * k;
        double hug = o.ball() + r * 0.6;
        double tip = o.ball() * (open ? 1.2 : 0.8) + r * 0.6;
        BeingPoint from = new BeingPoint(root * cos, root * sin, o.foot() + 0.01);
        BeingPoint under = new BeingPoint(hug * 0.75 * cos, hug * 0.75 * sin, o.middle() - o.ball() * 0.7);
        BeingPoint side = new BeingPoint(hug * cos, hug * sin, o.middle() + o.ball() * 0.05);
        BeingPoint end = new BeingPoint(tip * cos, tip * sin, o.middle() + o.ball() * (open ? 0.55 : 0.62));
        WorkCut.bar(body, from, r, under, r, 4, brass);
        WorkCut.bar(body, under, r, side, r * 0.85, 4, brass);
        if (a != BEHIND) {
            // Seen from above, the far claw's tip would stand over the glass's crown as a stub.
            WorkCut.bar(body, side, r * 0.85, end, r * 0.5, 4, brass);
        }
    }

    /** An urn beside the glass, dark under a brass lip, full of souls' pale light to the brim. */
    private static void urn(BeingSketch body, double x, double y, double z) {
        WorkCut.post(body, x, y, z, 0.06, z + 0.04, 0.07, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, x, y, z + 0.04, 0.07, z + 0.15, 0.1, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, x, y, z + 0.15, 0.1, z + 0.23, 0.07, WorkCut.GREAT_SIDES, DARK);
        WorkCut.post(body, x, y, z + 0.23, 0.075, z + 0.255, 0.085, WorkCut.GREAT_SIDES, WorkFooting.BRASS);
        WorkCut.post(body, x, y, z + 0.255, 0.068, z + 0.257, 0.068, WorkCut.GREAT_SIDES, SOUL);
    }

    /** The colour of the glass: the cast hex's, its first hex's tint, or its own; dimmer asleep. */
    private static Color glassColour(WorkPose pose) {
        Color first = pose.has(TowerCue.HEX_DOOM) ? DOOM : pose.has(TowerCue.HEX_BLIGHT) ? BLIGHT : GLASS;
        Color glass = castOf(pose) > 0 ? BeingPainter.mix(GLASS, castColour(castOf(pose)), CAST_TINT)
                : BeingPainter.mix(GLASS, first, GLASS_TINT);
        return pose.stance() == WorkPose.Stance.ASLEEP ? BeingPainter.mix(glass, DARK, ASLEEP_GLASS) : glass;
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        Orb o = Orb.of(pose.tier());
        List<Lamp> lamps = new ArrayList<>(work.lamps());
        if (live.beat() > 0) {
            lamps.add(Lamp.glow(0, 0, o.middle(), CAST_REACH * o.k(), castColour(live.beat())).withFlame(Lamp.Flame.STEADY));
        }
        List<WorkMark> on = List.of();
        if (live.has(TowerCue.CHARGED)) {
            on = List.of(this.charged.of(o.tier(), HexerDesign::chargedBuilt));
            lamps.add(Lamp.glow(0, 0, o.middle(), 0.5, CHARGED).withFlame(Lamp.Flame.STEADY));
        }
        return WorkDress.of(on, lamps);
    }

    /** A full ability waiting: a pale light filling the glass of {@code tier}. */
    private static WorkMark chargedBuilt(int tier) {
        Orb o = Orb.of(tier);
        BeingSketch m = new BeingSketch();
        BurstCut.bead(m, 0, 0, o.middle(), o.ball() * CHARGED_CORE, CHARGED);
        return WorkMark.over(WorkFooting.finished(m));
    }

    /** The colour of the hex cast now, as its beat names it; the Hexer's own else. */
    private static Color castColour(int beat) {
        if (beat == BurstPoses.DOOM_CAST) {
            return DOOM;
        }
        if (beat == BurstPoses.BLIGHT_CAST) {
            return BLIGHT;
        }
        return beat == BurstPoses.BACKLASH_CAST ? BACKLASH : HEXER;
    }
}
