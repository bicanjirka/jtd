package td.enemy;

import td.enemy.MobMoments.Moment;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Whom one mob keeps its {@link LinePlace} behind now. It walks no further in a tick than to that place, so it matches a
 * slower lead, waits where it is once past the place, and comes up to it at its own speed. Once its lead is lost it keeps
 * the same place behind whoever that one followed, and with nobody left it walks at its own pace. A lead is lost for
 * good: dead, or taken off its walk even if it comes back to it, since waiting for that one would hold the line still.
 * <p>
 * The lead is held, not looked up: a tick of a follower never walks the roster.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobLead {

    private final double behind;
    private List<DefinedEnemyMob> group;
    private Optional<DefinedEnemyMob> lead = Optional.empty();

    MobLead(LinePlace place) {
        this.behind = place.behind();
        this.group = place.follows();
    }

    /** Before {@code mob}, whose lead this is, takes its step: how far that may bring it. */
    void pace(DefinedEnemyMob mob) {
        if (this.group.isEmpty()) {
            return;
        }
        if (this.lead.isEmpty() || !leads(this.lead.get())) {
            this.lead = this.next();
        }
        mob.stats().paced(this.lead.map(ahead -> this.room(mob.motion(), ahead)).orElse(OptionalDouble.empty()));
    }

    /** Whether {@code ahead} has walked its lane without a break so far, and still does. */
    private static boolean leads(DefinedEnemyMob ahead) {
        return !ahead.life().isGone() && !ahead.life().errand().isAway() && !ahead.moments().hasHappened(Moment.CAME_BACK)
                && !ahead.wasCarried();
    }

    /** How far {@code own} is short of its place behind {@code ahead}; no limit while the two walk different courses. */
    private OptionalDouble room(PathMotion own, DefinedEnemyMob ahead) {
        if (!own.sharesCourse(ahead.motion())) {
            return OptionalDouble.empty();
        }
        double place = ahead.motion().distance() - this.gapTo(ahead);
        return OptionalDouble.of(Math.max(0, place - own.distance()));
    }

    private double gapTo(DefinedEnemyMob ahead) {
        return this.behind - ahead.birth().line().behind();
    }

    /** The nearest one ahead of its place that still leads: of the slot it follows, or else of the one that slot follows. */
    private Optional<DefinedEnemyMob> next() {
        while (!this.group.isEmpty()) {
            for (DefinedEnemyMob ahead : this.group.reversed()) {
                if (leads(ahead) && this.gapTo(ahead) >= 0) {
                    return Optional.of(ahead);
                }
            }
            this.group = this.group.getFirst().birth().line().follows();
        }
        return Optional.empty();
    }
}
