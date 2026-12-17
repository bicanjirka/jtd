package td.ui.tower;

import td.ui.paint.Easing;

/** A stretch of a blast's life, as shares of it, in which something comes or goes. */
record Beat(double from, double to) {

    /** How much of it has gone, starting and ending slowly. */
    double gone(double f) {
        return Easing.inOut(this.from, this.to, f);
    }

    double left(double f) {
        return 1 - this.gone(f);
    }

    /** How much of it has gone, for what is thrown: fast first. */
    double thrown(double f) {
        return Easing.out((f - this.from) / (this.to - this.from));
    }

    double even(double f) {
        return Easing.clamp01((f - this.from) / (this.to - this.from));
    }
}
