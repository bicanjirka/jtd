package td.stat;

import org.junit.jupiter.api.Test;
import td.damage.AttackOrigin;

import static org.assertj.core.api.Assertions.assertThat;

class TowerFreezesTest {

    private final TowerFreezes freezes = new TowerFreezes();
    private final AttackOrigin tower = AttackOrigin.fresh();

    private static TowerFreeze picked(int from, int until) {
        return TowerFreeze.onPicked(0, 0, from, until);
    }

    @Test
    void aFreezeHoldsItsTowerAloneAndOnlyUntilItEnds() {
        this.freezes.freeze(this.tower, picked(10, 20));

        assertThat(this.freezes.isFrozen(this.tower, 5, 5, 9)).isFalse();
        assertThat(this.freezes.isFrozen(this.tower, 5, 5, 10)).isTrue();
        assertThat(this.freezes.isFrozen(this.tower, 5, 5, 19)).isTrue();
        assertThat(this.freezes.isFrozen(this.tower, 5, 5, 20)).isFalse();
        assertThat(this.freezes.isFrozen(AttackOrigin.fresh(), 5, 5, 10)).isFalse();
    }

    @Test
    void aShorterFreezeNeverCutsALongerOneShort() {
        this.freezes.freeze(this.tower, picked(10, 50));

        this.freezes.freeze(this.tower, picked(20, 30));
        this.freezes.freezeAround(TowerFreeze.around(0, 0, 100f, 20, 40));

        assertThat(this.freezes.isFrozen(this.tower, 0, 0, 49)).isTrue();
    }

    @Test
    void aFreezeAroundItsCasterHoldsEveryTowerInItsReachOneBuiltMeanwhileIncluded() {
        this.freezes.freezeAround(TowerFreeze.around(100, 100, 50f, 10, 20));

        assertThat(this.freezes.isFrozen(AttackOrigin.fresh(), 140, 100, 15)).isTrue();
        assertThat(this.freezes.isFrozen(AttackOrigin.fresh(), 151, 100, 15)).isFalse();
        assertThat(this.freezes.isFrozen(AttackOrigin.fresh(), 140, 100, 20)).isFalse();
    }
}
