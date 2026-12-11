package td.enemy;

import td.enemy.MobMoments.Moment;

import java.util.function.Predicate;

/**
 * Where a boss's fight stands, which its {@link Phases} follow.
 *
 * @param healthShare  the lowest share of its health it has been down to: no heal takes back a mark it has crossed
 * @param ticksOnBoard how long it has been on the board
 * @param called       what became of the bodies it called
 * @param piece        the piece of its course it has last been on the board on, the first being 0
 * @param came         whether a moment came to it in the phase it is in
 */
record FightStanding(float healthShare, int ticksOnBoard, CalledTally called, int piece, Predicate<Moment> came) {

    /** One to which no moment ever came. */
    FightStanding(float healthShare, int ticksOnBoard, CalledTally called, int piece) {
        this(healthShare, ticksOnBoard, called, piece, _ -> false);
    }

    /** As it stands in a phase that begins now, in which no moment has come yet. */
    FightStanding inPhaseBegunNow() {
        return new FightStanding(this.healthShare, this.ticksOnBoard, this.called, this.piece);
    }
}
