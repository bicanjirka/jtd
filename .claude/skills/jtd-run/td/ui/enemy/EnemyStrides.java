package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPart;
import td.ui.being.BeingPoint;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;
import td.util.TickRate;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.stream.IntStream;

/**
 * The stride as the game draws it, read from each look's own gait and design ({@link EnemyBeings}),
 * for the tools: {@link #gaitPoses} and {@link #strideLength} for anything that walks a body to a pose, and a motion
 * print, one line a look, worst first. Lab code.
 * <p>
 * {@code java -cp "$CP" td.ui.enemy.EnemyStrides} prints, for every look an enemy that is no boss is drawn as, sent as
 * the ladder with the most ranks:
 * <ul>
 * <li><b>poses/s</b>: how many times a second its picture changes as it walks at normal game speed, at its lowest and
 * its highest rank: its speed ({@code baseSpeed}, board pixels a tick, times the ticks a second) over its stride length
 * (its body radius on the game's board times the stride in body radii), times the poses of a stride that differ from the
 * one before them. A design that draws two neighbouring poses alike shows them as one picture.
 * <li><b>slip</b>: whether its feet stay put on the ground while they carry it. A foot is a ball, or a limb's end, that
 * comes within {@value #GROUND} body radii of the ground at some point of the stride (its height, plus the being's
 * hover, less its radius) and moves forward and back along the stride by more than {@value #STILL} body radii. At each
 * moment the foot bearing the body is the lowest one, and of feet as low the one moving back fastest. Slip is how far
 * the bearing foot moves back against the body over a stride, over how far the body walks in it (one stride length):
 * 1.00 is planted; below 1 the foot slides forward with the body (0 is carried along); above 1 it slides back. The
 * stride is sampled finely ({@value #FINE} steps) as the design draws it, and again at the poses the game shows
 * ("shown"), where the foot holds still between two poses and jumps at the next. Taken at Grunt, never casting.
 * A being that hovers at every point of its stride prints "flies"; one with no part that is a foot, "no feet".
 * </ul>
 * Sorted by how far slip is from 1, worst first; the looks without one last.
 */
public final class EnemyStrides {

    /** A foot comes this near the ground, in body radii. */
    static final double GROUND = 0.12;
    /** A part that moves less than this along a stride, in body radii, stands still: no foot. */
    static final double STILL = 0.02;
    /** The steps a stride is sampled in to read the design's own motion. */
    static final int FINE = 360;
    /** Two feet this near in height are as low as each other. */
    private static final double LEVEL = 0.01;

    private EnemyStrides() {
    }

    /** One stride of {@code look} is this many poses. */
    public static int gaitPoses(EnemyLook look) {
        return EnemyBeings.of(look).gait().poses();
    }

    /** How far a being of {@code look} and body radius {@code scale} walks in one stride, in the same pixels. */
    public static float strideLength(EnemyLook look, float scale) {
        return (float) EnemyBeings.of(look).gait().strideLength(scale);
    }

    /** One look's motion, as the print gives it. */
    private record Motion(EnemyLook look, String enemy, double lowPoses, double highPoses, int differing, Optional<Slip> slip,
                          String noSlip) {

        double badness() {
            return this.slip.map(s -> Math.abs(1 - s.fine())).orElse(-1.0);
        }

        String line() {
            String slipped = this.slip.map(s -> String.format(Locale.ROOT, "slip %5.2f  shown %5.2f", s.fine(), s.shown()))
                    .orElse("slip   n/a (" + this.noSlip + ")");
            return String.format(Locale.ROOT, "%-15s %-16s stride %.2f  poses/s %5.1f .. %5.1f  (%d of %d poses differ)  %s",
                    this.look.name().toLowerCase(Locale.ROOT), this.enemy, strideLength(this.look, 1f),
                    this.lowPoses, this.highPoses, this.differing, gaitPoses(this.look), slipped);
        }
    }

    private record Slip(double fine, double shown) {
    }

    /** A point of a part that may be a foot, read off a being in one pose: where it is along the ground, and how low. */
    private record FootPoint(double x, double bottom) {
    }

    public static void main(String[] args) {
        List<Motion> motions = EnemyLadders.ofEnemies().stream().map(EnemyStrides::motion)
                .sorted(Comparator.comparingDouble(Motion::badness).reversed()).toList();
        System.out.printf(Locale.ROOT, "Strides in body radii; normal speed, %.0f ticks a second%n", TickRate.TICKS_PER_SECOND);
        motions.forEach(motion -> System.out.println(motion.line()));
    }

    private static Motion motion(EnemyLadders.Ladder ladder) {
        EnemyLook look = ladder.look();
        WalkingDesign design = EnemyBeings.of(look);
        int poses = gaitPoses(look);
        int differing = (int) IntStream.range(0, poses)
                .filter(pose -> !drawn(design, pose, poses).equals(drawn(design, pose + 1, poses))).count();
        double low = ladder.lowSpeed() / strideLength(look, ladder.lowRadius()) * differing;
        double high = ladder.highSpeed() / strideLength(look, ladder.highRadius()) * differing;
        List<Being> fine = IntStream.rangeClosed(0, FINE).mapToObj(step -> drawn(design, step, FINE)).toList();
        if (fine.stream().allMatch(being -> being.hover() > 0)) {
            return new Motion(look, ladder.enemy(), low, high, differing, Optional.empty(), "flies");
        }
        if (fine.stream().map(being -> being.parts().size()).distinct().count() > 1) {
            return new Motion(look, ladder.enemy(), low, high, differing, Optional.empty(), "parts vary along the stride");
        }
        List<Integer> feet = feetOf(fine);
        if (feet.isEmpty()) {
            return new Motion(look, ladder.enemy(), low, high, differing, Optional.empty(), "no feet");
        }
        List<Being> shown = IntStream.rangeClosed(0, poses).mapToObj(pose -> drawn(design, pose, poses)).toList();
        return new Motion(look, ladder.enemy(), low, high, differing, Optional.of(new Slip(slip(fine, feet, look), slip(shown, feet, look))), "");
    }

    /** {@code look}'s being at {@code step} of a stride cut in {@code steps}, as {@link BeingSprites} poses it. */
    private static Being drawn(WalkingDesign design, int step, int steps) {
        return design.drawn(design.pose(RankLook.GRUNT).withGait((double) (step % steps) / steps));
    }

    /** The feet among the points of {@code stride}'s parts: each a part's index times two, plus one for a limb's far end. */
    private static List<Integer> feetOf(List<Being> stride) {
        int points = stride.getFirst().parts().size() * 2;
        return IntStream.range(0, points).filter(point -> {
            List<Optional<FootPoint>> along = stride.stream().map(being -> footPoint(being, point)).toList();
            if (along.stream().anyMatch(Optional::isEmpty)) {
                return false;
            }
            double lowest = along.stream().mapToDouble(at -> at.orElseThrow().bottom()).min().orElseThrow();
            double back = along.stream().mapToDouble(at -> at.orElseThrow().x()).min().orElseThrow();
            double front = along.stream().mapToDouble(at -> at.orElseThrow().x()).max().orElseThrow();
            return lowest <= GROUND && front - back > STILL;
        }).boxed().toList();
    }

    /** Point {@code point} of {@code being}, if it is a ball's middle or a limb's end. */
    private static Optional<FootPoint> footPoint(Being being, int point) {
        BeingPart part = being.parts().get(point / 2);
        boolean far = point % 2 == 1;
        return switch (part) {
            case BeingPart.Ball ball when !far -> Optional.of(at(ball.at(), ball.radius(), being.hover()));
            case BeingPart.Limb limb -> Optional.of(far ? at(limb.to(), limb.toRadius(), being.hover())
                    : at(limb.from(), limb.fromRadius(), being.hover()));
            default -> Optional.empty();
        };
    }

    private static FootPoint at(BeingPoint point, double radius, double hover) {
        return new FootPoint(point.x(), point.z() + hover - radius);
    }

    /** How far the bearing foot moves back over {@code stride}, sampled evenly, against the stride walked. */
    private static double slip(List<Being> stride, List<Integer> feet, EnemyLook look) {
        double back = 0;
        for (int step = 0; step + 1 < stride.size(); step++) {
            Being from = stride.get(step);
            Being to = stride.get(step + 1);
            back += bearingBack(feet.stream().map(foot -> new double[] {
                    (footPoint(from, foot).orElseThrow().bottom() + footPoint(to, foot).orElseThrow().bottom()) / 2,
                    footPoint(from, foot).orElseThrow().x() - footPoint(to, foot).orElseThrow().x()}).toList());
        }
        return back / strideLength(look, 1f);
    }

    /** Of feet given as {height, distance moved back}, what the one bearing the body moved back. */
    private static double bearingBack(List<double[]> feet) {
        OptionalDouble lowest = feet.stream().mapToDouble(foot -> foot[0]).min();
        return feet.stream().filter(foot -> foot[0] <= lowest.orElseThrow() + LEVEL).mapToDouble(foot -> foot[1]).max()
                .orElseThrow();
    }
}
