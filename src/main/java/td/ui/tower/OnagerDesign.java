package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.awt.Color;

/**
 * The Burst's onager: a sled of two rails and two crossbeams in its red, a coral skein between the rails, two posts
 * with a padded bar, and the arm of pale ash out of the skein with its stone in the cup. Cocked, the arm leans back
 * high over the sled, so the rising arm is its silhouette; thrown, it stands up against the bar, the stone gone, and
 * winds down as it reloads. It has no lamp: the stone in the cup, as its stone nodes make it, is its sign.
 */
final class OnagerDesign implements WorkDesign {

    /** The beat its pose holds while the cocked arm creaks against its rope. */
    static final int CREAK = 1;
    /** The arm is drawn in this many steps: cocked with its stone, winding down, thrown up against the bar. */
    private static final int ARM_STEPS = 3;
    /** The step of a cocked arm creaking, awake: leant back a hair further. */
    private static final int CREAKED = ARM_STEPS;
    private static final double CREAK_DEGREES = 4;
    /** The bar's ends are capped with trim from Tier II. */
    private static final int TRIM_FROM = 2;
    /** How far toward the bar each step has thrown the arm. */
    private static final double[] THROWN = {0, 0.45, 1};
    /** A shot throws the arm this much faster than it throws a head back, so it reaches the bar at once. */
    private static final double THROW = 1.4;
    private static final double HALF_THROWN = 0.2;
    private static final double MOST_THROWN = 0.75;
    /** The arm's lean at rest and against the bar, in degrees from the throw's way: high enough to stand out. */
    private static final double COCKED = 110;
    private static final double AGAINST_THE_BAR = 74;
    /** The onager is turned this far from east, so it throws over the north-east. */
    private static final double TURN = Math.toRadians(-32);

    private static final Color BURST = TowerLooks.color(TowerLook.BURST);
    /** The arm's pale ash, a step lighter than the red sled so the rising arm reads over it. */
    private static final Color ARM_WOOD = new Color(0xead6b4);
    private static final Color STONE = new Color(0xeef0f4);
    private static final Color FLINT = new Color(0x4a4e5a);
    private static final Color HARD = new Color(0x6a6e78);
    private static final Color SPIKE = new Color(0xf0f0f4);
    private static final int SPIKES = 3;

    @Override
    public int stepOf(TowerPose pose) {
        double thrown = Math.min(1, pose.recoil() * THROW);
        if (thrown < HALF_THROWN) {
            return pose.beat() == CREAK ? CREAKED : 0;
        }
        return thrown >= MOST_THROWN ? ARM_STEPS - 1 : 1;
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
        boolean creaked = pose.step() == CREAKED && pose.stance() == WorkPose.Stance.AWAKE;
        double lean = Math.toRadians(COCKED - (COCKED - AGAINST_THE_BAR) * thrown + (creaked ? CREAK_DEGREES : 0));
        double arm = (pose.has(TowerCue.LONG_BARREL) ? 0.48 : 0.38) * grown;
        double skeinX = -0.02;
        double skeinZ = z + 0.1;
        double tipX = skeinX + arm * Math.cos(lean);
        double tipZ = skeinZ + 0.02 + arm * Math.sin(lean);
        w.turned(TURN, frame -> {
            double half = sled(frame, pose, z, k, grown);
            frame.limb(skeinX, -half * 0.85, skeinZ, 0.055 * k, skeinX, half * 0.85, skeinZ, 0.055 * k,
                    BeingPainter.mix(BURST, WorkMaterials.WOOD_DARK, 0.25));
            frame.limb(skeinX, 0, skeinZ + 0.02, 0.045 * k, tipX, 0, tipZ, 0.035 * k, ARM_WOOD);
            frame.ball(tipX, 0, tipZ + 0.02, 0.07 * k, BeingPainter.mix(ARM_WOOD, WorkMaterials.WOOD, 0.35));
            if (cocked) {
                stone(frame, pose, tipX, tipZ, 0.075 * k * (tier >= 2 ? 1.1 : 1));
            }
        });
        double g = 1 + 0.08 * pose.tall();
        double cup = skeinZ + 0.02 + arm * Math.sin(Math.toRadians(COCKED)) + 0.08 * k;
        return Work.of(WorkFooting.finished(w.grow(work, g, z)), WorkAnchors.topped(z + (cup - z) * g),
                WorkFooting.footprint(tier));
    }

    /**
     * The sled: two rails and two crossbeams, iron-shod with gold at Tier IV, and the two posts with the padded bar.
     * Returns how far its rails stand from its middle.
     */
    private static double sled(BeingSketch frame, WorkPose pose, double z, double k, double grown) {
        Color rail = pose.great() ? BeingPainter.mix(BURST, WorkMaterials.IRON_DARK, 0.45)
                : BeingPainter.mix(BURST, WorkMaterials.WOOD_DARK, 0.3);
        Color beam = BeingPainter.mix(BURST, WorkMaterials.WOOD, 0.2);
        double half = 0.15 * grown * (pose.great() ? 1.1 : 1);
        double length = 0.29 * grown;
        for (int side = -1; side <= 1; side += 2) {
            frame.limb(-length, half * side, z + 0.05, 0.045 * k, length, half * side, z + 0.05, 0.045 * k, rail);
            frame.limb(length * side, -half, z + 0.06, 0.035 * k, length * side, half, z + 0.06, 0.035 * k, beam);
        }
        if (pose.great()) {
            for (int side = -1; side <= 1; side += 2) {
                frame.ball(-length, half * side, z + 0.05, 0.07, WorkFooting.GOLD);
                frame.ball(length, half * side, z + 0.05, 0.07, WorkFooting.GOLD);
            }
        }
        double posts = 0.16 * grown;
        double bar = z + 0.34 * grown;
        for (int side = -1; side <= 1; side += 2) {
            frame.limb(posts, half * side, z + 0.05, 0.04 * k, posts, half * 0.9 * side, bar, 0.035 * k,
                    WorkMaterials.WOOD);
        }
        frame.limb(posts, -half * 0.95, bar, 0.05 * k, posts, half * 0.95, bar, 0.05 * k, BURST);
        if (pose.tier() >= TRIM_FROM) {
            Color trim = WorkFooting.trim(pose.tier());
            frame.ball(posts, -half * 0.95, bar, 0.055 * k, trim);
            frame.ball(posts, half * 0.95, bar, 0.055 * k, trim);
        }
        return half;
    }

    /** The stone in the cup: a dark knapped shard, a larger darker stone, or a light stone, set with spikes or not. */
    private static void stone(BeingSketch frame, WorkPose pose, double tipX, double tipZ, double r) {
        if (pose.has(TowerCue.FLINT_STONES)) {
            frame.shard(tipX, 0, tipZ + 0.02, r * 2.4, r * 0.9, 0.1, 0, FLINT, 2);
        } else if (pose.has(TowerCue.HARD_STONES)) {
            frame.stone(tipX, 0, tipZ + r * 1.25, r * 1.3, HARD);
        } else {
            frame.stone(tipX, 0, tipZ + r, r, STONE);
            if (pose.has(TowerCue.SHARP_STONES)) {
                for (int i = 0; i < SPIKES; i++) {
                    double a = Math.toRadians(90 + 360.0 * i / SPIKES);
                    frame.shard(tipX + r * 0.7 * Math.cos(a), r * 0.7 * Math.sin(a), tipZ + r * 1.4, r * 1.1,
                            r * 0.35, 0.6, a, SPIKE, 1);
                }
            }
        }
    }
}
