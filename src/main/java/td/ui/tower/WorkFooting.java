package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;

import java.awt.Color;

/**
 * The stone a work stands on, eight-sided, and the one ladder every tower's tier is read from: bare paving, a step, two
 * steps, a step between them in the tower's colour, and at Tier IV that step in gold on the widest foot, no taller than
 * Tier III's. Each tier is told from the next by its steps alone, without colour. The top step is tinted toward the
 * tower's colour and the step under it less, so a tower is known by its foot at 1x.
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
    private static final double TOP_TINT = 0.3;
    private static final double LOW_TINT = 0.12;
    private static final double PAVING_SHADE = 0.3;
    private static final double STEP_LIGHT = 0.16;
    /** How much narrower a step is at its top than at its foot, in cells. */
    private static final double STEP_LEAN = 0.015;
    private static final Color GOLD_STEP = new Color(0xd9b458);
    /** Tier IV's gold step: how high it stands, and the middle of what shows of it. */
    private static final double RING_TOP = 0.12;
    private static final double RING_MIDDLE = 0.4;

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
     * Lays the footing of {@code tier} for a tower in {@code tower}'s colour, Tier III's step in {@code inlay} (a pick's
     * colour, or the tower's own); returns the height of its top, in cells.
     */
    static double lay(BeingSketch sketch, int tier, Color tower, Color inlay) {
        Color top = BeingPainter.mix(STONE, tower, TOP_TINT);
        Color low = BeingPainter.mix(STONE, tower, LOW_TINT);
        int laid = Math.clamp(tier, 0, WorkPose.TIERS - 1);
        switch (laid) {
            case 0 -> step(sketch, 0, 0.28, 0.012, BeingPainter.mix(low, Color.BLACK, PAVING_SHADE));
            case 1 -> step(sketch, 0, 0.33, 0.075, top);
            case 2 -> {
                step(sketch, 0, 0.39, 0.07, low);
                step(sketch, 0.07, 0.31, 0.145, top);
            }
            case 3 -> {
                step(sketch, 0, 0.42, 0.06, low);
                step(sketch, 0.06, 0.37, 0.12, BeingPainter.mix(inlay, Color.WHITE, STEP_LIGHT));
                step(sketch, 0.12, 0.3, 0.18, top);
            }
            default -> {
                step(sketch, 0, 0.49, 0.06, low);
                step(sketch, 0.06, 0.435, RING_TOP, GOLD_STEP);
                step(sketch, RING_TOP, 0.385, 0.18, top);
            }
        }
        return TOP[laid];
    }

    private static void step(BeingSketch sketch, double from, double wide, double to, Color color) {
        WorkCut.post(sketch, 0, 0, from, wide, to, wide - STEP_LEAN, WorkCut.GREAT_SIDES, color);
    }

    /** How high Tier IV's gold step stands, in cells. */
    static double ringTop() {
        return RING_TOP;
    }

    /** How far out the middle of Tier IV's gold step shows, in cells. */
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
