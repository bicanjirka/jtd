package td.tower.targeting;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.fixtures.FakeEnemyMob;

import static org.assertj.core.api.Assertions.assertThat;

class ExecuteThresholdTest {

    private static final ExecuteThreshold LINE = new ExecuteThreshold(0.25f, Rank.ELITE);

    @Test
    void aHitThatLeavesAnEnemyExactlyOnTheLineDoesNotLeaveItUnder() {
        EnemyMob whole = FakeEnemyMob.at(0, 0).withHealth(100).atHealthFraction(1f);

        assertThat(LINE.leftUnderBy(whole, 75)).isFalse();
        assertThat(LINE.leftUnderBy(whole, 76)).isTrue();
    }
}
