package td;

import td.board.BoardGeometry;
import td.result.BestTower;
import td.result.DamageShares;
import td.result.Headline;
import td.result.HitRecords;
import td.result.LevelResult;
import td.result.TypeTotals;
import td.tower.BuiltTowers;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerTotals;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

/** Reads how a level ended off the world it was played in. */
final class LevelResults {

    private LevelResults() {
    }

    /** The level of {@code world} as it stands at {@code gameTime}, decided as {@code round} says. Game loop only. */
    static LevelResult of(GameWorld world, RoundState round, int gameTime) {
        BuiltTowers built = world.towers().built();
        TowerTotals all = built.all();
        return LevelResult.of(round.phase() == RoundState.Phase.WON, headline(world, round))
                .withDecidedAt(gameTime)
                .withTowers(byType(all, built.sold()))
                .withMvp(mvp(world, built.standing()))
                .withBosses(world.enemies().bossRows(gameTime))
                .withDamage(DamageShares.of(world.damageTally().count()))
                .withRecords(records(all));
    }

    private static Headline headline(GameWorld world, RoundState round) {
        LoadedLevel level = world.level();
        int held = round.phase() == RoundState.Phase.WON ? level.waveCount() : Math.max(0, round.wave() - 1);
        int leaked = (int) IntStream.range(0, held).filter(round.leaked()::contains).count();
        return Headline.of(world.economy().state(), level.startingLives(), level.waveCount()).withHeld(held, held - leaked);
    }

    private static List<TypeTotals> byType(TowerTotals all, TowerTotals sold) {
        return all.byType().entrySet().stream().map(entry -> typeTotals(entry, sold))
                .sorted(Comparator.comparingLong(TypeTotals::damage).reversed()).toList();
    }

    private static TypeTotals typeTotals(Map.Entry<TowerFactory.Type, TowerTotals.Total> entry, TowerTotals sold) {
        TowerTotals.Total total = entry.getValue();
        return TypeTotals.of(entry.getKey(), total.count()).withSold(sold.of(entry.getKey()).count())
                .withDealt(total.damage(), total.kills());
    }

    private static Optional<BestTower> mvp(GameWorld world, List<Tower> standing) {
        BoardGeometry board = world.getBoard();
        return standing.stream().filter(tower -> tower.getDamageDealt() > 0)
                .reduce((best, next) -> next.getDamageDealt() > best.getDamageDealt() ? next : best)
                .map(best -> BestTower.of(best.getType(), board.cellX(best.getX()), board.cellY(best.getY()),
                        best.upgradeTree().highestOpenTier(best, world)).withDealt(best.getDamageDealt(), best.getKillCount()));
    }

    private static HitRecords records(TowerTotals all) {
        HitRecords best = HitRecords.none();
        for (Map.Entry<TowerFactory.Type, TowerTotals.Total> entry : all.byType().entrySet()) {
            best = best.or(entry.getKey(), entry.getValue().bests());
        }
        return best;
    }
}
