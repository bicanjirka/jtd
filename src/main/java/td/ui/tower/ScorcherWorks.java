package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.being.Placement;
import td.ui.paint.Easing;
import td.ui.paint.SceneLight;
import td.ui.render.CaptivePass;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The works of the Scorcher and the Soulfire: one gun ({@link ScorcherCut}) on its fuel ({@link ScorcherBodies}), an oil
 * drum or the captive it is drained from. The gun is a head of {@link #FACINGS} turns; aimed up the screen it is drawn
 * turned aside and shorter, so it never stands on the body like a candle's wick, while its stream keeps the true aim.
 * Over the refill the nozzle's tip cools from white to iron; it has no pilot. Between waves a captive breathes under the
 * gun; a drum stands still.
 */
final class ScorcherWorks implements WorkDesign {

    /** The gun turns in this many steps. */
    static final int FACINGS = 64;
    /** The tip cools over the reload in this many colours, white first; past the last it is iron. */
    private static final int COOLING_STEPS = 4;
    /** A captive's eyes light in its fire's colour as it is about to break loose; the drum has none. */
    static final Map<ScorcherBodies.Kind, Color> EYES_LIT = Map.of(ScorcherBodies.Kind.DAEMON, new Color(0xc8a0ff),
            ScorcherBodies.Kind.DRAGON, new Color(0xffb040), ScorcherBodies.Kind.YETI, new Color(0x9fe0ff));
    private static final double EYES_REACH = 0.13;
    private static final int EYES_STRENGTH = 255;
    /** The tip's colours as it cools over the reload, hottest first. */
    private static final Color[] COOLING = {Color.WHITE, new Color(0xffe08a), new Color(0xff9a40), new Color(0xb4462a)};
    /** A lamp's colour carries how strong it burns at full wake, as its alpha. */
    private static final int TIP_STRENGTH = 230;
    /** Between waves a captive breathes: the gun on its back rises this far, in cells of height, at this pace. */
    private static final double BREATH_DEPTH = 0.25;
    private static final double BREATH_PACE = 1.5;
    /** A captive that forms again takes the gun's weight from this share on, and gives this much under it, in cells of height. */
    private static final double SETTLES_FROM = 0.72;
    private static final double SETTLE_DEPTH = 0.16;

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
        return Work.of(ScorcherBodies.of(this.kindOf(pose), pose.has(TowerCue.CAPTIVE_LOOSE), cut), cut.anchors(),
                        WorkFooting.footprint(pose.tier()))
                .withHead(this.gun(pose, cut), FACINGS);
    }

    /** The gun, its tip white-hot while it pours and dark while it waits: it has no pilot. */
    private Being gun(WorkPose pose, ScorcherCut cut) {
        BeingSketch head = new BeingSketch();
        if (pouring(pose)) {
            BeingPoint tip = cut.muzzle();
            head.lamp(tip.x(), 0, tip.z() + 0.005, 0.046 * cut.k(), Color.WHITE);
        }
        return cut.gun(head);
    }

    /**
     * Its lamps lit now: the nozzle's tip while it pours white-hot and cools over the refill; a captive's eyes as its
     * cooldown nears its end, the one light that tells the player it may soon break loose.
     */
    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        ScorcherCut cut = ScorcherCut.of(pose, northOf(pose));
        List<Lamp> lamps = new ArrayList<>(2);
        int cooling = live.has(TowerCue.STREAMING) ? 0 : coolingStep(live);
        if (cooling < COOLING_STEPS) {
            BeingPoint tip = cut.muzzle();
            lamps.add(Lamp.glow(tip.x(), 0, tip.z(), (0.15 - 0.02 * cooling) * cut.k(), Lamp.strength(COOLING[cooling], TIP_STRENGTH))
                    .withFlame(Lamp.Flame.STEADY).carried());
        }
        if (live.has(TowerCue.CAPTIVE_STIRS) && !pose.has(TowerCue.CAPTIVE_LOOSE)) {
            ScorcherBodies.Kind kind = this.kindOf(pose);
            ScorcherBodies.eyesOf(kind, cut).ifPresent(eyes -> lamps.add(Lamp.glow(eyes.x(), eyes.y(), eyes.z(),
                    EYES_REACH * cut.k(), Lamp.strength(EYES_LIT.get(kind), EYES_STRENGTH)).withFlame(Lamp.Flame.STEADY)));
        }
        return WorkDress.of(List.of(), List.copyOf(lamps)).withSink(this.breath(pose, tower) + settling(live));
    }

    /** How far the gun is pressed down as its captive, there again, takes it on its back. */
    private static double settling(TowerPose live) {
        return live.pass().filter(pass -> pass.way() == CaptivePass.Way.FORMING)
                .map(pass -> SETTLE_DEPTH * Math.sin(Math.PI * Easing.clamp01((pass.share() - SETTLES_FROM) / (1 - SETTLES_FROM))))
                .orElse(0.0);
    }

    /** Its captive going from under the gun, or coming back under it. */
    @Override
    public void underHead(Graphics2D g2, WorkPose pose, TowerSpriteDraw tower, Placement body, SceneLight light) {
        ScorcherBodies.Kind kind = this.kindOf(pose);
        tower.pose().pass().ifPresent(pass -> CaptivePassArt.onStand(g2, kind, pass,
                TowerWorks.of(pose.without(TowerCue.CAPTIVE_LOOSE)).body(), body, tower.boardX() * 31L + tower.boardY(), light));
        if (tower.pose().has(TowerCue.CAPTIVE_STIRS) && kind != ScorcherBodies.Kind.OIL) {
            CaptivePassArt.want(kind, body, light);
        }
    }

    /** How far the gun is lifted by its captive's breath now, below 0 raised: a slow rise that fades as the tower wakes. */
    private double breath(WorkPose pose, TowerSpriteDraw tower) {
        if (this.kindOf(pose) == ScorcherBodies.Kind.OIL || pose.has(TowerCue.CAPTIVE_LOOSE)) {
            return 0;
        }
        double asleep = 1 - tower.life().wake();
        return -BREATH_DEPTH * asleep * (1 - Math.cos(tower.lifeSeconds() * BREATH_PACE)) / 2;
    }

    /** Which colour the tip has cooled to over the reload: 0 white-hot, {@link #COOLING_STEPS} back to iron. */
    private static int coolingStep(TowerPose live) {
        return live.reload() >= 1f ? COOLING_STEPS : Math.min(COOLING_STEPS - 1, (int) (live.reload() * COOLING_STEPS));
    }
}
