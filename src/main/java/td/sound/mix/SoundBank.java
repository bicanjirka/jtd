package td.sound.mix;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Every sample loaded so far: the takes of each name, in their order. Immutable, so it crosses threads as it is. */
public final class SoundBank {

    private static final SoundBank EMPTY = new SoundBank(Map.of());

    private final Map<String, List<Sample>> takes;

    private SoundBank(Map<String, List<Sample>> takes) {
        this.takes = takes;
    }

    /** Nothing is loaded. */
    public static SoundBank empty() {
        return EMPTY;
    }

    /** This bank with the takes of each name of {@code loaded} in the place of those it had. */
    public SoundBank with(Map<String, List<Sample>> loaded) {
        Map<String, List<Sample>> all = new HashMap<>(this.takes);
        loaded.forEach((name, samples) -> all.put(name, List.copyOf(samples)));
        return new SoundBank(Map.copyOf(all));
    }

    /** This bank but for the takes of {@code names}. */
    public SoundBank without(Collection<String> names) {
        Map<String, List<Sample>> left = new HashMap<>(this.takes);
        left.keySet().removeAll(names);
        return new SoundBank(Map.copyOf(left));
    }

    /** The takes of {@code name}; none where it is not loaded, or has no file that can be read. */
    public List<Sample> takes(String name) {
        return this.takes.getOrDefault(name, List.of());
    }

    /** What all of it takes in memory. */
    public long bytes() {
        return this.takes.values().stream().flatMap(List::stream).mapToLong(Sample::bytes).sum();
    }
}
