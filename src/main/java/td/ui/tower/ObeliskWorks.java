package td.ui.tower;

import td.ui.being.BeingPoint;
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
 * The Obelisk's work and its runes': an old standing stone (`MenhirCut`), its rune cut large into its broad face, the one
 * look's own (an arrow of three strokes, two rings, a broken cross, an eclipsed disc), in light ink awake and darker asleep.
 * Violet is in the stone's grey, the rune and the footing's inlay, which from Tier III takes the colour of the field its
 * rune lays.
 *
 * <p>The footing (and at Tier IV its ring of small stones) is the body; the stone is a head that never turns, so a knell
 * shakes it on its footing. A rune that holds all the Toll it can give lies over the stone white and bold, and lights.
 */
final class ObeliskWorks implements WorkDesign {

    private static final Color OBELISK = TowerLooks.color(TowerLook.OBELISK);
    private static final Color RUNE_BOLD = Color.WHITE;
    private static final Color AGES_FIELD = new Color(0xa08a60);
    private static final Color STILLNESS_FIELD = new Color(0x6a7ac0);
    private static final Color SHADOW_FIELD = new Color(0x494366);
    private static final Map<TowerLook, Color> INLAYS = Map.of(TowerLook.RUNE_OF_AGES, AGES_FIELD, TowerLook.RUNE_OF_STILLNESS,
            STILLNESS_FIELD, TowerLook.RUNE_OF_SHADOW, SHADOW_FIELD);
    private static final Color GLOW = new Color(0xb9a8ff);
    private static final Color[] FLARE = strengths(GLOW);

    private static final double STROKE_BOLD = 0.04;
    /** How far the lit rune's glow and a knell's flare reach, in cells. */
    private static final double LIT_REACH = 0.26;
    private static final double KNELL_REACH = 0.36;
    private static final double CALL_REACH = 0.16;
    /** A knell throws the stone from side to side this far, in cells, this fast. */
    private static final double SHAKE = 0.014;
    private static final double SHAKE_RATE = 60;

    private final WorkMarks<RuneKey> runes = new WorkMarks<>();

    /** A rune as it is kept: the look whose rune it is, at a tier, cut dark or lit. */
    private record RuneKey(TowerLook look, int tier, boolean lit) {
    }

    /** The Obelisk's and its runes' line in {@link TowerWorks}. */
    static Map<TowerLook, WorkDesign> designs() {
        ObeliskWorks works = new ObeliskWorks();
        return Map.of(TowerLook.OBELISK, works, TowerLook.RUNE_OF_AGES, works, TowerLook.RUNE_OF_STILLNESS, works, TowerLook.RUNE_OF_SHADOW,
                works);
    }

    @Override
    public Work built(WorkPose pose) {
        MenhirCut cut = MenhirCut.of(pose.tier());
        BeingSketch body = new BeingSketch();
        WorkFooting.lay(body, pose.tier(), OBELISK, INLAYS.getOrDefault(pose.look(), OBELISK));
        cut.body(body);
        BeingSketch head = new BeingSketch();
        cut.stone(head);
        double foot = cut.z() + 0.06;
        return Work.of(WorkFooting.finished(body), WorkAnchors.topped(cut.z() + cut.height()), WorkFooting.footprint(pose.tier()))
                .withHead(WorkFooting.finished(head), 1)
                .withLamps(List.of(Lamp.call(0, cut.faceY(foot) + 0.01, foot, CALL_REACH * cut.k(), WorkFooting.GOLD)));
    }

    @Override
    public WorkDress dressed(Work work, WorkPose pose, TowerSpriteDraw tower) {
        TowerPose live = tower.pose();
        MenhirCut cut = MenhirCut.of(pose.tier());
        boolean lit = live.has(TowerCue.CHARGED) || live.has(TowerCue.DEEP_TOLL);
        double knell = live.recoil();
        List<WorkMark> marks = new ArrayList<>(1);
        List<Lamp> lamps = new ArrayList<>(3);
        lamps.add(work.lamps().getFirst());
        BeingPoint rune = cut.rune();
        marks.add(this.rune(pose, lit));
        if (lit) {
            lamps.add(Lamp.glow(rune.x(), rune.y(), rune.z(), LIT_REACH * cut.k(), GLOW).withFlame(Lamp.Flame.STEADY));
        }
        if (knell > 0) {
            lamps.add(Lamp.glow(rune.x(), rune.y(), rune.z(), KNELL_REACH * cut.k(), FLARE[step(knell)])
                    .withFlame(Lamp.Flame.STEADY));
        }
        return WorkDress.of(marks, lamps).withShake(knell * SHAKE * Math.sin(tower.lifeSeconds() * SHAKE_RATE), 0);
    }

    /** The stone's rune: cut dark, or lit white and bold while it holds all the Toll it can give. */
    private WorkMark rune(WorkPose pose, boolean lit) {
        return this.runes.of(new RuneKey(pose.look(), pose.tier(), lit), key -> {
            BeingSketch m = new BeingSketch();
            MenhirCut cut = MenhirCut.of(key.tier());
            if (key.lit()) {
                cut.runes(m, key.look(), RUNE_BOLD, STROKE_BOLD * cut.k(), 0);
            } else {
                cut.cutRune(m, key.look());
            }
            return WorkMark.over(WorkFooting.finished(m));
        });
    }

    /** {@code colour} at each of the lamps' strength steps, so a lamp that waxes allocates no colour a frame. */
    private static Color[] strengths(Color colour) {
        Color[] steps = new Color[LampArt.STRENGTH_STEPS];
        for (int i = 0; i < steps.length; i++) {
            steps[i] = new Color(colour.getRed(), colour.getGreen(), colour.getBlue(),
                    Math.round(255f * i / (steps.length - 1)));
        }
        return steps;
    }

    private static int step(double share) {
        return (int) Math.round(Math.clamp(share, 0, 1) * (LampArt.STRENGTH_STEPS - 1));
    }
}
