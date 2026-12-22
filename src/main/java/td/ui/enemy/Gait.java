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

    /** The other steps this look shows, the nearest to {@code step} first and of two as near the one just walked through. */
    IntStream othersByNearness(int step) {
        int apart = STEPS / this.poses;
        return IntStream.range(2, this.poses + 1)
                .map(i -> Math.floorMod(step + (i % 2 == 0 ? -1 : 1) * (i / 2) * apart, STEPS));
    }
}
