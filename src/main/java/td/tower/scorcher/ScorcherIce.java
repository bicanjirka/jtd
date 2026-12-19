package td.tower.scorcher;

import td.damage.Damage;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.IceLedger;
import td.tower.MomentMemory;
import td.tower.ShatterBurst;
import td.tower.ShatterMark;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TurnClock;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The ice a Scorcher's frost made, which a Shatter bursts as it ends: its frost is a ground's frost, so the freeze it
 * completes is of plain frost. What it watches is fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ScorcherIce {

    private final TurnClock clock;
    private final ShatterBurst shatter;
    private IceLedger<TowerStats> made = new IceLedger<>();
    /** The tick its ice last burst, so a board with none bursting lately asks the burst for nothing. */
    private OptionalInt burstAt = OptionalInt.empty();

    ScorcherIce(TowerSite site, TurnClock clock, EnemyRegistry enemies, TowerHits hits) {
        this.clock = clock;
        this.shatter = new ShatterBurst(site, clock, enemies, hits);
    }

    /** Frost of the tower's with {@code stats} just touched {@code enemy}, which was in {@code iceBefore}. */
    void touched(EnemyMob enemy, Optional<IceKind> iceBefore, TowerStats stats) {
        this.made.froze(enemy, IceKind.FROST, iceBefore, stats);
    }

    /**
     * The freezes it made that ended burst, while {@code aftermath} shatters: every other enemy close by takes the
     * Shatter's damage as the freeze's stats give it, as periodic magic, which never crits.
     */
    void settle(Aftermath aftermath, int gameTime) {
        if (!aftermath.shatters()) {
            return;
        }
        this.shatter.forget(gameTime);
        for (IceLedger.Freeze<TowerStats> freeze : this.made.settle()) {
            TowerStats stats = freeze.made();
            Damage damage = Damage.magic(Math.round(stats.value(TowerStat.SHATTER_DAMAGE)));
            this.shatter.burst(freeze.enemy(), freeze.ice(), damage, stats.attack().asPeriodic(),
                    aftermath.shatterReachCells());
            this.burstAt = OptionalInt.of(this.clock.now());
        }
    }

    /** The ice that burst lately, for the shards the board draws. */
    List<ShatterMark> marks() {
        boolean lately = MomentMemory.ticksSince(this.burstAt, this.clock.now(), MomentMemory.TICKS).isPresent();
        return lately ? this.shatter.marks() : List.of();
    }

    /** A wave's end: it watches nothing, and no burst is left to draw. */
    void endFight() {
        this.made = new IceLedger<>();
        this.shatter.endFight();
        this.burstAt = OptionalInt.empty();
    }
}
