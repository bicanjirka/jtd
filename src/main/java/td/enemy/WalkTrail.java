package td.enemy;

import td.util.ThreadConfined;

/** How far one mob had walked as of each of its last ticks, for what the frame build shows following it in its own time. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class WalkTrail {

    private static final int TICKS = 32;

    private final double[] walked = new double[TICKS];
    private int ticks = 0;

    void add(double distance) {
        this.walked[this.ticks % TICKS] = distance;
        this.ticks++;
    }

    /** How far it had walked {@code back} ticks before the last one, or as long ago as is remembered; 0 before its first. */
    double before(int back) {
        int tick = this.ticks - 1 - Math.min(back, TICKS - 1);
        return tick < 0 ? 0 : this.walked[tick % TICKS];
    }
}
