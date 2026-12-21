package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.awt.Color;
import java.util.List;

/**
 * The Burst's onager, cut flat from eight-sided logs: a sled of two rails and two crossbeams in its red, a skein of rope
 * wound between the rails, two posts with a padded bar, and the arm of pale ash out of the skein with its cup and
 * stone. Cocked, the arm leans back high over the sled, so the rising arm is its silhouette; thrown, it stands up
 * against the bar, the stone gone, and winds down as it reloads. A wider blast gives it a bigger cup and stone, a faster
 * throw a thicker skein. A post's foot calls for a tier that waits.
 */
final class OnagerDesign implements WorkDesign {

    /** The arm is drawn in this many steps: cocked with its stone, winding down, thrown up against the bar. */
    private static final int ARM_STEPS = 5;
    /** The step of a cocked arm creaking between waves: leant back a hair further. */
    private static final int CREAKED = ARM_STEPS;
    private static final double CREAK_DEGREES = 4;
    /** How far toward the bar each step has thrown the arm. */
    private static final double[] THROWN = {0, 0.25, 0.5, 0.75, 1};
    /**
     * A shot throws the arm up against the bar at once; it stays there while the shot has thrown it back past the
     * first, and is wound down by the second, so that it waits cocked and loaded through most of a fight.
     */
    private static final double AT_THE_BAR_PAST = 0.85;
    private static final double WOUND_BY = 0.4;
    /** The stone is laid in the cup as the arm comes down to this step. */
    private static final int LOADED_FROM = 1;
    /** The arm's lean at rest and against the bar, in degrees from the throw's way: high enough to stand out. */
    private static final double COCKED = 112;
    private static final double AGAINST_THE_BAR = 74;
    /** The onager is turned this far from east, so it throws over the north-east. */
    private static final double TURN = Math.toRadians(-32);
    /** The tier whose wider blast gives it a bigger cup, and the one whose faster throw winds a thicker skein. */
    private static final int WIDER_FROM = 2;
    private static final int FASTER_FROM = 3;
    private static final int SKEIN_TURNS = 5;
    private static final double CALL_REACH = 0.18;

    private static final Color BURST = TowerLooks.color(TowerLook.BURST);
    private static final Color RAIL = BeingPainter.mix(BURST, WorkMaterials.WOOD_DARK, 0.45);
    private static final Color BEAM = BURST;
    private static final Color POST = BeingPainter.mix(BURST, WorkMaterials.WOOD_DARK, 0.25);
    private static final Color PAD = new Color(0x6a4a3a);
    /** The arm's ash, lighter than the red sled so the rising arm reads over it, darker than its stone. */
    private static final Color ARM_WOOD = new Color(0xd4a474);
    private static final Color CUP = new Color(0x5a3e2e);
    private static final Color ROPE = new Color(0x9c5c4a);
    private static final Color ROPE_TURN = new Color(0x70402f);
    /** The stone in the cup is the stone that flies. */
    private static final Color STONE = new Color(0xecd6a8);

    @Override
    public int stepOf(TowerPose pose) {
        double thrown = Math.clamp((pose.recoil() - WOUND_BY) / (AT_THE_BAR_PAST - WOUND_BY), 0, 1);
        int step = (int) Math.round(thrown * (ARM_STEPS - 1));
        return step == 0 && pose.beat() == BurstPoses.CREAK ? CREAKED : step;
    }

    @Override
    public Work built(WorkPose pose) {
        int tier = pose.tier();
        BeingSketch w = new BeingSketch();
        double z = WorkFooting.lay(w, tier, BURST, BURST);
        int work = w.count();
        double k = WorkFooting.thick(tier);
        double grown = 1 + 0.05 * pose.tall();
        boolean cocked = pose.step() == 0 || pose.step() == CREAKED;
        double thrown = cocked ? 0 : THROWN[Math.clamp(pose.step(), 0, ARM_STEPS - 1)];
        boolean creaked = pose.step() == CREAKED;
        double lean = Math.toRadians(COCKED - (COCKED - AGAINST_THE_BAR) * thrown + (creaked ? CREAK_DEGREES : 0));
        double arm = 0.4 * grown;
        double skeinX = -0.04;
        double skeinZ = z + 0.1;
        double tipX = skeinX + arm * Math.cos(lean);
        double tipZ = skeinZ + arm * Math.sin(lean);
        boolean wider = tier >= WIDER_FROM;
        double half = 0.15 * grown;
        double[] call = new double[3];
        w.turned(TURN, frame -> {
            sled(frame, z, k, grown, half, call);
            skein(frame, skeinX, skeinZ, half, k, tier >= FASTER_FROM);
            BeingPoint root = new BeingPoint(skeinX, 0, skeinZ);
            BeingPoint tip = new BeingPoint(tipX, 0, tipZ);
            WorkCut.steadyBar(frame, root, 0.04 * k, tip, 0.032 * k, 4, ARM_WOOD);
            double cup = (wider ? 0.12 : 0.095) * k;
            WorkCut.post(frame, tipX, 0, tipZ - 0.02, cup * 0.55, tipZ + 0.04, cup, WorkCut.SMALL_SIDES, CUP);
            if (cocked || pose.step() <= LOADED_FROM) {
                double r = (wider ? 0.07 : 0.055) * k;
                BurstCut.bead(frame, tipX, 0, tipZ + 0.04 + r * 0.3, r, STONE);
            }
        });
        double g = 1 + 0.08 * pose.tall();
        double cup = skeinZ + arm * Math.sin(Math.toRadians(COCKED)) + 0.08 * k;
        double cos = Math.cos(TURN);
        double sin = Math.sin(TURN);
        Lamp lamp = Lamp.call(call[0] * cos - call[1] * sin, call[0] * sin + call[1] * cos, call[2], CALL_REACH * k,
                WorkFooting.GOLD);
        return Work.of(WorkFooting.finished(w.grow(work, g, z)), WorkAnchors.topped(z + (cup - z) * g),
                WorkFooting.footprint(tier)).withLamps(List.of(lamp));
    }

    /**
     * The sled: two rails and two crossbeams, and the two posts with the padded bar; {@code call} takes the foot of the
     * post toward the viewer.
     */
    private static void sled(BeingSketch frame, double z, double k, double grown, double half, double[] call) {
        double length = 0.29 * grown;
        double rail = 0.034 * k;
        double beam = 0.03 * k;
        for (int side = -1; side <= 1; side += 2) {
            WorkCut.bar(frame, new BeingPoint(-length, half * side, z + rail), rail,
                    new BeingPoint(length, half * side, z + rail), rail, WorkCut.GREAT_SIDES, RAIL);
        }
        for (int side = -1; side <= 1; side += 2) {
            double x = length * 0.8 * side;
            WorkCut.bar(frame, new BeingPoint(x, -half - rail, z + 2 * rail + beam), beam,
                    new BeingPoint(x, half + rail, z + 2 * rail + beam), beam, WorkCut.GREAT_SIDES, BEAM);
        }
        double posts = 0.15 * grown;
        double bar = z + 0.33 * grown;
        for (int side = -1; side <= 1; side += 2) {
            WorkCut.bar(frame, new BeingPoint(posts, half * side, z + 2 * rail), 0.028 * k,
                    new BeingPoint(posts, half * side, bar), 0.026 * k, WorkCut.GREAT_SIDES, POST);
        }
        WorkCut.bar(frame, new BeingPoint(posts, -half - 0.028 * k, bar), 0.036 * k, new BeingPoint(posts, half + 0.028 * k, bar),
                0.036 * k, WorkCut.GREAT_SIDES, BEAM);
        WorkCut.bar(frame, new BeingPoint(posts - 0.035 * k, -half * 0.6, bar), 0.03 * k,
                new BeingPoint(posts - 0.035 * k, half * 0.6, bar), 0.03 * k, WorkCut.SMALL_SIDES, PAD);
        call[0] = posts;
        call[1] = half;
        call[2] = z + 2 * rail + 0.02;
    }

    /** The skein between the rails, in turns of rope; thicker for a faster throw. */
    private static void skein(BeingSketch frame, double x, double z, double half, double k, boolean thick) {
        double r = (thick ? 0.09 : 0.062) * k;
        int turns = thick ? SKEIN_TURNS + 2 : SKEIN_TURNS;
        double from = -half * 0.95;
        double step = 2 * half * 0.95 / turns;
        for (int i = 0; i < turns; i++) {
            WorkCut.bar(frame, new BeingPoint(x, from + step * i, z), r, new BeingPoint(x, from + step * (i + 1), z), r,
                    WorkCut.GREAT_SIDES, i % 2 == 0 ? ROPE : ROPE_TURN);
        }
    }
}
