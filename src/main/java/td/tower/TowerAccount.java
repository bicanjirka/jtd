package td.tower;

import td.damage.DamageUnits;
import td.util.TickRate;

import java.util.OptionalDouble;

/**
 * What a tower has dealt and killed, in all, in one wave and at once, as one value a hit replaces whole: a reader on another
 * thread never sees the kills of one hit beside the damage of another.
 * <p>
 * The wave's part spans from the tower's first damage of that wave to its last. What lands on the first tick opens the
 * span and takes none of it, so it is left out: counted, a few shots would read as more shots than the gaps between
 * them, far above what the tower keeps up.
 *
 * @param damageDealt damage that landed, in hundredths
 * @param kills       how many enemies it killed
 * @param wave        which wave the span is of, counted from the start of the game
 * @param waveDealt   damage credited in that wave after the span's first tick, in hundredths
 * @param firstTick   the tick of the first damage of that wave
 * @param lastTick    the tick of the last of it
 * @param bests       the most it dealt in one hit and in one blast
 */
record TowerAccount(long damageDealt, int kills, long wave, long waveDealt, int firstTick, int lastTick,
                    TowerBests bests) {

    /** Under this span a few hits read as a rate far above what the tower keeps up. */
    private static final int SHORTEST_SPAN_TICKS = Math.round(TickRate.TICKS_PER_SECOND);

    private static final TowerAccount NONE = new TowerAccount(0, 0, -1, 0, 0, 0, TowerBests.none());

    /** Nothing dealt and nothing killed, in no wave. */
    static TowerAccount none() {
        return NONE;
    }

    /** This account with a saved game's totals in place of its own. */
    TowerAccount withTotals(long dealt, int killed, TowerBests most) {
        return new TowerAccount(dealt, killed, this.wave, this.waveDealt, this.firstTick, this.lastTick, most);
    }

    /** This account with {@code most} as its bests; this same one if they already are. */
    TowerAccount withBests(TowerBests most) {
        return most == this.bests ? this : this.withTotals(this.damageDealt, this.kills, most);
    }

    /**
     * This account after a hit that was credited {@code credited} in {@code wave} at {@code tick} and may have
     * {@code killed}; damage in a later wave starts that wave's span over.
     */
    TowerAccount hit(long credited, boolean killed, long wave, int tick) {
        if (credited == 0 && !killed) {
            return this;
        }
        long dealt = this.damageDealt + credited;
        int killsNow = killed ? this.kills + 1 : this.kills;
        if (credited <= 0 || wave == this.wave && tick == this.firstTick) {
            return new TowerAccount(dealt, killsNow, this.wave, this.waveDealt, this.firstTick, this.lastTick,
                    this.bests);
        }
        if (wave != this.wave) {
            return new TowerAccount(dealt, killsNow, wave, 0, tick, tick, this.bests);
        }
        return new TowerAccount(dealt, killsNow, wave, this.waveDealt + credited, this.firstTick, tick, this.bests);
    }

    /** Points a second over the span of {@code wave}; empty for another wave or before the span means anything. */
    OptionalDouble pointsPerSecondIn(long wave) {
        int span = this.lastTick - this.firstTick;
        if (wave != this.wave || span < SHORTEST_SPAN_TICKS) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(DamageUnits.inPoints(this.waveDealt) * TickRate.TICKS_PER_SECOND / span);
    }
}
