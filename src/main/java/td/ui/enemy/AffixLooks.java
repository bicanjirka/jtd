package td.ui.enemy;

import td.ui.being.BeingSketch;
import td.ui.render.AffixLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * The pieces every being shows its affix by: a helm on its head, a plate or a patch on its back or its
 * shoulders, small enough that the being's own marks are seen round it. A
 * design says where its head and its back are; what lies there, if anything, is said here, so an affix looks alike on
 * every enemy.
 */
final class AffixLooks {

    private static final Color HELM = new Color(172, 181, 198);
    private static final Color BRIM = new Color(58, 66, 88);
    private static final Color NOSE_GUARD = new Color(226, 234, 246);
    private static final Color CREST = new Color(172, 60, 64);
    private static final Color STEEL_EDGE = new Color(40, 46, 62);
    private static final Color STEEL_LIT = new Color(200, 207, 219);
    private static final Color STEEL = new Color(114, 123, 144);
    private static final Color JADE = new Color(70, 206, 160);
    private static final Color JADE_EDGE = new Color(226, 255, 240);
    /** A sheet's corners, along and across it from its middle: a square with its corners cut, and its two halves. */
    private static final double[][] SHEET = {{1, 0.6}, {0.6, 1}, {-0.6, 1}, {-1, 0.6}, {-1, -0.6}, {-0.6, -1}, {0.6, -1}, {1, -0.6}};
    /** A sheet's corners as a round's: a jade's, so that it is told from a plate by its shape too. */
    private static final double[][] ROUND = {{1, 0.41}, {0.41, 1}, {-0.41, 1}, {-1, 0.41}, {-1, -0.41}, {-0.41, -1}, {0.41, -1}, {1, -0.41}};
    private static final double[][] FRONT_HALF = {{1, 0.6}, {0.6, 1}, {0, 1}, {0, -1}, {0.6, -1}, {1, -0.6}};
    private static final double[][] BACK_HALF = {{0, 1}, {-0.6, 1}, {-1, 0.6}, {-1, -0.6}, {-0.6, -1}, {0, -1}};
    /** How far a plate's dark edge stands out past its bright face, in shares of it, and how far a plate's or a jade's face stands over its edge. */
    private static final double EDGE = 1.27;
    private static final double RISE = 0.04;
    /** How large a jade's pale edge and its green are, in shares of the room given: more edge than this and a pale being has no jade. */
    private static final double JADE_EDGE_SHARE = 1.15;
    private static final double JADE_SHARE = 0.86;

    private AffixLooks() {
    }

    /**
     * The helm of an Iron one on a head of {@code r} round ({@code x, y, z}): a light steel dome pushed back so that the eyes stay
     * seen, a brim over the brow alone, a guard down to the nose, and a crest that runs over the dome and ends blunt at its nape.
     * The crest tells it from above and behind, where a dome alone is but a round, and is of a colour no metal has: a bar of
     * another grey across a round is a screw's slot. Hung lower or drawn to a point it is a beak, on one whose face looks up.
     */
    static void onHead(BeingSketch b, BeingPose pose, double x, double y, double z, double r) {
        if (pose.affix() != AffixLook.IRON) {
            return;
        }
        double back = x - 0.36 * r;
        double up = z + 0.62 * r;
        b.seated(x, y, z, helm -> {
            sheet(helm, new double[] {back + 0.44 * r, y, up - 0.1 * r}, -0.35, new double[] {0.44 * r, 0.74 * r}, SHEET, BRIM);
            helm.mark(NOSE_GUARD, 0.17 * r, new double[] {1, 0, 0}, x + 0.56 * r, y, z + 0.62 * r, x + 0.98 * r, y, z + 0.12 * r)
                    .ball(back, y, up, 0.74 * r, HELM)
                    .bend(new double[] {back + 0.36 * r, y, up + 0.74 * r, 0.1 * r}, new double[] {back - 0.38 * r, y, up + 0.98 * r, 0.24 * r},
                            new double[] {back - 0.84 * r, y, up + 0.3 * r, 0.17 * r}, CREST, 0, CREST);
        });
    }

    /** What {@link #onBack} lays, a small one on either shoulder, {@code out} from {@code middle}: for one whose back is hidden. */
    static void onShoulders(BeingSketch b, BeingPose pose, double[] middle, double out, double along, double across) {
        for (int side = -1; side <= 1; side += 2) {
            onBack(b, pose, new double[] {middle[0], middle[1] + side * out, middle[2]}, 0, along, across);
        }
    }

    /**
     * What an Armored or an Exalted one has on its back round {@code middle}, turned {@code lean} radians back from straight
     * up: a plate of steel or a patch of jade, {@code along} its back and {@code across} it from its middle.
     *
     * @return whether anything was laid there: a back with a thing of its own shows that only if not
     */
    static boolean onBack(BeingSketch b, BeingPose pose, double[] middle, double lean, double along, double across) {
        return switch (pose.affix()) {
            case ARMORED -> {
                plate(b, middle, lean, along, across);
                yield true;
            }
            case EXALTED -> {
                jade(b, middle, lean, along, across);
                yield true;
            }
            case NONE, IRON -> false;
        };
    }

    /** A jade in its own pale edge, which tells it from green cloth, where a dark one is lost on a dark floor. */
    private static void jade(BeingSketch b, double[] middle, double lean, double along, double across) {
        b.seated(middle[0], middle[1], middle[2], jade -> {
            sheet(jade, middle, lean, new double[] {JADE_EDGE_SHARE * along, JADE_EDGE_SHARE * across}, ROUND, JADE_EDGE);
            sheet(jade, raised(middle, lean), lean, new double[] {JADE_SHARE * along, JADE_SHARE * across}, ROUND, JADE);
        });
    }

    /** Where the face of what lies round {@code middle} is, over its edge. */
    private static double[] raised(double[] middle, double lean) {
        return new double[] {middle[0] - Math.sin(lean) * RISE, middle[1], middle[2] + Math.cos(lean) * RISE};
    }

    /** A steel plate bent along its middle, one half bright and one dark, so that it is told from pale stone and a wing alike. */
    private static void plate(BeingSketch b, double[] middle, double lean, double along, double across) {
        double[] face = raised(middle, lean);
        double[] half = {0.9 * along, 0.9 * across};
        b.seated(middle[0], middle[1], middle[2], plate -> {
            sheet(plate, middle, lean, new double[] {EDGE * half[0], EDGE * half[1]}, SHEET, STEEL_EDGE);
            sheet(plate, face, lean, half, FRONT_HALF, STEEL_LIT);
            sheet(plate, face, lean, half, BACK_HALF, STEEL);
        });
    }

    /** A flat piece of one tone round {@code middle}, facing {@code lean} radians back from straight up, {@code half} as long and as wide. */
    private static void sheet(BeingSketch b, double[] middle, double lean, double[] half, double[][] corners, Color color) {
        List<double[]> edge = new ArrayList<>(corners.length);
        for (double[] corner : corners) {
            double ahead = corner[0] * half[0];
            edge.add(new double[] {middle[0] + Math.cos(lean) * ahead, middle[1] + corner[1] * half[1], middle[2] + Math.sin(lean) * ahead});
        }
        b.facet(color, true, middle[0] + Math.sin(lean), middle[1], middle[2] - Math.cos(lean), edge);
    }
}
