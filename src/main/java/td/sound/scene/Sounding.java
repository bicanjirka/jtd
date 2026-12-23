package td.sound.scene;

import java.util.OptionalDouble;
import java.util.OptionalLong;

/**
 * One thing that can be heard: a happening, or what stands for as long as it is listed.
 *
 * @param number rises with each new happening of this cue from this source; empty for what only stands
 * @param across where on the board it is, from 0 at the left edge to 1 at the right; empty for what has no place
 */
public record Sounding(Cue cue, SoundSource source, OptionalLong number, OptionalDouble across) {

    /** What happened at a moment: {@code number} is higher than that of the happening before. */
    public static Sounding happened(Cue cue, SoundSource source, long number) {
        return new Sounding(cue, source, OptionalLong.of(number), OptionalDouble.empty());
    }

    /** What is so for now, or once became so. */
    public static Sounding stands(Cue cue, SoundSource source) {
        return new Sounding(cue, source, OptionalLong.empty(), OptionalDouble.empty());
    }

    /** The same, {@code across} the board from 0 to 1. */
    public Sounding at(double across) {
        return new Sounding(this.cue, this.source, this.number, OptionalDouble.of(across));
    }
}
