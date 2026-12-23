package td.sound.listen;

import td.board.BoardGeometry;
import td.sound.scene.Sounding;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/**
 * What one pulse has heard so far, the newest of each cue and source, and how a mark of the world is said in a
 * {@link Sounding}'s terms. A reader adds every mark it finds, in any order.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SoundingList {

    private final int time;
    private final BoardGeometry board;
    private final List<Sounding> heard = new ArrayList<>();

    SoundingList(int time, BoardGeometry board) {
        this.time = time;
        this.board = board;
    }

    /**
     * Keeps {@code sounding} unless its cue is held from its source already. Then the one with the higher number stays,
     * in the place of the first; one without a number never takes another's place.
     */
    void add(Sounding sounding) {
        for (int i = 0; i < this.heard.size(); i++) {
            Sounding held = this.heard.get(i);
            if (held.cue() == sounding.cue() && held.source().equals(sounding.source())) {
                if (isNewer(sounding, held)) {
                    this.heard.set(i, sounding);
                }
                return;
            }
        }
        this.heard.add(sounding);
    }

    private static boolean isNewer(Sounding sounding, Sounding held) {
        return sounding.number().isPresent()
                && (held.number().isEmpty() || sounding.number().getAsLong() > held.number().getAsLong());
    }

    /**
     * The tick of what happened {@code ticksSince} ticks ago: a number that stands still while the game does, and is
     * higher for the next happening.
     */
    long tickOf(int ticksSince) {
        return (long) this.time - ticksSince;
    }

    /** How far across the board the pixel {@code x} is; what is past an edge is at the edge. */
    double across(double x) {
        return Math.clamp(x / this.board.pixelWidth(), 0.0, 1.0);
    }

    List<Sounding> all() {
        return List.copyOf(this.heard);
    }
}
