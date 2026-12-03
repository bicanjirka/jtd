package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;

import java.awt.Color;

/**
 * The stone a work stands on, by tier: bare paving, a step, two steps, two wider steps with an inlay in the tower's
 * colour, and at Tier IV the widest foot with a lit ring and four gold studs, no taller than Tier III's. Its top step
 * is tinted toward the tower's colour and the step under it less, so a tower is known by its foot at 1x.
 */
final class WorkFooting {

    static final Color STONE = new Color(0x6c6f7c);
    static final Color GOLD = new Color(0xf6d070);
    static final Color BRASS = new Color(0xd0a85c);
    /** A work's body casts no shadow of its own: its shadow is laid on the ground under every tower first. */
    static final double UNSHADOWED = 0.001;
    /** Tier IV's masses are this much thicker. */
    private static final double GREAT = 1.26;
    /** How far each tier's shadow spreads, in cells. */
    private static final double[] FOOTPRINT = {0.3, 0.35, 0.4, 0.44, 0.52};
    /** How high each tier's footing stands, in cells: Tier IV's no higher than Tier III's. */
    private static final double[] TOP = {0.005, 0.075, 0.145, 0.18, 0.18};
    private static final double TOP_TINT = 0.42;
    private static final double LOW_TINT = 0.2;
    private static final double SIDE_SHADE = 0.34;
    private static final double LOW_SHADE = 0.16;
    private static final double PAVING_SHADE = 0.4;
    private static final double INLAY_OWN = 0.6;
    private static final double INLAY_PICKED = 0.8;
    private static final double RING_LIGHT = 0.25;
    private static final double RING_REACH = 0.3;
    private static final double RING_ALPHA = 0.16;
    private static final int STUDS = 4;
    /** Tier IV's lit ring lies between the inlay's edge and the top step's. */
    private static final double RING_OUTER = 0.33;
    private static final double RING_INNER = 0.27;
    private static final double RING_MIDDLE = (RING_OUTER + RING_INNER) / 2;

    private WorkFooting() {
    }

    /** How thick a work's masses are at {@code tier}. */
    static double thick(int tier) {
        return tier == WorkPose.TIERS - 1 ? GREAT : 1;
    }

    /** A finished part of a work: grown nowhere, casting no shadow of its own, since the footing's is the work's. */
    static Being finished(BeingSketch sketch) {
        return sketch.shadow(UNSHADOWED).done();
    }

    /**
     * Lays the footing of {@code tier} for a tower in {@code tower}'s colour, its inlay and ring in {@code inlay} (a
     * pick's colour, or the tower's own); returns the height of its top, in cells.
     */
    static double lay(BeingSketch sketch, int tier, Color tower, Color inlay) {
        Color top = BeingPainter.mix(STONE, tower, TOP_TINT);
        Color side = BeingPainter.mix(top, Color.BLACK, SIDE_SHADE);
        Color low = BeingPainter.mix(BeingPainter.mix(STONE, tower, LOW_TINT), Color.BLACK, LOW_SHADE);
        Color lowSide = BeingPainter.mix(low, Color.BLACK, SIDE_SHADE);
        Color inlaid = BeingPainter.mix(top, inlay, inlay.equals(tower) ? INLAY_OWN : INLAY_PICKED);
        int laid = Math.clamp(tier, 0, WorkPose.TIERS - 1);
        switch (laid) {
            case 0 -> {
                sketch.lamp(0, 0, 0.002, 0.27, BeingPainter.mix(top, Color.BLACK, PAVING_SHADE));
            }
            case 1 -> {
                sketch.drum(0, 0, 0, 0.07, 0.31, 0.30, side, top);
            }
            case 2 -> {
                sketch.drum(0, 0, 0, 0.06, 0.36, 0.35, lowSide, low);
                sketch.drum(0, 0, 0.062, 0.14, 0.29, 0.28, side, top);
            }
            case 3 -> {
                sketch.drum(0, 0, 0, 0.07, 0.40, 0.39, lowSide, low);
                sketch.drum(0, 0, 0.072, 0.17, 0.32, 0.31, side, top);
                sketch.lamp(0, 0, 0.176, 0.235, inlaid);
                sketch.lamp(0, 0, 0.178, 0.19, top);
            }
            default -> {
                sketch.drum(0, 0, 0, 0.07, 0.47, 0.46, lowSide, low);
                for (int i = 0; i < STUDS; i++) {
                    double a = Math.toRadians(45 + 90 * i);
                    sketch.ball(0.41 * Math.cos(a), 0.41 * Math.sin(a), 0.1, 0.05, GOLD);
                }
                sketch.drum(0, 0, 0.072, 0.17, 0.38, 0.37, side, top);
                sketch.lamp(0, 0, 0.176, RING_OUTER, BeingPainter.mix(inlaid, Color.WHITE, RING_LIGHT));
                sketch.lamp(0, 0, 0.178, RING_INNER, top);
                sketch.halo(0, 0, 0.176, RING_REACH, inlay, RING_ALPHA);
            }
        }
        return TOP[laid];
    }

    /** How far out the middle of the lit ring in Tier IV's footing lies, in cells. */
    static double ringReach() {
        return RING_MIDDLE;
    }

    /** How high the footing of {@code tier} stands, in cells: where the work on it starts. */
    static double top(int tier) {
        return TOP[Math.clamp(tier, 0, TOP.length - 1)];
    }

    /** How far a work's shadow spreads at {@code tier}, in cells. */
    static double footprint(int tier) {
        return FOOTPRINT[Math.clamp(tier, 0, FOOTPRINT.length - 1)];
    }

    /** The trim of a work at {@code tier}: brass, gold from Tier III. */
    static Color trim(int tier) {
        return tier >= WorkPose.TIERS - 2 ? GOLD : BRASS;
    }
}
