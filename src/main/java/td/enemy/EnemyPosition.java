package td.enemy;

import td.path.Vec2;

/** Where an enemy stands on the board, where it will stand, and how big its body is there. */
public interface EnemyPosition {

    double getX();

    double getY();

    /** Where this mob stands now, in pixels. */
    default Vec2 position() {
        return new Vec2(this.getX(), this.getY());
    }

    /**
     * Where this mob will stand {@code ticks} from now if nothing changes its pace: its own spot for a
     * mob that does not follow a path.
     */
    default Vec2 positionAfter(int ticks) {
        return this.position();
    }

    /** Its body's radius in pixels. */
    float getBodyScale();
}
