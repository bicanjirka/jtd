package td.result;

import java.util.List;
import java.util.Optional;

/**
 * How a level ended, every figure as of the tick that decided it. Damage is in hundredths throughout.
 *
 * @param decidedAt the tick that decided it
 * @param towers what the towers of each type did, most damage first; a type none was built of is left out
 * @param mvp    the standing tower that dealt the most; empty when none dealt any
 * @param bosses its Boss fights: those that ended, in that order, then those still on the board
 */
public record LevelResult(boolean won, int decidedAt, Headline headline, List<TypeTotals> towers, Optional<BestTower> mvp,
                          List<BossRow> bosses, DamageShares damage, HitRecords records) {

    public LevelResult {
        towers = List.copyOf(towers);
        bosses = List.copyOf(bosses);
    }

    /** A level decided before its first tick, on which nothing was built, met or hit. */
    public static LevelResult of(boolean won, Headline headline) {
        return new LevelResult(won, 0, headline, List.of(), Optional.empty(), List.of(), DamageShares.none(), HitRecords.none());
    }

    public LevelResult withDecidedAt(int next) {
        return new LevelResult(this.won, next, this.headline, this.towers, this.mvp, this.bosses, this.damage, this.records);
    }

    public LevelResult withTowers(List<TypeTotals> next) {
        return new LevelResult(this.won, this.decidedAt, this.headline, next, this.mvp, this.bosses, this.damage, this.records);
    }

    public LevelResult withMvp(Optional<BestTower> next) {
        return new LevelResult(this.won, this.decidedAt, this.headline, this.towers, next, this.bosses, this.damage, this.records);
    }

    public LevelResult withBosses(List<BossRow> next) {
        return new LevelResult(this.won, this.decidedAt, this.headline, this.towers, this.mvp, next, this.damage, this.records);
    }

    public LevelResult withDamage(DamageShares next) {
        return new LevelResult(this.won, this.decidedAt, this.headline, this.towers, this.mvp, this.bosses, next, this.records);
    }

    public LevelResult withRecords(HitRecords next) {
        return new LevelResult(this.won, this.decidedAt, this.headline, this.towers, this.mvp, this.bosses, this.damage, next);
    }
}
