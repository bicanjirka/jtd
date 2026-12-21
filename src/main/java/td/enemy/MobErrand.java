package td.enemy;

import td.damage.DamageMix;
import td.enemy.MobMoments.Moment;

import java.util.List;
import java.util.Optional;

/**
 * The others one mob sends in its place, and whether it is away: alive and counted by its round, but nowhere on the
 * board, with nothing on it running, until the last of them has ended or it has crossed from one piece of its course to
 * the next. Nearly every mob has {@link #none()}, as none of them ever goes.
 *
 * @param sent    those it sent last, in the order they stood, the last to enter the lane first; none before any
 * @param absence its time off the board, while it is
 */
public record MobErrand(List<DefinedEnemyMob> sent, Optional<Absence> absence) {

    private static final MobErrand NONE = new MobErrand(List.of(), Optional.empty());

    /**
     * Why it is away.
     *
     * @param ticksLeft  how long it is in any case
     * @param homecoming what is to come of it as it is back, if it waits for those it sent
     */
    record Absence(int ticksLeft, Optional<Homecoming> homecoming) {

        private Absence atLeast(int ticks) {
            return new Absence(ticks, this.homecoming);
        }

        private Absence aTickLater() {
            return new Absence(Math.max(0, this.ticksLeft - 1), this.homecoming);
        }
    }

    static MobErrand none() {
        return NONE;
    }

    /** Whether its mob is off the board. */
    public boolean isAway() {
        return this.absence.isPresent();
    }

    /** Whether it is off the board until those it sent have ended, not crossing to the next piece of its course alone. */
    public boolean waitsForSent() {
        return !this.sent.isEmpty() && this.absence.isPresent() && this.absence.get().homecoming().isPresent();
    }

    /** The damage that reached the health of those it sent last. */
    public DamageMix taken() {
        return this.sent.stream().map(other -> other.life().taken()).reduce(DamageMix.none(), DamageMix::plus);
    }

    /** {@code others} were sent in its mob's place, which is away until they have ended and then has {@code back} come of it. */
    static MobErrand sending(List<DefinedEnemyMob> others, Homecoming back) {
        return new MobErrand(List.copyOf(others), Optional.of(new Absence(0, Optional.of(back))));
    }

    /** Off the board for {@code ticks}, sending none, and then has {@code back} come of it. */
    static MobErrand away(int ticks, Homecoming back) {
        return new MobErrand(List.of(), Optional.of(new Absence(ticks, Optional.of(back))));
    }

    /** Off the board for {@code ticks}, and for as long as any it sent still fights. */
    MobErrand steppingOff(int ticks) {
        return new MobErrand(this.sent, Optional.of(this.absence.orElseGet(() -> new Absence(0, Optional.empty())).atLeast(ticks)));
    }

    /** A tick later, those of {@code roster} being all that are still listed: back once nothing keeps it away. */
    MobErrand aTickLater(EnemyRoster roster) {
        return new MobErrand(this.sent, this.absence.map(Absence::aTickLater)
                .filter(away -> away.ticksLeft() > 0 || away.homecoming().isPresent() && this.anyStillFights(roster)));
    }

    private boolean anyStillFights(EnemyRoster roster) {
        return this.sent.stream().anyMatch(other -> !other.isDead() && roster.lists(other));
    }

    /** What comes of {@code mob}, whose errand this was, now that it is back. */
    void comeBack(DefinedEnemyMob mob, int gameTime) {
        mob.moments().record(Moment.CAME_BACK, gameTime);
        this.absence.flatMap(Absence::homecoming).ifPresent(back -> back.welcome(mob, this, gameTime));
    }
}
