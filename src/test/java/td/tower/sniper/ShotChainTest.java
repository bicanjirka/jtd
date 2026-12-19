package td.tower.sniper;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.enemy.EnemyMob;
import td.fixtures.FakeEnemyMob;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ShotChainTest {

    private final EnemyMob first = FakeEnemyMob.at(0, 0);
    private final EnemyMob second = FakeEnemyMob.at(10, 0);

    private final ShotChain chain = ShotChain.of(SniperShot.of(AttackProfile.none()));

    @Test
    void aHopNeverFliesBackToAnEnemyTheShotAlreadyStruck() {
        EnemyMob third = FakeEnemyMob.at(20, 0);
        ShotChain struck = this.chain.landedOn(this.first).landedOn(this.second);

        List<EnemyMob> targets = struck.hopTargets(List.of(this.first, this.second, third), 3);

        assertThat(targets).containsExactly(third);
    }

    @Test
    void theChainHopsNoMoreOnceItHasHoppedItsCapOfTimes() {
        List<EnemyMob> near = List.of(this.first, this.second, FakeEnemyMob.at(20, 0));
        ShotChain fired = this.chain.landedOn(this.first);
        ShotChain hopped = fired.landedOn(this.second);

        assertThat(fired.hopTargets(near, 1)).isNotEmpty();
        assertThat(hopped.hopTargets(near, 1)).isEmpty();
        assertThat(hopped.hopTargets(near, 2)).isNotEmpty();
    }
}
