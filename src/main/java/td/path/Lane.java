package td.path;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.stream.Stream;

/**
 * A lane some of whose walls may come down: the path authored, the shortcuts its walls bar, and the path as it runs with
 * the walls that are down. A wall brought down where the lane already skips ground at either end of its shortcut lies
 * open, but the lane doesn't take it, unless its shortcut skips all that ground itself. A lane may also be turned over,
 * to run from its end to its start over the same ground, its cuts kept; turned, it has no wall anyone could charge.
 * <p>
 * Lanes that leave the board by one exit count progress on the longest of them ({@link #rankedOn}), so whoever joined
 * from a shorter one is as far along as the one walking beside it.
 */
public final class Lane {

    private final Path authored;
    private final List<Shortcut> shortcuts;
    private final List<Breach> breaches;
    private final boolean backwards;
    /** The least length progress along it is counted on: that of the longest lane to its exit; nothing for a lane alone. */
    private final double ranked;
    /** The shortcuts it takes, in the order it comes to them. */
    private final List<Shortcut> taken;
    private final Path path;
    private final Optional<ArcLengthPath> course;

    private Lane(Path authored, List<Shortcut> shortcuts, List<Breach> breaches, boolean backwards, double ranked) {
        this.authored = authored;
        this.shortcuts = List.copyOf(shortcuts);
        this.breaches = List.copyOf(breaches);
        this.backwards = backwards;
        this.ranked = ranked;
        this.taken = takenOf(breaches.stream().map(breach -> shortcuts.get(breach.wall())).toList());
        Optional<ArcLengthPath> whole = ArcLengthPath.of(authored);
        Path forward = whole.filter(_ -> !this.taken.isEmpty()).map(lane -> cut(lane, this.taken)).orElse(authored);
        this.path = backwards ? new Path(forward.points().reversed()) : forward;
        this.course = this.taken.isEmpty() && !backwards ? whole : ArcLengthPath.of(this.path);
    }

    /** With no walls. */
    public static Lane of(Path path) {
        return new Lane(path, List.of(), List.of(), false, 0);
    }

    /** This with one more wall, standing, between two distances along the lane as authored. */
    public Lane withShortcut(double from, double to) {
        ArcLengthPath whole = ArcLengthPath.of(this.authored)
                .orElseThrow(() -> new IllegalArgumentException("No shortcut along a lane of no length"));
        Shortcut next = Shortcut.along(whole, this.shortcuts.size(), from, to);
        return new Lane(this.authored, Stream.concat(this.shortcuts.stream(), Stream.of(next)).toList(), this.breaches,
                this.backwards, this.ranked);
    }

    /** This with the wall of {@code breach} down as well; itself where that is down already. */
    public Lane opened(Breach breach) {
        return this.isOpen(this.shortcuts.get(breach.wall())) ? this
                : new Lane(this.authored, this.shortcuts, Stream.concat(this.breaches.stream(), Stream.of(breach)).toList(),
                        this.backwards, this.ranked);
    }

    /** This with every wall up. */
    public Lane whole() {
        return this.breaches.isEmpty() ? this : new Lane(this.authored, this.shortcuts, List.of(), this.backwards, this.ranked);
    }

    /** This running from its end to its start; itself where it does already, so a lane turned twice is turned once. */
    public Lane turned() {
        return this.backwards ? this : new Lane(this.authored, this.shortcuts, this.breaches, true, this.ranked);
    }

    /** This running from its start to its end, as authored; itself where it does already. */
    public Lane forward() {
        return this.backwards ? new Lane(this.authored, this.shortcuts, this.breaches, false, this.ranked) : this;
    }

    /**
     * This with progress along it counted on {@code length} pixels wherever it is shorter itself: the length of the
     * longest lane that leaves by its exit.
     */
    public Lane rankedOn(double length) {
        return new Lane(this.authored, this.shortcuts, this.breaches, this.backwards, length);
    }

    /** The length progress along it is counted on: its own as it runs now, or that of the longest lane to its exit. */
    public double measure() {
        return this.measureOf(this.course.map(ArcLengthPath::totalLength).orElse(0.0));
    }

    /** {@link #measure} for a course of {@code length} pixels that began on it: one of several laps counts on its own. */
    public double measureOf(double length) {
        return Math.max(length, this.ranked);
    }

    /** Whether it runs from its end to its start. */
    public boolean runsBackwards() {
        return this.backwards;
    }

    /** The path with every wall up. */
    public Path authored() {
        return this.authored;
    }

    /** The path as it runs now. */
    public Path path() {
        return this.path;
    }

    /** The path as it runs now, measured; empty for one that is no more than a spot. */
    public Optional<ArcLengthPath> course() {
        return this.course;
    }

    /**
     * A straight cut across part of a lane.
     *
     * @param course the lane with the cut in place of what it skips
     * @param near   where the cut begins, in board pixels
     * @param step   how long it is
     */
    public record Cut(ArcLengthPath course, Vec2 near, double step) {
    }

    /**
     * The path as it runs now with a straight line in place of what lies between {@code from} and {@code to} along it;
     * empty unless that is a part of it that takes in neither end.
     */
    public Optional<Cut> cut(double from, double to) {
        return this.course.filter(whole -> 0 < from && from < to && to < whole.totalLength()).flatMap(whole -> {
            Shortcut across = Shortcut.along(whole, 0, from, to);
            return ArcLengthPath.of(cut(whole, List.of(across))).map(course -> new Cut(course, across.near(), across.step()));
        });
    }

    /** Each that a wall bars or barred, by its wall's number. */
    public List<Shortcut> shortcuts() {
        return this.shortcuts;
    }

    /**
     * Those whose walls stand and that it would take were they down. A wall beyond a shortcut it takes already stands
     * on a corridor nobody walks: its fall would change nothing.
     */
    public List<Shortcut> standing() {
        return this.shortcuts.stream().filter(shortcut -> this.distanceTo(shortcut).isPresent()).toList();
    }

    /** The walls brought down, in the order they were. */
    public List<Breach> breaches() {
        return this.breaches;
    }

    /**
     * How far along the path as it runs now the wall of {@code shortcut} is; empty when it is down, when the lane
     * would not take the shortcut if it were, and on a lane turned over, whose walls nobody charges.
     */
    public OptionalDouble distanceTo(Shortcut shortcut) {
        if (this.backwards || this.isOpen(shortcut) || !isTakenBeside(this.taken, shortcut)) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(shortcut.from() - this.taken.stream().filter(open -> open.to() <= shortcut.from())
                .mapToDouble(Shortcut::saves).sum());
    }

    private boolean isOpen(Shortcut shortcut) {
        return this.breaches.stream().anyMatch(breach -> breach.wall() == shortcut.wall());
    }

    private static List<Shortcut> takenOf(List<Shortcut> open) {
        List<Shortcut> taken = new ArrayList<>();
        for (Shortcut next : open) {
            if (isTakenBeside(taken, next)) {
                taken.removeIf(next::covers);
                taken.add(next);
            }
        }
        taken.sort(Comparator.comparingDouble(Shortcut::from));
        return List.copyOf(taken);
    }

    private static boolean isTakenBeside(List<Shortcut> taken, Shortcut next) {
        return taken.stream().allMatch(open -> !open.overlaps(next) || next.covers(open));
    }

    private static Path cut(ArcLengthPath lane, List<Shortcut> taken) {
        List<Vec2> points = new ArrayList<>();
        double from = 0;
        for (Shortcut shortcut : taken) {
            points.addAll(pointsOf(lane, from, shortcut.from()));
            from = shortcut.to();
        }
        points.addAll(pointsOf(lane, from, lane.totalLength()));
        return new Path(points);
    }

    private static List<Vec2> pointsOf(ArcLengthPath lane, double from, double to) {
        return from == to ? List.of(lane.poseAt(from).position()) : new ArcLengthPath.Stretch(lane, from, to).points();
    }
}
