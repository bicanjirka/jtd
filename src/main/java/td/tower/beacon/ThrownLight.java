package td.tower.beacon;

import td.path.Vec2;

/**
 * A Beacon's light thrown by Lightfall: where it stands, how far it reaches, the tick it landed and the tick it goes out.
 *
 * @param radius in board pixels, the Beacon's own light's
 */
public record ThrownLight(Vec2 at, float radius, int landedAt, int endsAt) {

    /** Whether a point stands inside it. */
    boolean covers(double x, double y) {
        double dx = x - this.at.x();
        double dy = y - this.at.y();
        return dx * dx + dy * dy < (double) this.radius * this.radius;
    }
}
