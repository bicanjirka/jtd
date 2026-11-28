package td.tower;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * The last answer worked out, kept with the key it was worked out for until it is asked for another key. Any thread
 * may ask: key and answer are one value behind one {@code volatile}, so nobody reads an answer beside another's key.
 * An answer still kept costs no allocation; pass a {@code compute} that is built once, not a lambda that captures.
 *
 * @param <K> what the answer is worked out for
 * @param <V> the answer
 */
public final class KeptAnswer<K, V> {

    private final BiPredicate<K, K> same;
    private volatile Slot<K, V> last = new Empty<>();

    private KeptAnswer(BiPredicate<K, K> same) {
        this.same = same;
    }

    /** Kept while asked for the very same key object: for a key that is replaced whole whenever it changes. */
    public static <K, V> KeptAnswer<K, V> byIdentity() {
        return new KeptAnswer<>((kept, asked) -> kept == asked);
    }

    /** Kept while asked for an equal key. */
    public static <K, V> KeptAnswer<K, V> byEquality() {
        return new KeptAnswer<>(Objects::equals);
    }

    /** Kept while {@code same} holds between the key it was worked out for and the key asked for. */
    public static <K, V> KeptAnswer<K, V> by(BiPredicate<K, K> same) {
        return new KeptAnswer<>(same);
    }

    /** The answer for {@code key}: the one kept if it was worked out for the same key, else {@code compute}'s, kept. */
    public V get(K key, Function<? super K, ? extends V> compute) {
        Slot<K, V> seen = this.last;
        if (seen.isFor(key, this.same)) {
            return seen.answer();
        }
        V fresh = compute.apply(key);
        this.last = new Filled<>(key, fresh);
        return fresh;
    }

    /** What is kept: nothing yet, or one answer with its key. */
    private interface Slot<K, V> {

        boolean isFor(K key, BiPredicate<K, K> same);

        V answer();
    }

    private record Empty<K, V>() implements Slot<K, V> {

        @Override
        public boolean isFor(K key, BiPredicate<K, K> same) {
            return false;
        }

        @Override
        public V answer() {
            throw new IllegalStateException("Nothing is kept yet");
        }
    }

    private record Filled<K, V>(K key, V answer) implements Slot<K, V> {

        @Override
        public boolean isFor(K asked, BiPredicate<K, K> same) {
            return same.test(this.key, asked);
        }
    }
}
