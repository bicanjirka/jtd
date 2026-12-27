package td.sound.mix;

import java.util.Collection;

/** Where the samples come from. Whoever mixes asks for a name and goes on; the sample is there in a later bank. */
public interface SampleSource {

    /** The last bank published. */
    SoundBank bank();

    /** Has the takes of {@code name} loaded, once: a name asked for before is ignored. */
    void want(String name);

    /** The same for what nobody waits for yet: whatever is wanted by {@link #want} meanwhile comes before it. */
    default void wantAhead(String name) {
        this.want(name);
    }

    /** Drops the takes of {@code names} from a later bank. What sounds of them goes on, and a name asked for again is loaded again. */
    void forget(Collection<String> names);

    /** Has the takes of every name asked for so far read again, and published together. */
    void reload();
}
