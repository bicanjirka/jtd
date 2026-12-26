package td.sound.mix;

/**
 * Where in its music a set is at any frame. It goes on by itself, and backward for as long as time is turned back.
 *
 * @param start the frame its music began, or would have for it to be where it is once it goes forward
 * @param turns the frame up to which it runs backward; one that is past where it runs forward
 */
record MusicClock(long start, long turns) {

    /** One that is at its beginning at {@code frame}. */
    static MusicClock from(long frame) {
        return new MusicClock(frame, frame);
    }

    boolean isBackwardAt(long frame) {
        return frame < this.turns;
    }

    /** How many frames of its music are behind it at {@code frame}; fewer than none where it was turned back past its beginning. */
    long placeAt(long frame) {
        return this.isBackwardAt(frame) ? 2 * this.turns - this.start - frame : frame - this.start;
    }

    /** This clock, which runs backward from where it is at {@code frame} for {@code length} frames, and then on from there. */
    MusicClock turnedBack(long frame, long length) {
        return new MusicClock(frame + 2 * length - this.placeAt(frame), frame + length);
    }

    /**
     * The same, but it comes to a line between two bars of {@code bar} frames just as it goes forward again: for that it
     * jumps at {@code frame}, by half a bar at most.
     */
    MusicClock turnedBackToBar(long frame, long length, int bar) {
        long comesTo = Math.floorDiv(this.placeAt(frame) - length + bar / 2, bar) * bar;
        return new MusicClock(frame + length - comesTo, frame + length);
    }

    /** This clock, which runs backward, going forward from where it is at {@code frame}. */
    MusicClock released(long frame) {
        return from(frame - this.placeAt(frame));
    }

    /** This clock, which runs backward, being at {@code frame} where it would have come to. */
    MusicClock arrived(long frame) {
        return new MusicClock(this.start - this.turns + frame, frame);
    }
}
