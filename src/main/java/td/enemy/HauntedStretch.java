package td.enemy;

import td.path.ArcLengthPath.Stretch;
import td.path.Vec2;

/** A part of lane {@code lane} that a {@link HauntedWay} walks at one go. */
public record HauntedStretch(int lane, Stretch ground) {

    public Vec2 start() {
        return this.at(0);
    }

    public Vec2 end() {
        return this.at(this.length());
    }

    /** Where one that has walked {@code distance} of it stands. */
    public Vec2 at(double distance) {
        return this.ground.lane().poseAt(this.ground.from() + distance).position();
    }

    public double length() {
        return this.ground.to() - this.ground.from();
    }
}
