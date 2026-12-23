package td.ui.control;

/**
 * Where a slider's values lie along its track.
 *
 * @param from   the pixel where the least value lies
 * @param length how many pixels further the greatest value lies
 */
record SliderTrack(int from, int length, int least, int most) {

    /** The value nearest to {@code x}; beyond an end, and on a track with no room, the end itself. */
    int valueAt(int x) {
        if (this.length <= 0 || x <= this.from) {
            return this.least;
        }
        if (x >= this.from + this.length) {
            return this.most;
        }
        double share = (double) (x - this.from) / this.length;
        return this.least + (int) Math.round(share * (this.most - this.least));
    }

    /** The pixel nearest to {@code value}, where the knob's middle stands; for a value out of range, its end's. */
    int pixelOf(int value) {
        if (this.length <= 0 || value <= this.least) {
            return this.from;
        }
        if (value >= this.most) {
            return this.from + this.length;
        }
        double share = (double) (value - this.least) / (this.most - this.least);
        return this.from + (int) Math.round(share * this.length);
    }
}
