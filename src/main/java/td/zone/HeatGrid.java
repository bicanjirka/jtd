package td.zone;

import td.util.ThreadConfined;

import java.util.Arrays;

/**
 * Ground in plates, laid in rows like bricks, each of which burns from the tick a fire leaves it and cools from then on: a fire that comes
 * back starts it over, and under the fire itself it doesn't burn yet. So the ground that burns is whatever shape the
 * fire lay in, however that turned, stretched or narrowed. Its plates lie along a heading of its own, so a straight way
 * keeps straight sides.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class HeatGrid {

    /** What a pulse does falls in this many even steps as a plate cools. */
    private static final int STEPS = 3;
    private static final int NEVER = -1;
    /** Every other row lies this much of a plate further along. */
    private static final double STAGGER = 0.5;

    private final double x;
    private final double y;
    private final double heading;
    private final double cos;
    private final double sin;
    private final float platePixels;
    private final int columns;
    private final int rows;
    private final int coolsForTicks;
    private final int[] litAt;
    private int now;
    private int lastLit;
    private boolean burning;

    private HeatGrid(double x, double y, double heading, float platePixels, int columns, int rows, int coolsForTicks) {
        this.x = x;
        this.y = y;
        this.heading = heading;
        this.cos = Math.cos(heading);
        this.sin = Math.sin(heading);
        this.platePixels = platePixels;
        this.columns = columns;
        this.rows = rows;
        this.coolsForTicks = coolsForTicks;
        this.litAt = new int[columns * rows];
        Arrays.fill(this.litAt, NEVER);
    }

    /** Cold ground round {@code (x, y)}, at least {@code reach} pixels out every way, whose plates cool in {@code coolsForTicks}. */
    public static HeatGrid round(double x, double y, float reach, float platePixels, int coolsForTicks) {
        int half = (int) Math.ceil(reach / platePixels);
        return new HeatGrid(x - (half + STAGGER) * platePixels, y - half * platePixels, 0, platePixels, half * 2 + 1, half * 2, coolsForTicks);
    }

    /** Cold ground from {@code (x, y)} along {@code heading}, {@code length} pixels long and {@code halfWidth} wide either side. */
    public static HeatGrid along(double x, double y, double heading, float length, float halfWidth, float platePixels,
                                 int coolsForTicks) {
        int rows = Math.max(1, Math.round(2 * halfWidth / platePixels));
        double side = rows * platePixels / 2;
        double before = STAGGER * platePixels;
        return new HeatGrid(x + Math.sin(heading) * side - Math.cos(heading) * before,
                y - Math.cos(heading) * side - Math.sin(heading) * before, heading, platePixels,
                (int) Math.ceil(length / platePixels) + 1, rows, coolsForTicks);
    }

    /** Where a fire lies now. */
    @FunctionalInterface
    public interface Fire {
        boolean covers(double x, double y);
    }

    /** {@code fire} lies on every plate whose middle it covers, this tick. */
    public void light(Fire fire) {
        for (int row = 0; row < this.rows; row++) {
            for (int column = 0; column < this.columns; column++) {
                if (fire.covers(this.middleX(column, row), this.middleY(column, row))) {
                    this.litAt[row * this.columns + column] = this.now;
                    this.lastLit = this.now;
                }
            }
        }
    }

    void age() {
        this.now++;
        this.burning = false;
        for (int at : this.litAt) {
            // Lit the tick before may only mean that the fire hasn't had its turn yet to light it again.
            if (at != NEVER && this.now - at > 1 && this.now - at < this.coolsForTicks) {
                this.burning = true;
                return;
            }
        }
    }

    /** How strongly the ground burns at a point, from 1 where a fire has just left it to 0 where it doesn't. */
    float strengthAt(double px, double py) {
        double dx = px - this.x;
        double dy = py - this.y;
        int row = (int) Math.floor((dy * this.cos - dx * this.sin) / this.platePixels);
        int column = (int) Math.floor((dx * this.cos + dy * this.sin) / this.platePixels - staggerOf(row));
        if (column < 0 || row < 0 || column >= this.columns || row >= this.rows) {
            return 0f;
        }
        int since = this.ticksSinceFire(column, row);
        return since <= 0 || since >= this.coolsForTicks ? 0f
                : (float) Math.ceil(STEPS * (1 - (double) since / this.coolsForTicks)) / STEPS;
    }

    /** Whether any plate burns that the fire has left. */
    boolean isBurning() {
        return this.burning;
    }

    /** Whether the last fire on it is so long gone that every plate has cooled, and settled after. */
    boolean isSettled() {
        return this.now - this.lastLit >= this.coolsForTicks + Zone.SETTLE_TICKS;
    }

    /** How far from its middle its farthest corner lies, in pixels. */
    float radius() {
        return (float) Math.hypot(this.columns + 2 * STAGGER, this.rows) * this.platePixels / 2;
    }

    double centreX() {
        return this.alongX(this.columns / 2d, this.rows / 2d);
    }

    double centreY() {
        return this.alongY(this.columns / 2d, this.rows / 2d);
    }

    /** The ticks since a fire was on a plate: 0 while one is, a negative number where none ever was. */
    public int ticksSinceFire(int column, int row) {
        int at = this.litAt[row * this.columns + column];
        return at == NEVER ? NEVER : this.now - at;
    }

    public double middleX(int column, int row) {
        return this.alongX(column + 0.5 + staggerOf(row), row + 0.5);
    }

    public double middleY(int column, int row) {
        return this.alongY(column + 0.5 + staggerOf(row), row + 0.5);
    }

    private static double staggerOf(int row) {
        return Math.floorMod(row, 2) * STAGGER;
    }

    private double alongX(double column, double row) {
        return this.x + (column * this.cos - row * this.sin) * this.platePixels;
    }

    private double alongY(double column, double row) {
        return this.y + (column * this.sin + row * this.cos) * this.platePixels;
    }

    public int columns() {
        return this.columns;
    }

    public int rows() {
        return this.rows;
    }

    public double heading() {
        return this.heading;
    }

    public float platePixels() {
        return this.platePixels;
    }

    public int coolsForTicks() {
        return this.coolsForTicks;
    }
}
