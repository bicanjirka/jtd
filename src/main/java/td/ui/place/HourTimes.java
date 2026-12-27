package td.ui.place;

import td.ui.paint.Easing;

/**
 * How the hour runs over the sands between waves: forward for most of it, then back to where it began, slowly at first
 * and at last, and a rest. All that stirs there is a function of how far it has run, so time turned back undoes it.
 */
final class HourTimes {

    /** In seconds: how long it runs forward. */
    static final double RUNS = 14.5;
    private static final double HOUR = 20.5;
    /** In seconds: how long it takes to be at its pace, and to come to a stop from it. */
    private static final double SETS_OUT = 1.6;
    private static final double BACK = 5;

    private HourTimes() {
    }

    /** Which hour {@code seconds} lies in. */
    static int hour(double seconds) {
        return (int) Math.floor(seconds / HOUR);
    }

    /** How long ago at {@code seconds} its hour turned back; negative before it does. */
    static double sinceTurn(double seconds) {
        return seconds - hour(seconds) * HOUR - RUNS;
    }

    /** How many seconds of its hour have run at {@code seconds}, those taken back again left out. */
    static double ran(double seconds) {
        double turned = sinceTurn(seconds);
        return turned < 0 ? forward(RUNS + turned) : RUNS * (1 - Easing.inOut(turned / BACK));
    }

    /** How far it has run {@code since} seconds after it set out: evenly but for its first and its last moments. */
    private static double forward(double since) {
        double pace = RUNS / (RUNS - SETS_OUT);
        double left = RUNS - since;
        if (since < SETS_OUT) {
            return pace * since * since / (2 * SETS_OUT);
        }
        return left < SETS_OUT ? RUNS - pace * left * left / (2 * SETS_OUT) : pace * (since - SETS_OUT / 2);
    }

    /** How strongly time is turned back at {@code seconds}: nothing while it runs, most as it runs back fastest. */
    static double turned(double seconds) {
        double since = sinceTurn(seconds);
        return since > 0 && since < BACK ? Math.sin(Math.PI * since / BACK) : 0;
    }
}
