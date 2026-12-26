package td.dev;

import org.junit.jupiter.api.Test;
import td.dev.WaveSheet.Dealt;
import td.economy.EconomyState;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Point;
import td.save.GameSave;
import td.save.TowerSave;
import td.tower.BuiltTowers;
import td.tower.Tower;
import td.tower.TowerFactory.Type;
import td.tower.TowerTally;
import td.tower.TowerTotals;
import td.tower.TowerUse;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RoundDamageTest {

    private final GameWorld world = WorldFixtures.newWorldOnBoard(32, 9, 9);

    private Tower tower(Type type, int x, long dealtInAll) {
        Tower tower = TowerFixtures.tower(type, this.world, x, 0);
        tower.restore(TowerTally.of(0, dealtInAll, 0), TowerUse.used());
        return tower;
    }

    private static TowerSave saved(Type type, long dealtBefore) {
        return TowerSave.of(type, new Point(0, 0), List.of(), TowerTally.of(0, dealtBefore, 0));
    }

    @Test
    void onlyWhatWasDealtSinceTheRoundWasSentCountsWhetherItsTowerStandsWasSoldOrWasBuiltMeanwhile() {
        TowerTotals soldLongAgo = TowerTotals.none().plus(Type.BURST, TowerTally.of(0, 900, 0));
        GameSave sent = GameSave.of("Test Level", 4, new EconomyState(0, 0, 1), List.of(saved(Type.SNIPER, 500), saved(Type.SNIPER, 70),
                saved(Type.OBELISK, 30))).withSold(soldLongAgo.plus(Type.SNIPER, TowerTally.of(0, 11, 0)));
        BuiltTowers now = new BuiltTowers(List.of(this.tower(Type.SNIPER, 1, 540), this.tower(Type.OBELISK, 2, 30)),
                List.of(this.tower(Type.SNIPER, 3, 75), this.tower(Type.MORTAR, 4, 8)), sent.sold());

        List<Dealt> dealt = RoundDamage.since(sent, now);

        assertThat(dealt).containsExactlyInAnyOrder(new Dealt(Type.SNIPER, 45), new Dealt(Type.MORTAR, 8), new Dealt(Type.OBELISK, 0));
    }
}
