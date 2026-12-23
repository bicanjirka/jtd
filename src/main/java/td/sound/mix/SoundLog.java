package td.sound.mix;

import td.sound.scene.SoundSource;
import td.util.ThreadConfined;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * What was heard last, and what was not and why, for whoever watches; and how many blocks came late. It is kept only
 * while someone watches, since each line of it is garbage on a thread that otherwise makes none.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
public final class SoundLog {

    /** More than one scene lists, so what a block adds cannot push out what nobody has read yet. */
    private static final int KEPT = 128;

    /** What came of a sound. */
    public enum Outcome {
        PLAYED("played"),
        NOT_LOADED("not loaded"),
        NO_VOICE("no voice free"),
        /** It is wanted no more and what sounds of it fades: a cue that is listed no more, a stem of the music. */
        ENDED("ended"),
        /** The start or the end of a loop that is itself silent for now. */
        LOOP_SILENT("its loop is silent now"),
        /** One of it began a moment ago. */
        TOO_SOON("too soon after its last"),
        /** One of it began a moment ago, and is the answer to this one too. */
        ANSWERED("answered by the one before"),
        /** As many of it as may wait do so already. */
        JOINED("joined the last that waits"),
        /** It waited, and a newer one waits in its place. */
        REPLACED("replaced by a newer one"),
        /** It waited until its cue was listed no more. */
        LEFT("listed no more"),
        /** It waited until its game was left. */
        OTHER_GAME("another game began"),
        AT_CAP("its cue has all its voices"),
        CROWD_FULL("the crowd has all its voices"),
        /** The game runs too fast for it. */
        TOO_FAST("not at this speed"),
        /** It fell into the silence before another sound. */
        HUSHED("fell into a hush");

        private final String words;

        Outcome(String words) {
            this.words = words;
        }

        public String words() {
            return this.words;
        }
    }

    /**
     * One sound, or one change of what the music does.
     *
     * @param frame the first frame it is heard in, or would have been, counted from the first block on
     * @param name  a cue's id, what else is played by its files' name, a stem of the music too, or the state the music
     *              went to
     */
    public record Entry(long frame, String name, SoundSource source, Outcome outcome) {
    }

    private final Deque<Entry> latest = new ArrayDeque<>(KEPT);
    private volatile List<Entry> entries = List.of();
    private volatile boolean watched;
    private volatile int lateBlocks;
    private boolean changed;

    void tell(long frame, String name, SoundSource source, Outcome outcome) {
        if (!this.watched) {
            return;
        }
        if (this.latest.size() == KEPT) {
            this.latest.removeFirst();
        }
        this.latest.addLast(new Entry(frame, name, source, outcome));
        this.changed = true;
    }

    /** Lets those who watch see what was told since. */
    void publish() {
        if (this.changed) {
            this.entries = List.copyOf(this.latest);
            this.changed = false;
        }
    }

    /** The last sounds, the oldest first: as they stood when it was last watched. Any thread. */
    public List<Entry> entries() {
        return this.entries;
    }

    /** Whether anyone reads {@link #entries()} from now on. Any thread. */
    public void setWatched(boolean anyone) {
        this.watched = anyone;
    }

    /** A block came too late, so there was a gap. */
    public void tellLate() {
        // One thread writes it, so nothing is lost between the read and the write.
        this.lateBlocks = this.lateBlocks + 1;
    }

    /** How many blocks came too late so far. Any thread. */
    public int lateBlocks() {
        return this.lateBlocks;
    }
}
