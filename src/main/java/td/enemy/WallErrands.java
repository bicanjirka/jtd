package td.enemy;

import td.path.PathPose;
import td.path.Vec2;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * A wall sweeping enemies straight down the board: one it takes is away while the wall drags it, alive and of its round
 * but nowhere, and then stands on the lowest spot of its lane below where it stood, with the health and every effect it
 * left with. It takes whom the opened floor would ({@link FloorErrands#mayTake}).
 */
public final class WallErrands {

    /** In cells: less than this is no way to drag anyone. */
    private static final float LEAST_DROP = 0.5f;
    private static final Homecoming BELOW = (mob, _, _) -> mob.motion().lowestBelow().ifPresent(mob.motion()::setDown);

    private WallErrands() {
    }

    /** Where the wall would drag {@code enemy} now; empty if it may not take it or nothing of its lane lies far enough below. */
    public static Optional<Drop> dropOf(EnemyMob enemy) {
        if (!FloorErrands.mayTake(enemy)) {
            return Optional.empty();
        }
        PathMotion motion = enemy.accept(EnemyMobVisitor.AS_DEFINED).motion();
        OptionalDouble below = motion.lowestBelow();
        if (below.isEmpty()) {
            return Optional.empty();
        }
        Drop drop = new Drop(enemy.position(), motion.poseAt(below.getAsDouble()));
        return Optional.of(drop).filter(far -> far.pixels() >= LEAST_DROP * motion.board().scale());
    }

    /** Takes {@code enemy} away for {@code ticks}, if the wall may; whether it did. */
    public static boolean take(EnemyMob enemy, int ticks) {
        if (dropOf(enemy).isEmpty()) {
            return false;
        }
        enemy.accept(EnemyMobVisitor.AS_DEFINED).life().goesAway(ticks, BELOW);
        return true;
    }

    /** One enemy's way down: where it stood, and where it is set down and facing which way. */
    public record Drop(Vec2 stood, PathPose lands) {

        /** How far down it goes. */
        public double pixels() {
            return this.lands.position().y() - this.stood.y();
        }
    }
}
