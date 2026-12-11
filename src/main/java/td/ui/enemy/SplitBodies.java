package td.ui.enemy;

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
    static final float TURN_SECONDS = TURN_PACE * TurnLengths.secondsOnceBroken(PhaseTurn.Occasion.PHASE_BEGAN);
    static final float FLIGHT_SECONDS = 0.55f;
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
        Optional<DefinedEnemyMob> piece = pieceOf(mob);
        return piece.isPresent() ? piece.get().appearance().phase().isUnborn() : mob.moments().ticksSince(Moment.DEATH, gameTime).isEmpty();
    }

    /** How far it is through the turn {@code mob} takes, or the one it takes as it breaks apart, 0 to 1; 1 for none. */
    static float turnShare(DefinedEnemyMob mob) {
        Optional<DefinedEnemyMob> piece = breaksApart(mob) ? pieceOf(mob) : Optional.empty();
        DefinedEnemyMob turning = piece.isPresent() ? piece.get() : mob;
        return turning.appearance().phase().turnShare();
    }

    /** Whether {@code mob} turned the game as it broke apart. */
    static boolean turned(DefinedEnemyMob mob, int gameTime) {
        Optional<DefinedEnemyMob> piece = pieceOf(mob);
        return piece.isPresent() && piece.get().moments().ticksSince(Moment.PHASE_BEGAN, gameTime).isPresent();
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

    /** {@code body}'s way to where {@code mob} lands, {@code flown} of it behind it. */
    private static Vec2 off(DefinedEnemyMob body, DefinedEnemyMob mob, float x, float y, float flown) {
        float back = (1f - flown) * (1f - flown);
        double dx = body.getX() - x;
        double dy = body.getY() - y;
        double hop = Math.max(HOP_CELLS * mob.cellSize(), HOP_SHARE * Math.hypot(dx, dy));
        return new Vec2(dx * back, dy * back - hop * 4f * flown * (1f - flown));
    }

    /** How far aside of where it stands {@code mob} is, as it flies there off the body it broke off; none once it has landed. */
    static Optional<Vec2> flight(DefinedEnemyMob mob, float x, float y, int gameTime, float into) {
        if (mob.appearance().fight().brokeOffAt().isEmpty()) {
            return Optional.empty();
        }
        Optional<DefinedEnemyMob> body = bodyOf(mob);
        return body.isPresent() ? flight(body.get(), mob, x, y, secondsSince(body.get(), gameTime, into)) : Optional.empty();
    }

    /** The same of one that set out off {@code body} {@code seconds} ago. */
    static Optional<Vec2> flight(DefinedEnemyMob body, DefinedEnemyMob mob, float x, float y, float seconds) {
        float flown = Math.max(0f, seconds / FLIGHT_SECONDS);
        return flown >= 1f ? Optional.empty() : Optional.of(off(body, mob, x, y, flown));
    }

    /** The seconds since {@code mob} broke off another body; none once that one is gone. */
    static Optional<Float> secondsSinceBorn(DefinedEnemyMob mob, int gameTime, float into) {
        Optional<DefinedEnemyMob> body = bodyOf(mob);
        return body.isPresent() ? Optional.of(secondsSince(body.get(), gameTime, into)) : Optional.empty();
    }

    /** The body {@code mob} broke off. */
    private static Optional<DefinedEnemyMob> bodyOf(DefinedEnemyMob mob) {
        for (DefinedEnemyMob body : mob.appearance().fight().bodies()) {
            if (mob.appearance().fight().brokeOff(body)) {
                return Optional.of(body);
            }
        }
        return Optional.empty();
    }

    /** The first that broke off {@code mob}. */
    private static Optional<DefinedEnemyMob> pieceOf(DefinedEnemyMob mob) {
        for (DefinedEnemyMob body : mob.appearance().fight().bodies()) {
            if (body.appearance().fight().brokeOff(mob)) {
                return Optional.of(body);
            }
        }
        return Optional.empty();
    }
}
