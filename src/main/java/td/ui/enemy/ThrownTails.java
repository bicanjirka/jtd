package td.ui.enemy;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.PhaseTurn;
import td.path.Vec2;
import td.util.TickRate;

import java.util.Optional;

/** How a tail is seen while its boss throws it off: not at all until the boss lets go of it, then in flight to where it lands. */
final class ThrownTails {

    private ThrownTails() {
    }

    /** Whether {@code mob} is a tail still on its boss. */
    static boolean isHeld(DefinedEnemyMob mob, int gameTime) {
        Optional<DefinedEnemyMob> thrower = thrower(mob, gameTime);
        return thrower.isPresent() && BossFight.gathered(thrower.get()) < 1f;
    }

    /** How far aside of where it stands {@code mob} is, as it flies there; none once it has landed, and for anything else. */
    static Optional<Vec2> flight(DefinedEnemyMob mob, float x, float y, int gameTime, float into) {
        Optional<DefinedEnemyMob> thrower = thrower(mob, gameTime);
        if (thrower.isEmpty()) {
            return Optional.empty();
        }
        float seconds = throwsInPlay(thrower.get()) ? (sinceThrown(mob, gameTime) + into) / TickRate.TICKS_PER_SECOND
                : (SplitBodies.turnShare(thrower.get()) - PhaseTurn.BREAK_SHARE) / (1f - PhaseTurn.BREAK_SHARE) * SplitBodies.TURN_SECONDS;
        return SplitBodies.flight(thrower.get(), mob, x, y, seconds);
    }

    private static Optional<DefinedEnemyMob> thrower(DefinedEnemyMob mob, int gameTime) {
        if (mob.definition().archetype() != BodyArchetype.REGROWTH_TAIL) {
            return Optional.empty();
        }
        int since = sinceThrown(mob, gameTime);
        Optional<DefinedEnemyMob> thrower = mob.callerMob();
        boolean flies = thrower.isPresent()
                && (since == 0 || since <= SplitBodies.FLIGHT_SECONDS * TickRate.TICKS_PER_SECOND && throwsInPlay(thrower.get()));
        return flies ? thrower : Optional.empty();
    }

    private static int sinceThrown(DefinedEnemyMob mob, int gameTime) {
        return mob.moments().ticksSince(Moment.ABILITY_SPAWN, gameTime).orElse(0);
    }

    private static boolean throwsInPlay(DefinedEnemyMob thrower) {
        return !thrower.isDead() && thrower.appearance().phase().brokeInPlay();
    }
}
