package td.tower.targeting;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyMob;
import td.fixtures.FakeEnemyMob;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class NearestSelectorTest {

    @Test
    void theClosestCandidateToTheGivenPointIsSelected() {
        FakeEnemyMob near = FakeEnemyMob.at(5, 0);
        FakeEnemyMob far = FakeEnemyMob.at(50, 0);

        Optional<EnemyMob> selected = new NearestSelector(0, 0).selectFrom(List.of(far, near));

        assertThat(selected).contains(near);
    }

    @Test
    void theClosestCandidateToAPointAwayFromTheOriginIsSelectedAlongEitherAxis() {
        FakeEnemyMob nearOnX = FakeEnemyMob.at(110, 100);
        FakeEnemyMob farOnX = FakeEnemyMob.at(40, 100);
        FakeEnemyMob nearOnY = FakeEnemyMob.at(100, 110);
        FakeEnemyMob farOnY = FakeEnemyMob.at(100, 40);
        NearestSelector fromPoint = new NearestSelector(100, 100);

        Optional<EnemyMob> alongX = fromPoint.selectFrom(List.of(farOnX, nearOnX));
        Optional<EnemyMob> alongY = fromPoint.selectFrom(List.of(farOnY, nearOnY));

        assertThat(alongX).contains(nearOnX);
        assertThat(alongY).contains(nearOnY);
    }

    @Test
    void emptyCandidatesSelectsNothing() {
        Optional<EnemyMob> selected = new NearestSelector(0, 0).selectFrom(List.of());

        assertThat(selected).isEmpty();
    }
}
