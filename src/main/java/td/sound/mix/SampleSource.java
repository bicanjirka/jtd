package td.sound.mix;

/** Where the samples come from. Whoever mixes asks for a name and goes on; the sample is there in a later bank. */
public interface SampleSource {

    /** The last bank published. */
    SoundBank bank();

    /** Has the takes of {@code name} loaded, once: a name asked for before is ignored. */
    void want(String name);

    /** Has the takes of every name asked for so far read again, and published together. */
    void reload();
}
