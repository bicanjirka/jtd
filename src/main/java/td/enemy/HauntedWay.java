package td.enemy;

import td.path.ArcLengthPath;
import td.path.ArcLengthPath.Stretch;
import td.path.Vec2;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Every lane of the level cut into stretches of one length, each walked once in an order that is always the same: first
 * where its own lane begins, last its own lane's end, and between them, wherever the level allows it, never a stretch
 * that begins where the one before ended. The end of any other lane is not walked.
 *
 * @param cells how long a stretch is, as near as its own lane divides into whole ones
 */
record HauntedWay(float cells, int goneTicks) implements Way {

    /** How many of the stretches it passes over from one to the next, as a share of them all: far, on any lane. */
    private static final double STRIDE = 0.382;
    /** How near the end of one stretch another may begin, as a share of a stretch, and seem to go on from it. */
    private static final double TOUCHING = 0.4;

    HauntedWay {
        if (cells <= 0f || goneTicks < 1) {
            throw new IllegalArgumentException("No way to haunt: " + cells + " cells, " + goneTicks + " ticks between them");
        }
    }

    @Override
    public Optional<ArcLengthPath> courseOn(LoadedLevel level, int pathIndex) {
        List<HauntedStretch> walked = this.stretchesOn(level, pathIndex);
        return walked.isEmpty() ? Optional.empty()
                : Optional.of(ArcLengthPath.stitched(walked.stream().map(HauntedStretch::ground).toList()));
    }

    @Override
    public List<HauntedStretch> stretchesOn(LoadedLevel level, int pathIndex) {
        Optional<ArcLengthPath> own = level.laneAt(pathIndex).course();
        if (own.isEmpty()) {
            return List.of();
        }
        double length = own.get().totalLength();
        int count = Math.max(1, (int) Math.round(length / (this.cells * level.board().scale())));
        double each = length / count;
        List<HauntedStretch> walked = new ArrayList<>(cut(pathIndex, own.get(), each, count));
        HauntedStretch finish = walked.removeLast();
        for (int lane = 0; lane < level.pathCount(); lane++) {
            Optional<ArcLengthPath> other = lane == pathIndex ? Optional.empty() : level.laneAt(lane).course();
            int at = lane;
            other.ifPresent(path -> walked.addAll(cut(at, path, each, (int) (path.totalLength() / each) - 1)));
        }
        return ordered(walked, finish, TOUCHING * each);
    }

    @Override
    public boolean haunts() {
        return true;
    }

    private static List<HauntedStretch> cut(int lane, ArcLengthPath path, double each, int count) {
        return IntStream.range(0, count).mapToObj(i -> new HauntedStretch(lane,
                new Stretch(path, i * each, Math.min((i + 1) * each, path.totalLength())))).toList();
    }

    /** Of the orders that stride over {@code walked} evenly and reach all of it, the one nearest {@link #STRIDE} that goes on least. */
    private static List<HauntedStretch> ordered(List<HauntedStretch> walked, HauntedStretch finish, double touching) {
        int count = walked.size();
        return IntStream.rangeClosed(1, Math.max(1, count - 1))
                .filter(stride -> greatestFactorOf(stride, count) == 1).boxed()
                .sorted(Comparator.comparingDouble(stride -> Math.abs(stride - STRIDE * count)))
                .map(stride -> Stream.concat(
                        IntStream.range(0, count).mapToObj(i -> walked.get(i * stride % count)), Stream.of(finish)).toList())
                .min(Comparator.comparingInt(order -> goesOn(order, touching)))
                .orElse(List.of(finish));
    }

    private static int greatestFactorOf(int a, int b) {
        return b == 0 ? a : greatestFactorOf(b, a % b);
    }

    /** How many times in {@code order} one stretch begins where the one before ended. */
    private static int goesOn(List<HauntedStretch> order, double touching) {
        int times = 0;
        for (int i = 1; i < order.size(); i++) {
            Vec2 from = order.get(i - 1).end();
            Vec2 to = order.get(i).start();
            times += Math.hypot(to.x() - from.x(), to.y() - from.y()) < touching ? 1 : 0;
        }
        return times;
    }
}
