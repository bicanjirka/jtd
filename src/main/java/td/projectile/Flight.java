package td.projectile;

import td.util.ThreadConfined;

/**
 * Where a projectile is, where it was the tick before (the interpolation source), and whether it is over, so the
 * roster drops it. The projectile that holds it decides how it moves.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class Flight {

    private double x;
    private double y;
    private double prevX;
    private double prevY;
    private boolean finished = false;

    Flight(double startX, double startY) {
        this.x = startX;
        this.y = startY;
        this.prevX = startX;
        this.prevY = startY;
    }

    /** Starts a tick from where it is now; false once it is over, when nothing should move it. */
    boolean startTick() {
        if (this.finished) {
            return false;
        }
        this.prevX = this.x;
        this.prevY = this.y;
        return true;
    }

    void moveTo(double toX, double toY) {
        this.x = toX;
        this.y = toY;
    }

    /** Moves {@code step} pixels straight toward ({@code toX}, {@code toY}), and no further than there; whether it is there. */
    boolean stepTo(double toX, double toY, float step) {
        double dx = toX - this.x;
        double dy = toY - this.y;
        double distance = Math.hypot(dx, dy);
        if (distance <= step) {
            this.moveTo(toX, toY);
            return true;
        }
        this.moveBy(dx / distance * step, dy / distance * step);
        return false;
    }

    void moveBy(double dx, double dy) {
        this.x += dx;
        this.y += dy;
    }

    void finish() {
        this.finished = true;
    }

    boolean finished() {
        return this.finished;
    }

    double x() {
        return this.x;
    }

    double y() {
        return this.y;
    }

    double prevX() {
        return this.prevX;
    }

    double prevY() {
        return this.prevY;
    }
}
