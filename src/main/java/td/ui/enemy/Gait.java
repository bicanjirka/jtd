package td.ui.enemy;

import java.util.stream.IntStream;

/**
 * How one look walks: a stride covers {@code strideRadii} body radii of ground, a foot swings forward {@code lift} body
 * radii high, and the stride is kept as {@code poses} pictures. Which pose a distance walked shows and where a design's
 * feet are ({@link BeingPose#foot}) both read this one row, so they never disagree.
 */
record Gait(double strideRadii, double lift, int poses) {

    /** Where a stride is, is told in steps of this many, of which a look shows each or each second one. */
    static final int STEPS = 24;
    private static final int USUAL_POSES = STEPS / 2;
    /** Poses farther apart than this many steps look like another moment of the walk, not like the same one a little off. */
    private static final int ALIKE_WITHIN = 3;

    Gait {
        if (strideRadii <= 0 || lift < 0 || poses <= 0 || STEPS % poses != 0) {
            throw new IllegalArgumentException("No gait: a stride of " + strideRadii + " body radii, lifted " + lift + ", in "
                    + poses + " poses");
        }
    }

    /** A stride kept in the usual number of poses. */
    static Gait of(double strideRadii, double lift) {
        return new Gait(strideRadii, lift, USUAL_POSES);
    }

    /** The same stride kept in every step of it: for a look whose parts move far on the screen from one pose to the next. */
    Gait fine() {
        return new Gait(this.strideRadii, this.lift, STEPS);
    }

    /** How far a being of body radius {@code bodyRadius} walks in one stride, in the same pixels. */
    double strideLength(double bodyRadius) {
        return Math.max(bodyRadius, 1) * this.strideRadii;
    }

    /**
     * The step of its stride a being of body radius {@code bodyRadius} shows once it has walked {@code walked}: a function
     * of the distance alone, so standing holds it.
     */
    int stepAt(double walked, double bodyRadius) {
        int pose = Math.floorMod((long) Math.floor(walked / this.strideLength(bodyRadius) * this.poses), this.poses);
        return pose * STEPS / this.poses;
    }

    /**
     * The few steps this look shows that look much like {@code step}, the nearest first and of two as near the one just
     * walked through.
     */
    IntStream stepsLike(int step) {
        int apart = STEPS / this.poses;
        return IntStream.rangeClosed(1, ALIKE_WITHIN / apart).map(away -> away * apart)
                .flatMap(away -> IntStream.of(step - away, step + away)).map(near -> Math.floorMod(near, STEPS));
    }
}
