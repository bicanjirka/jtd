package td.save;

import td.damage.DamageCount;
import td.economy.EconomyState;
import td.result.BossRow;
import td.tower.TowerTotals;

import java.util.List;

/**
 * A game between rounds, all of it (ADR 0021): the level, the round coming, the economy, every tower in the order it
 * was built with what it bought, paid and earned, each Mortar's magazine, the walls down on its lanes, the rounds
 * played so far, the damage landed, whose mix enemies adapt to, what the towers sold did, how the Boss fights ended,
 * and the seed the waves draw their luck from. A tower's fight state ends with each wave, so loading a save and
 * playing on gives the same play, tick for tick, as playing on from where it was saved.
 *
 * @param nextWave the round that starts next, 1-based
 * @param seed     the game's seed; each wave's luck is drawn from it and the wave's number
 * @param sold     what the towers sold so far did, which no tower on the board holds
 */
public record GameSave(String level, int nextWave, EconomyState economy, List<TowerSave> towers, long seed,
                       RoundHistory history, DamageCount damage, List<MagazineLoad> magazines, List<BreachSave> breaches,
                       TowerTotals sold, List<BossRow> bosses, SpellsSave spells) {

    public GameSave {
        towers = List.copyOf(towers);
        magazines = List.copyOf(magazines);
        breaches = List.copyOf(breaches);
        bosses = List.copyOf(bosses);
    }

    /**
     * A game with nothing played yet beyond its economy and towers: seed 0, no history, no damage, no magazines, every wall
     * up, no tower sold, no Boss met and no spell offered.
     */
    public static GameSave of(String level, int nextWave, EconomyState economy, List<TowerSave> towers) {
        return new GameSave(level, nextWave, economy, towers, 0L, RoundHistory.none(), DamageCount.none(), List.of(),
                List.of(), TowerTotals.none(), List.of(), SpellsSave.none());
    }

    public GameSave withEconomy(EconomyState next) {
        return new GameSave(this.level, this.nextWave, next, this.towers, this.seed, this.history, this.damage,
                this.magazines, this.breaches, this.sold, this.bosses, this.spells);
    }

    public GameSave withSeed(long next) {
        return new GameSave(this.level, this.nextWave, this.economy, this.towers, next, this.history, this.damage,
                this.magazines, this.breaches, this.sold, this.bosses, this.spells);
    }

    public GameSave withHistory(RoundHistory next) {
        return new GameSave(this.level, this.nextWave, this.economy, this.towers, this.seed, next, this.damage,
                this.magazines, this.breaches, this.sold, this.bosses, this.spells);
    }

    public GameSave withDamage(DamageCount next) {
        return new GameSave(this.level, this.nextWave, this.economy, this.towers, this.seed, this.history, next,
                this.magazines, this.breaches, this.sold, this.bosses, this.spells);
    }

    public GameSave withMagazines(List<MagazineLoad> next) {
        return new GameSave(this.level, this.nextWave, this.economy, this.towers, this.seed, this.history, this.damage,
                next, this.breaches, this.sold, this.bosses, this.spells);
    }

    public GameSave withBreaches(List<BreachSave> next) {
        return new GameSave(this.level, this.nextWave, this.economy, this.towers, this.seed, this.history, this.damage,
                this.magazines, next, this.sold, this.bosses, this.spells);
    }

    public GameSave withSold(TowerTotals next) {
        return new GameSave(this.level, this.nextWave, this.economy, this.towers, this.seed, this.history, this.damage,
                this.magazines, this.breaches, next, this.bosses, this.spells);
    }

    public GameSave withBosses(List<BossRow> next) {
        return new GameSave(this.level, this.nextWave, this.economy, this.towers, this.seed, this.history, this.damage,
                this.magazines, this.breaches, this.sold, next, this.spells);
    }

    public GameSave withSpells(SpellsSave next) {
        return new GameSave(this.level, this.nextWave, this.economy, this.towers, this.seed, this.history, this.damage,
                this.magazines, this.breaches, this.sold, this.bosses, next);
    }
}
