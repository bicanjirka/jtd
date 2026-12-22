package td.enemy;

import td.path.PathPose;
import td.zone.ZoneKind;

/**
 * The floor of the rift opening under enemies: one it takes is away for a while, alive and of its round but nowhere,
 * and then walks in again from the start of its lane with the health and every effect it left with. Only one that
 * walks its lane on its feet goes: never a Boss, nor one flying, Airborne or carried.
 */
public final class RiftErrands {

    private static final Homecoming FROM_THE_START = (mob, _, _) -> mob.entersAgain();

    private RiftErrands() {
    }

    /** Whether the floor would take {@code enemy} now: on the board, hidden or not, and walking its lane on its feet. */
    public static boolean mayTake(EnemyMob enemy) {
        DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
        // Airborne floats over every ground there is, the opened floor among them.
        return mob.validTarget() && mob.getRank().swayedByOthers() && !mob.isCarried()
                && mob.motion().walksItsLane() && mob.standsOn(ZoneKind.TAR);
    }

    /** Takes {@code enemy} away for {@code ticks}, if the floor may take it; whether it did. */
    public static boolean take(EnemyMob enemy, int ticks) {
        if (!mayTake(enemy)) {
            return false;
        }
        enemy.accept(EnemyMobVisitor.AS_DEFINED).life().goesAway(ticks, FROM_THE_START);
        return true;
    }

    /** Where, and facing which way, {@code enemy} would walk in again were it back now: the start of its own lane. */
    public static PathPose comesBackAt(EnemyMob enemy) {
        DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
        double facing = mob.appearance().lane().course().map(course -> course.poseAt(0).facingRadians())
                .orElse(mob.appearance().headingRadians());
        return new PathPose(mob.entryAt(), facing);
    }
}
