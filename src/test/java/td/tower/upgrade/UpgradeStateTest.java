package td.tower.upgrade;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.tower.TowerStat;

import static org.assertj.core.api.Assertions.assertThat;

class UpgradeStateTest {

    private static final UpgradeNode RANGE = UpgradeNode.of("range", "Range", 10)
            .withModifiers(TowerFixtures.percent(TowerStat.RANGE, 0.15f));

    @Test
    void noneOwnsNothing() {
        UpgradeState state = UpgradeState.none();

        assertThat(state.owns(RANGE.id())).isFalse();
    }

    @Test
    void withAddsANodeWithoutMutatingTheOriginalState() {
        UpgradeState before = UpgradeState.none();

        UpgradeState after = before.with(RANGE);

        assertThat(before.owns(RANGE.id())).isFalse();
        assertThat(after.owns(RANGE.id())).isTrue();
    }
}
