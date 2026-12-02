package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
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
import java.util.Map;

/**
 * The Hexer's work: a ball of violet glass in brass claws on a dark drum, a mote turning inside it. The hexes it owns
 * flow in the glass as wisps of their colours, tinting it, and turn with it; Backlash threads rose wisps the other way
 * and lights the claws' tips rose. Each Soul it holds is one more mote in the glass. On a shot or a cast the claws
 * open and the glass flares, in the cast hex's colour for a cast.
 */
final class HexerDesign implements WorkDesign {

    /** The glass, with the hexes flowing in it, turns in this many steps. */
    static final int FACINGS = 32;
    /** A cast's beat names the hex the glass flares in. */
    static final int DOOM_CAST = 1;
    static final int BLIGHT_CAST = 2;
    static final int BACKLASH_CAST = 3;
    /** The claws open while a shot has thrown them back past this. */
    private static final float OPEN_PAST = 0.25f;
    private static final int WISPS = 3;
    /** Motes circle the glass this fast, in radians a second, this far out of its middle as a share of it. */
    private static final double MOTE_TURN = 1.3;
    private static final double MOTE_RING = 0.5;
    private static final double MOTE_REACH = 0.08;
    private static final int CANDLES = 5;
    private static final double CANDLE_GLOW = 0.1;
    private static final double CANDLE_ALPHA = 0.4;
    /** A cast turns the glass this far to the hex's colour. */
    private static final double CAST_TINT = 0.8;
    /** A full ability waiting fills the glass with a pale light this share of it wide. */
    private static final double CHARGED_CORE = 0.55;

    private static final Color HEXER = TowerLooks.color(TowerLook.HEXER);
    private static final Color DARK = new Color(0x5a5072);
    private static final Color MOTE = new Color(0xf0dcff);
    private static final Color SOUL = new Color(0xfff4ff);
    private static final Color CHARGED = new Color(0xf4eaff);
    private static final Color DOOM = MarkerLooks.color(MarkerLook.DOOM);
    private static final Color BLIGHT = MarkerLooks.color(MarkerLook.BLIGHT);
    private static final Color BACKLASH = MarkerLooks.color(MarkerLook.BACKLASH);
    private static final double GLASS_TINT = 0.6;
    private static final double GLASS_ALPHA = 0.42;
    private static final double GLASS_AHEAD = 0.3;
    private static final double ASLEEP_MOTE = 0.45;

    private final Map<Integer, WorkMark> charged = BurstWorks.marks();

    /** The orb's measures at a tier, in cells: its footing's top, how thick, its drum's height, its ball and top. */
    private record Orb(int tier, double z, double k, double height, double ball, double top) {

        static Orb of(int tier) {
            int laid = Math.max(1, tier);
            int tall = Math.max(1, Math.min(laid, WorkPose.TIERS - 2));
            double z = WorkFooting.top(laid);
            double k = BurstWorks.thick(laid);
            double height = 0.14 + 0.07 * tall;
            double ball = (0.19 + 0.008 * tall) * k;
            return new Orb(laid, z, k, height, ball, z + height + ball + 0.03);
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
        body.drum(0, 0, o.z(), o.z() + o.height(), 0.15 * o.k(), 0.12 * o.k(), DARK,
                BeingPainter.mix(DARK, Color.WHITE, 0.16));
        int claws = pose.great() ? 4 : 3;
        double open = pose.step() % 2;
        Color trim = WorkFooting.trim(o.tier());
        for (int i = 0; i < claws; i++) {
            double a = Math.toRadians(90 + 360.0 * i / claws);
            double reach = (o.ball() + 0.02) * (1 + 0.35 * open);
            body.limb(0.12 * o.k() * Math.cos(a), 0.12 * o.k() * Math.sin(a), o.z() + o.height(), 0.048 * o.k(),
                    reach * Math.cos(a), reach * Math.sin(a), o.top() - 0.02 - 0.05 * open, 0.028 * o.k(), trim);
            if (pose.has(TowerCue.HEX_BACKLASH)) {
                body.lamp((o.ball() + 0.03) * Math.cos(a), (o.ball() + 0.03) * Math.sin(a), o.top() + 0.01,
                        0.036 * o.k(), BACKLASH);
            }
        }
        if (pose.great()) {
            for (int i = 0; i < CANDLES; i++) {
                double a = Math.toRadians(54 + 360.0 * i / CANDLES);
                body.lamp(0.32 * Math.cos(a), 0.32 * Math.sin(a), o.z() + 0.04, 0.035, MOTE);
                body.halo(0.32 * Math.cos(a), 0.32 * Math.sin(a), o.z() + 0.04, CANDLE_GLOW, HEXER, CANDLE_ALPHA);
            }
        }
        List<Color> hexes = hexes(pose);
        Lamp glow = Lamp.glow(0, 0, o.top(), Math.min(0.28 * o.k(), BurstWorks.IDLE_REACH),
                hexes.isEmpty() ? HEXER : hexes.getFirst());
        return Work.of(BurstWorks.done(body), WorkAnchors.topped(o.top() + o.ball()), WorkFooting.footprint(o.tier()))
                .withHead(glass(pose, o), turning(pose) ? FACINGS : 1).withLamps(List.of(glow));
    }

    /** Whether the glass turns: only hexes flowing in it show that it does. */
    private static boolean turning(WorkPose pose) {
        return pose.has(TowerCue.HEX_DOOM) || pose.has(TowerCue.HEX_BLIGHT) || pose.has(TowerCue.HEX_BACKLASH);
    }

    /** The colours of the hexes it owns that tint the glass, Doom before Blight. */
    private static List<Color> hexes(WorkPose pose) {
        List<Color> hexes = new ArrayList<>(2);
        if (pose.has(TowerCue.HEX_DOOM)) {
            hexes.add(DOOM);
        }
        if (pose.has(TowerCue.HEX_BLIGHT)) {
            hexes.add(BLIGHT);
        }
        return hexes;
    }

    /**
     * The glass, tinted by its first hex or turned the colour of the hex it casts, the wisps of each hex it owns flowing
     * in it, built along {@code +x}: the head that turns. Asleep, its mote lies at the bottom.
     */
    private static Being glass(WorkPose pose, Orb o) {
        BeingSketch head = new BeingSketch();
        List<Color> hexes = hexes(pose);
        if (pose.stance() == WorkPose.Stance.ASLEEP) {
            head.lamp(0, 0.02, o.top() - o.ball() * 0.55, 0.065 * o.k(), BeingPainter.mix(MOTE, DARK, ASLEEP_MOTE));
        }
        for (Color hex : hexes) {
            wisps(head, o, 0, 1, BeingPainter.mix(hex, Color.WHITE, 0.25));
        }
        if (pose.has(TowerCue.HEX_BACKLASH)) {
            wisps(head, o, 1, -1, BACKLASH);
        }
        Color tint = castOf(pose) > 0 ? BeingPainter.mix(HEXER, castColour(castOf(pose)), CAST_TINT)
                : hexes.isEmpty() ? HEXER : BeingPainter.mix(HEXER, hexes.getFirst(), GLASS_TINT);
        if (turning(pose)) {
            // Sorted ahead of what is in it only along the eye, which a turned head no longer looks along.
            head.sheer(0, 0, o.top(), o.ball(), tint, GLASS_ALPHA);
        } else {
            head.glass(0, 0, o.top(), o.ball(), tint, GLASS_ALPHA, GLASS_AHEAD);
        }
        return BurstWorks.done(head);
    }

    /** Wisps of light in the glass, curling {@code way} round from {@code turn}. */
    private static void wisps(BeingSketch head, Orb o, double turn, int way, Color colour) {
        double ring = o.ball() * 0.56;
        for (int i = 0; i < WISPS; i++) {
            double a = turn + 2 * Math.PI * i / WISPS;
            double b = a + way * 1.25;
            double tilt = 0.8 * i + 0.4;
            head.flow(ring * Math.cos(a), ring * 0.7 * Math.sin(a), o.top() + ring * 0.55 * Math.sin(a + tilt),
                    o.ball() * 0.2, ring * Math.cos(b), ring * 0.7 * Math.sin(b), o.top() + ring * 0.55 * Math.sin(b + tilt),
                    o.ball() * 0.05, colour);
        }
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        Orb o = Orb.of(pose.tier());
        List<Lamp> lamps = new ArrayList<>(4);
        Lamp glow = work.lamps().getFirst();
        if (live.beat() > 0) {
            glow = glow.lit(castColour(live.beat()), LampArt.MOST_REACH);
        } else if (pose.step() % 2 > 0) {
            glow = glow.lit(glow.color(), 0.5);
        }
        lamps.add(glow);
        if (pose.has(TowerCue.HEX_BACKLASH)) {
            lamps.add(Lamp.glow(0, o.ball() * 0.5, o.top() - o.ball() * 0.6, 0.24, BACKLASH));
        }
        List<WorkMark> on = List.of();
        if (live.has(TowerCue.CHARGED)) {
            on = List.of(BurstWorks.kept(this.charged, o.tier(), HexerDesign::chargedBuilt));
            lamps.add(Lamp.glow(0, 0, o.top(), 0.5, CHARGED).withFlame(Lamp.Flame.STEADY));
        }
        if (pose.stance() == WorkPose.Stance.AWAKE) {
            motes(lamps, o, live.stacks() + 1, tower.lifeSeconds());
        }
        return WorkDress.of(on, lamps);
    }

    /** A full ability waiting: a pale light filling the glass of {@code tier}. */
    private static WorkMark chargedBuilt(int tier) {
        Orb o = Orb.of(tier);
        BeingSketch m = new BeingSketch();
        m.lamp(0, 0, o.top(), o.ball() * CHARGED_CORE, CHARGED);
        return WorkMark.over(BurstWorks.done(m));
    }

    /** {@code count} motes circling in the glass, evenly apart: the one it always holds, and one for each Soul. */
    private static void motes(List<Lamp> lamps, Orb o, int count, float seconds) {
        double ring = o.ball() * MOTE_RING;
        for (int i = 0; i < count; i++) {
            double a = seconds * MOTE_TURN + 2 * Math.PI * i / count;
            lamps.add(Lamp.glow(ring * Math.cos(a), ring * 0.7 * Math.sin(a), o.top() + ring * 0.4 * Math.sin(a + i),
                    MOTE_REACH * o.k(), SOUL).withFlame(Lamp.Flame.STEADY));
        }
    }

    /** The colour of the hex cast now, as its beat names it; the Hexer's own else. */
    private static Color castColour(int beat) {
        if (beat == DOOM_CAST) {
            return DOOM;
        }
        if (beat == BLIGHT_CAST) {
            return BLIGHT;
        }
        return beat == BACKLASH_CAST ? BACKLASH : HEXER;
    }
}
