package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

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
    /** How high Tier IV's gold step stands. */
    private static final double RING_TOP = 0.12;
    /** Each tier's steps, the lowest first. */
    private static final List<List<Step>> STEPS = List.of(
            List.of(new Step(0, 0.28, 0.012, Step.Kind.PAVING)),
            List.of(new Step(0, 0.33, 0.075, Step.Kind.TOP)),
            List.of(new Step(0, 0.39, 0.07, Step.Kind.LOW), new Step(0.07, 0.31, 0.145, Step.Kind.TOP)),
            List.of(new Step(0, 0.42, 0.06, Step.Kind.LOW), new Step(0.06, 0.37, 0.12, Step.Kind.INLAY),
                    new Step(0.12, 0.3, 0.18, Step.Kind.TOP)),
            List.of(new Step(0, 0.49, 0.06, Step.Kind.LOW), new Step(0.06, 0.435, RING_TOP, Step.Kind.GOLD),
                    new Step(RING_TOP, 0.385, 0.18, Step.Kind.TOP)));
    private static final double TOP_TINT = 0.3;
    private static final double LOW_TINT = 0.12;
    private static final double PAVING_SHADE = 0.3;
    private static final double STEP_LIGHT = 0.16;
    /** How much narrower a step is at its top than at its foot, in cells. */
    private static final double STEP_LEAN = 0.015;
    private static final Color GOLD_STEP = new Color(0xd9b458);
    /** The middle of what shows of Tier IV's gold step. */
    private static final double RING_MIDDLE = 0.4;

    private WorkFooting() {
    }

    /** One step of a footing: {@code wide} cells out at its foot, from {@code from} up to {@code to}. */
    private record Step(double from, double wide, double to, Kind kind) {

        private enum Kind {
            PAVING,
            LOW,
            INLAY,
            GOLD,
            TOP
        }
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
        int laid = Math.clamp(tier, 0, WorkPose.TIERS - 1);
        for (Step step : STEPS.get(laid)) {
            WorkCut.post(sketch, 0, 0, step.from(), step.wide(), step.to(), step.wide() - STEP_LEAN, WorkCut.GREAT_SIDES,
                    colorOf(step, tower, inlay));
        }
        return TOP[laid];
    }

    /** The colour {@code step} is laid in for a tower in {@code tower}'s colour, Tier III's step in {@code inlay}. */
    private static Color colorOf(Step step, Color tower, Color inlay) {
        Color low = BeingPainter.mix(STONE, tower, LOW_TINT);
        return switch (step.kind()) {
            case PAVING -> BeingPainter.mix(low, Color.BLACK, PAVING_SHADE);
            case LOW -> low;
            case INLAY -> BeingPainter.mix(inlay, Color.WHITE, STEP_LIGHT);
            case GOLD -> GOLD_STEP;
            case TOP -> BeingPainter.mix(STONE, tower, TOP_TINT);
        };
    }

    /** How far out the foot of {@code tier} reaches on the ground, to its corners, in cells. */
    static double reach(int tier) {
        return STEPS.get(Math.clamp(tier, 0, WorkPose.TIERS - 1)).getFirst().wide();
    }

    /** How far out the top of {@code tier}'s footing reaches, in cells, where what stands on it may stand. */
    static double topReach(int tier) {
        return STEPS.get(Math.clamp(tier, 0, WorkPose.TIERS - 1)).getLast().wide() - STEP_LEAN;
    }

    /** The corners of every step of {@code tier} at its foot and at its top, as the viewer sees them, in cells. */
    static List<double[]> rims(int tier) {
        List<double[]> corners = new ArrayList<>();
        for (Step step : STEPS.get(Math.clamp(tier, 0, WorkPose.TIERS - 1))) {
            for (int i = 0; i < WorkCut.GREAT_SIDES; i++) {
                double a = 2 * Math.PI * (i + 0.5) / WorkCut.GREAT_SIDES;
                double top = step.wide() - STEP_LEAN;
                corners.add(new double[] {step.wide() * Math.cos(a), step.wide() * Math.sin(a) - TowerAnchors.LIFT * step.from()});
                corners.add(new double[] {top * Math.cos(a), top * Math.sin(a) - TowerAnchors.LIFT * step.to()});
            }
        }
        return corners;
    }

    /**
     * What a line out from the middle of the footing of {@code tier} along {@code radians} crosses of the steps' tops,
     * the highest first: the stretch of each step it runs over, from and to so far out, how high that step stands and
     * its colour, laid as {@link #lay} lays it.
     */
    static List<Tread> treads(int tier, double radians, Color tower, Color inlay) {
        List<Step> steps = STEPS.get(Math.clamp(tier, 0, WorkPose.TIERS - 1));
        List<Tread> treads = new ArrayList<>(steps.size());
        for (int i = steps.size() - 1; i >= 0; i--) {
            Step step = steps.get(i);
            double from = i == steps.size() - 1 ? 0 : across(steps.get(i + 1).wide(), radians);
            treads.add(new Tread(from, across(step.wide() - STEP_LEAN, radians), step.to(), colorOf(step, tower, inlay)));
        }
        return treads;
    }

    /** How far out along {@code radians} a step reaching {@code corner} cells to its corners stands. */
    private static double across(double corner, double radians) {
        double side = Math.PI / (WorkCut.GREAT_SIDES / 2.0);
        double off = Math.IEEEremainder(radians, side);
        return corner * Math.cos(side / 2) / Math.cos(off);
    }

    /** A stretch of a step's top a line crosses, {@code from} and {@code to} cells out, {@code z} high, in {@code color}. */
    record Tread(double from, double to, double z, Color color) {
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
