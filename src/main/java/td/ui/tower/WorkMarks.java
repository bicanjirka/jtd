package td.ui.tower;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * A family's marks, each built once per key and kept, so a mark of one kind and variant is one stable instance and its
 * picture is found by identity. Past a count every mark is dropped and built again as it is needed, so a key that
 * changes too often cannot grow it without end. A design is shared by the frame build and the paint, so any thread may
 * ask.
 */
final class WorkMarks<K> {

    private static final int MOST_KEPT = 512;

    private final Map<K, WorkMark> kept = new ConcurrentHashMap<>();

    /** The mark kept for {@code key}, built by {@code build} the first time it is asked for. */
    WorkMark of(K key, Function<K, WorkMark> build) {
        WorkMark known = this.kept.get(key);
        if (known != null) {
            return known;
        }
        if (this.kept.size() > MOST_KEPT) {
            this.kept.clear();
        }
        WorkMark built = build.apply(key);
        WorkMark raced = this.kept.putIfAbsent(key, built);
        return raced != null ? raced : built;
    }
}
