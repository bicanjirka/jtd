package td.ui.sheet;

import td.util.ThreadConfined;

import java.util.Optional;
import java.util.function.Function;

/**
 * The last value built and what it was built from, built again only for something that differs from that. The value
 * must be immutable and depend on nothing but what it is built from.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class LastBuiltMemo<K, V> {

    private Optional<Built<K, V>> last = Optional.empty();

    /** What {@code build} makes of {@code key}: the last value when the last key equals it. */
    V of(K key, Function<K, V> build) {
        return this.last.filter(kept -> kept.from().equals(key)).map(Built::value).orElseGet(() -> {
            V fresh = build.apply(key);
            this.last = Optional.of(new Built<>(key, fresh));
            return fresh;
        });
    }

    private record Built<K, V>(K from, V value) {
    }
}
