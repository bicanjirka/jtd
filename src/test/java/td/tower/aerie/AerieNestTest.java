package td.tower.aerie;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AerieNestTest {

    private static final int GAP = 4;

    @Test
    void itHasRoomUntilItHoldsItsCapacity() {
        AerieNest nest = new AerieNest();

        nest.load(MissileKind.FROST);
        nest.load(MissileKind.FROST);

        assertThat(nest.hasRoom(3)).isTrue();
        assertThat(nest.hasRoom(2)).isFalse();
    }

    @Test
    void aLaunchTakesTheFrontMissileAndMakesTheNextWaitOutTheGap() {
        AerieNest nest = new AerieNest();
        nest.load(MissileKind.RUBY);
        nest.load(MissileKind.FROST);

        MissileKind first = nest.launch(GAP);
        for (int i = 1; i < GAP; i++) {
            nest.tick();
        }
        boolean readyEarly = nest.readyToLaunch();
        nest.tick();

        assertThat(first).isEqualTo(MissileKind.RUBY);
        assertThat(readyEarly).isFalse();
        assertThat(nest.readyToLaunch()).isTrue();
    }

    @Test
    void itLetsGoTheMissilesOfAKindItNoLongerHolds() {
        AerieNest nest = new AerieNest();
        nest.load(MissileKind.FROST);
        nest.load(MissileKind.SHADE);

        nest.keepOnly(kind -> kind == MissileKind.FROST, 2);

        assertThat(nest.missiles()).containsExactly(MissileKind.FROST);
    }
}
