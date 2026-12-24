package td.enemy;

import org.junit.jupiter.api.Test;
import td.economy.EconomyLedger;
import td.economy.EconomyState;
import td.fixtures.FakeEnemyWalk;
import td.world.PlaytestRules;

import static org.assertj.core.api.Assertions.assertThat;

class WalkSettlementTest {

    private final EconomyLedger economy = new EconomyLedger();
    private final WalkSettlement settlement = new WalkSettlement(this.economy, new PlaytestRules());

    @Test
    void aKillPaysItsBountyAndScoresItWeighedByItsRank() {
        this.economy.startEconomy(0, 10);

        this.settlement.walkEnded(FakeEnemyWalk.killed(20).ranked(Rank.CHAMPION));

        assertThat(this.economy.state()).isEqualTo(new EconomyState(20, Rank.CHAMPION.scoreFor(20), 10));
    }

    @Test
    void leaksTakeNoMoreLivesThanAreLeftHoweverManyComeInOneTick() {
        this.economy.startEconomy(0, 3);

        this.settlement.walkEnded(FakeEnemyWalk.leaked(20, 5));
        this.settlement.walkEnded(FakeEnemyWalk.leaked(20, 1));

        assertThat(this.economy.state()).isEqualTo(new EconomyState(0, -40, 0));
    }
}
