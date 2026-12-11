package td.ui.enemy;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.MobMoments.Moment;
import td.enemy.PhaseTurn;
import td.path.Vec2;
import td.util.TickRate;

import java.util.Optional;

/**
 * How a body that breaks apart as it dies, and those that break off it, are seen while it does: it stands whole until
 * the game's turn breaks, and they fly from where it stood to where they land. A break without a turn begins at once.
 */
final class SplitBodies {

    /** How fast bodies come apart while the game stands still, beside in play: slower, for all to see. */
    private static final float TURN_PACE = 2f / 3f;
    /** How long what is left of a turn once it breaks is to bodies that come apart in it, and how long a body flies. */
    private static final float TURN_SECONDS = TURN_PACE * TurnLengths.secondsOnceBroken(PhaseTurn.Occasion.PHASE_BEGAN);
    private static final float FLIGHT_SECONDS = 0.55f;
    private static final float HOP_CELLS = 1.1f;
    /** How high a far flight goes, beside how far. */
    private static final float HOP_SHARE = 0.7f;

    private SplitBodies() {
    }

    /** Whether {@code mob} was killed and broke apart or will. */
    static boolean breaksApart(DefinedEnemyMob mob) {
        return mob.isDead() && mob.appearance().fight().splits() && mob.fate() == EnemyInspection.Fate.KILLED;
    }

    /** Whether nothing is left of {@code mob}'s own body where it was killed: it broke apart, or ended its fight in a turn. */
    static boolean leavesNoBody(DefinedEnemyMob mob) {
        return breaksApart(mob) || mob.appearance().phase().fellStill();
    }

    /** Whether {@code mob} was killed and still stands: its pieces are not to be seen yet, or the turn its fight ends in has yet to break. */
    static boolean isParting(DefinedEnemyMob mob, int gameTime) {
        if (!breaksApart(mob)) {
            return mob.isDead() && turnShare(mob) < PhaseTurn.BREAK_SHARE;
        }
        DefinedEnemyMob piece = pieceOf(mob);
        return piece == null ? mob.moments().ticksSince(Moment.DEATH, gameTime).isEmpty() : piece.appearance().phase().isUnborn();
    }

    /** How far it is through the turn {@code mob} takes, or the one it takes as it breaks apart, 0 to 1; 1 for none. */
    static float turnShare(DefinedEnemyMob mob) {
        DefinedEnemyMob piece = breaksApart(mob) ? pieceOf(mob) : null;
        return (piece == null ? mob : piece).appearance().phase().turnShare();
    }

    /** Whether {@code mob} turned the game as it broke apart. */
    static boolean turned(DefinedEnemyMob mob, int gameTime) {
        DefinedEnemyMob piece = pieceOf(mob);
        return piece != null && piece.moments().ticksSince(Moment.PHASE_BEGAN, gameTime).isPresent();
    }

    /** The seconds since {@code mob} broke apart. */
    static float secondsSince(DefinedEnemyMob mob, int gameTime, float into) {
        float share = turnShare(mob);
        float broken = share >= 1f && !turned(mob, gameTime) ? 0f
                : Math.max(0f, (share - PhaseTurn.BREAK_SHARE) / (1f - PhaseTurn.BREAK_SHARE)) * TURN_SECONDS;
        return broken + (mob.moments().ticksSince(Moment.DEATH, gameTime).orElse(0) + (share < 1f ? 0f : into)) / TickRate.TICKS_PER_SECOND;
    }

    /** The seconds since {@code mob}, whose fight ended with it, fell: from the break of the turn it took for that, if any. */
    static float secondsSinceFall(DefinedEnemyMob mob, int gameTime, float into) {
        float share = turnShare(mob);
        float turned = mob.appearance().phase().fellStill()
                ? Math.max(0f, share - PhaseTurn.BREAK_SHARE) * (float) TurnLengths.seconds(PhaseTurn.Occasion.FIGHT_ENDED) : 0f;
        return turned + (mob.moments().ticksSince(Moment.DEATH, gameTime).orElse(0) + (share < 1f ? 0f : into)) / TickRate.TICKS_PER_SECOND;
    }

    /** Whether {@code mob} is not to be seen yet: born of a turn that has yet to break, or last to rise of many. */
    static boolean isUnseen(DefinedEnemyMob mob, int gameTime) {
        return mob.appearance().phase().isUnborn()
                || thrower(mob, gameTime).filter(thrower -> BossFight.gathered(thrower) < 1f).isPresent()
                || HauntingFrameBuilder.hasYetToRise(mob, gameTime);
    }

    /** The boss that is throwing {@code mob}, a tail, off itself; none for anything else. */
    private static Optional<DefinedEnemyMob> thrower(DefinedEnemyMob mob, int gameTime) {
        if (mob.definition().archetype() != BodyArchetype.REGROWTH_TAIL) {
            return Optional.empty();
        }
        int since = mob.moments().ticksSince(Moment.ABILITY_SPAWN, gameTime).orElse(0);
        return mob.callerMob().filter(thrower -> since == 0
                || since <= FLIGHT_SECONDS * TickRate.TICKS_PER_SECOND && throwsInPlay(thrower));
    }

    private static boolean throwsInPlay(DefinedEnemyMob thrower) {
        return !thrower.isDead() && thrower.appearance().phase().brokeInPlay();
    }

    /** {@code body}'s way to where {@code mob} lands, {@code flown} of it behind it. */
    private static Vec2 off(DefinedEnemyMob body, DefinedEnemyMob mob, float x, float y, float flown) {
        float back = (1f - flown) * (1f - flown);
        double dx = body.getX() - x;
        double dy = body.getY() - y;
        double hop = Math.max(HOP_CELLS * mob.cellSize(), HOP_SHARE * Math.hypot(dx, dy));
        return new Vec2(dx * back, dy * back - hop * 4f * flown * (1f - flown));
    }

    /** How far aside of where it stands {@code mob} is, as it flies there off the body it broke off; {@code null} once it has landed. */
    static Vec2 flight(DefinedEnemyMob mob, float x, float y, int gameTime, float into) {
        Optional<DefinedEnemyMob> thrower = thrower(mob, gameTime);
        if (thrower.isPresent()) {
            float seconds = throwsInPlay(thrower.get())
                    ? (mob.moments().ticksSince(Moment.ABILITY_SPAWN, gameTime).orElse(0) + into) / TickRate.TICKS_PER_SECOND
                    : (turnShare(thrower.get()) - PhaseTurn.BREAK_SHARE) / (1f - PhaseTurn.BREAK_SHARE) * TURN_SECONDS;
            float flown = seconds / FLIGHT_SECONDS;
            return flown >= 1f ? null : off(thrower.get(), mob, x, y, Math.max(0f, flown));
        }
        if (mob.appearance().fight().brokeOffAt().isEmpty()) {
            return null;
        }
        DefinedEnemyMob body = parentOf(mob);
        float flown = body == null ? 1f : secondsSince(body, gameTime, into) / FLIGHT_SECONDS;
        return flown >= 1f ? null : off(body, mob, x, y, flown);
    }

    /** The seconds since {@code mob} broke off another body; no end of them once that one is gone. */
    static float secondsSinceBorn(DefinedEnemyMob mob, int gameTime, float into) {
        DefinedEnemyMob body = parentOf(mob);
        return body == null ? Float.POSITIVE_INFINITY : secondsSince(body, gameTime, into);
    }

    private static DefinedEnemyMob parentOf(DefinedEnemyMob mob) {
        for (DefinedEnemyMob body : mob.appearance().fight().bodies()) {
            if (mob.appearance().fight().brokeOff(body)) {
                return body;
            }
        }
        return null;
    }

    private static DefinedEnemyMob pieceOf(DefinedEnemyMob mob) {
        for (DefinedEnemyMob body : mob.appearance().fight().bodies()) {
            if (body.appearance().fight().brokeOff(mob)) {
                return body;
            }
        }
        return null;
    }
}
