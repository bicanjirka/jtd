package td.enemy;

import td.path.ArcLengthPath;
import td.util.ThreadConfined;
import td.world.GameWorld;

/**
 * Which of the bodies one mob called walk with it now, by its {@link AttendRule}. A body that ticks before its caller
 * reads the caller's pace a tick late, which no one can see.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobAttendance implements MobMechanic {

    private static final float NO_PACE = Float.MAX_VALUE;

    private final AttendRule rule;

    MobAttendance(AttendRule rule) {
        this.rule = rule;
    }

    /** Each body of its kin that lives and shares its course is paced once it has come up to its slot. */
    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        double first = this.rule.firstCells() * mob.cellSize();
        double apart = this.rule.apartCells() * mob.cellSize();
        int next = 0;
        for (DefinedEnemyMob body : mob.life().calledBodies()) {
            if (body.isDead() || !this.rule.kinId().equals(body.definition().id())) {
                continue;
            }
            if (!sharesCourse(mob, body)) {
                body.stats().paced(NO_PACE);
                continue;
            }
            double behind = mob.motion().distance() - body.motion().distance();
            body.stats().paced(behind <= first + next * apart ? mob.getSpeed() : NO_PACE);
            next++;
        }
    }

    /** Every body of its kin {@code mob} called walks at its own pace again. */
    void letGo(DefinedEnemyMob mob) {
        for (DefinedEnemyMob body : mob.life().calledBodies()) {
            if (this.rule.kinId().equals(body.definition().id())) {
                body.stats().paced(NO_PACE);
            }
        }
    }

    private static boolean sharesCourse(DefinedEnemyMob mob, DefinedEnemyMob body) {
        return body.pathIndex() == mob.pathIndex() && body.motion().lane().runsBackwards() == mob.motion().lane().runsBackwards()
                && length(body) == length(mob);
    }

    private static double length(DefinedEnemyMob mob) {
        return mob.motion().course().map(ArcLengthPath::totalLength).orElse(0.0);
    }
}
