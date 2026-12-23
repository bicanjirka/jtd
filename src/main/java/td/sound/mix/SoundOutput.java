package td.sound.mix;

import java.util.OptionalLong;

/** Where the finished blocks go. */
public interface SoundOutput {

    /** Takes {@code block} whole, waiting for room where there is a pace to keep; {@code false} where it took less. */
    boolean write(byte[] block);

    /** How many frames have been heard so far; empty where nobody can say. */
    OptionalLong framesPlayed();

    void close();
}
