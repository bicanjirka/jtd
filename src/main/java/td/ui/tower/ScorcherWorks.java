package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * The works of the Scorcher and the Soulfire: one gun ({@link ScorcherCut}) on its fuel ({@link ScorcherBodies}), an oil
 * drum or the captive it is drained from. The gun is a head of {@link #FACINGS} turns; aimed up the screen it is drawn
 * turned aside and shorter, so it never stands on the body like a candle's wick, while its stream keeps the true aim.
 * Over the reload the nozzle's tip cools from white to iron.
 */
final class ScorcherWorks implements WorkDesign {

    /** The gun turns in this many steps. */
    static final int FACINGS = 64;
    /** The tip cools over the reload in this many colours, white first; past the last it is iron. */
    private static final int COOLING_STEPS = 4;
    /** The pilot's glow flickers by up to this share of its strength. */
    private static final double FLICKER = 0.3;

    private static final Color FLAME = new Color(0xffc860);
    private static final Color SOUL_FLAME = new Color(0xece2ff);
    private static final Color BLUE_FLAME = new Color(0x78b4ff);
    private static final Color SLEEPING_PILOT = new Color(0x5a8cff);
    /** The tip's colours as it cools over the reload, hottest first. */
    private static final Color[] COOLING = {Color.WHITE, new Color(0xffe08a), new Color(0xff9a40), new Color(0xb4462a)};
    /** A lamp's colour carries how strong it burns at full wake, as its alpha. */
    private static final int PILOT_STRENGTH = 160;
    private static final int TIP_STRENGTH = 230;

    private final boolean soul;

    private ScorcherWorks(boolean soul) {
        this.soul = soul;
    }

    /** The family's line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.SCORCHER, new ScorcherWorks(false), TowerLook.SOULFIRE, new ScorcherWorks(true));
    }

    /** Which step of the gun's turning aside the pose shows, and whether it pours, as one step. */
    @Override
    public int stepOf(TowerPose pose) {
        return pose.beat() * 2 + (pose.has(TowerCue.STREAMING) ? 1 : 0);
    }

    private static int northOf(WorkPose pose) {
        return pose.step() / 2;
    }

    private static boolean pouring(WorkPose pose) {
        return pose.step() % 2 == 1;
    }

    private ScorcherBodies.Kind kindOf(WorkPose pose) {
        if (this.soul) {
            return ScorcherBodies.Kind.DAEMON;
        }
        if (pose.has(TowerCue.DRAGONS_BREATH)) {
            return ScorcherBodies.Kind.DRAGON;
        }
        return pose.has(TowerCue.YETIS_BREATH) ? ScorcherBodies.Kind.YETI : ScorcherBodies.Kind.OIL;
    }

    @Override
    public Work built(WorkPose pose) {
        ScorcherCut cut = ScorcherCut.of(pose, northOf(pose));
        return Work.of(ScorcherBodies.of(this.kindOf(pose), cut), cut.anchors(), WorkFooting.footprint(pose.tier()))
                .withHead(this.gun(pose, cut), FACINGS);
    }

    /** The gun, its pilot standing upright off the lip while it waits, so it reads as a flame whichever way it turns. */
    private Being gun(WorkPose pose, ScorcherCut cut) {
        BeingSketch head = new BeingSketch();
        BeingPoint tip = cut.muzzle();
        double k = cut.k();
        if (pouring(pose)) {
            head.lamp(tip.x(), 0, tip.z() + 0.005, 0.046 * k, Color.WHITE);
        } else if (pose.stance() == WorkPose.Stance.ASLEEP) {
            head.lamp(tip.x() + 0.03, 0, tip.z() + 0.03, 0.022 * k, SLEEPING_PILOT);
        } else {
            Color flame = this.flameOf(pose);
            head.flow(tip.x() + 0.03, 0, tip.z() + 0.03, 0.03 * k, tip.x() + 0.035, 0, tip.z() + 0.15 * k, 0.004, flame);
            head.flow(tip.x() + 0.03, 0, tip.z() + 0.035, 0.015 * k, tip.x() + 0.032, 0, tip.z() + 0.09 * k, 0.003,
                    BeingPainter.mix(flame, Color.WHITE, 0.6));
        }
        return cut.gun(head);
    }

    /** The one lamp lit now: the nozzle's tip while it pours white-hot and cools over the reload; else the pilot's glow. */
    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        ScorcherCut cut = ScorcherCut.of(pose, northOf(pose));
        BeingPoint tip = cut.muzzle();
        int cooling = live.has(TowerCue.STREAMING) ? 0 : coolingStep(live);
        if (cooling < COOLING_STEPS) {
            return WorkDress.of(List.of(), List.of(Lamp.glow(tip.x(), 0, tip.z(), (0.2 - 0.03 * cooling) * cut.k(),
                    Lamp.strength(COOLING[cooling], TIP_STRENGTH)).withFlame(Lamp.Flame.STEADY).carried()));
        }
        int flickered = (int) Math.round(PILOT_STRENGTH * (1 - FLICKER * flicker(tower)));
        return WorkDress.of(List.of(), List.of(Lamp.glow(tip.x() + 0.04, 0, tip.z() + 0.07, 0.14 * cut.k(),
                Lamp.strength(this.flameOf(pose), flickered)).carried()));
    }

    /** Which colour the tip has cooled to over the reload: 0 white-hot, {@link #COOLING_STEPS} back to iron. */
    private static int coolingStep(TowerPose live) {
        return live.reload() >= 1f ? COOLING_STEPS : Math.min(COOLING_STEPS - 1, (int) (live.reload() * COOLING_STEPS));
    }

    /** How far the pilot has flickered down now, 0..1, on the wall clock. */
    private static double flicker(TowerSpriteDraw tower) {
        double s = tower.lifeSeconds();
        return Math.abs(0.58 * Math.sin(s * 9) + 0.42 * Math.sin(s * 14.3));
    }

    /** The colour its flame burns: blue with Blue Flame, violet-white in Soulfire, else a flame's. */
    private Color flameOf(WorkPose pose) {
        if (pose.has(TowerCue.BLUE_FLAME)) {
            return BLUE_FLAME;
        }
        return this.soul ? SOUL_FLAME : FLAME;
    }
}
