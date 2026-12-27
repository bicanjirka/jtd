package td.ui.number;

import org.junit.jupiter.api.Test;
import td.damage.DamageUnits;
import td.ui.number.NumberAdmission.Air;
import td.ui.number.NumberAdmission.Asking;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NumberAdmissionTest {

    private static final int CEILING = 80;
    private static final int REGION = 1;
    private static final int OTHER_REGION = 2;

    private static DamageNumberTuning tuned(String text) {
        return switch (DamageNumberTuning.defaults().reading(text)) {
            case TuningReading.Read read -> read.tuning();
            case TuningReading.Refused refused -> throw new AssertionError(refused.problem());
        };
    }

    private static List<Integer> admitted(DamageNumberTuning tuning, Air air, Asking... asking) {
        return NumberAdmission.admitted(tuning, List.of(asking), air, new NumberPressure(), CEILING).stream()
                .map(Asking::hit).toList();
    }

    private static Air filled(long enemy, int region, int count) {
        Air air = new Air();
        for (int i = 0; i < count; i++) {
            air.rising(enemy, region);
        }
        return air;
    }

    @Test
    void onAQuietBoardEveryHitEarnsANumberZerosIncluded() {
        Asking big = Asking.of(0, 1, REGION, 40f);
        Asking small = Asking.of(1, 2, REGION, 1f);
        Asking zero = Asking.of(2, 3, OTHER_REGION, 0f).asZero();

        List<Integer> shown = admitted(DamageNumberTuning.defaults(), new Air(), big, small, zero);

        assertThat(shown).containsExactlyInAnyOrder(0, 1, 2);
    }

    @Test
    void withNoBarAHitShowsWhileItsRegionHasRoomHoweverSmall() {
        DamageNumberTuning tuning = tuned("region=3 floor=0 ceiling=0");
        Air nearlyFull = filled(9, REGION, 2);
        NumberPressure loaded = new NumberPressure();
        loaded.step(nearlyFull, tuning, 60);

        List<Asking> shown = NumberAdmission.admitted(tuning, List.of(Asking.of(0, 1, REGION, 0.01f)), nearlyFull, loaded,
                CEILING);

        assertThat(shown).hasSize(1);
    }

    @Test
    void aCritIsShownWhateverTheBarAndTheCaps() {
        String crowded = "enemy=1 region=1 floor=50 ceiling=50";
        Asking crit = Asking.of(0, 1, REGION, 1f).asCritical();

        List<Integer> critsAlways = admitted(tuned(crowded + " crits=1"), filled(1, REGION, 1), crit);
        List<Integer> critsAsAnyHit = admitted(tuned(crowded + " crits=0"), filled(1, REGION, 1), crit);

        assertThat(critsAlways).containsExactly(0);
        assertThat(critsAsAnyHit).isEmpty();
    }

    @Test
    void aKillGoesBeforeABiggerHitButStaysUnderItsRegionsCap() {
        DamageNumberTuning tuning = tuned("region=2 enemy=off kills=1");
        Asking bigger = Asking.of(0, 1, REGION, 90f);
        Asking kill = Asking.of(1, 2, REGION, 10f).asKill();

        List<Integer> oneSlotFree = admitted(tuning, filled(9, REGION, 1), bigger, kill);
        List<Integer> noSlotFree = admitted(tuning, filled(9, REGION, 2), bigger, kill);

        assertThat(oneSlotFree).containsExactly(1);
        assertThat(noSlotFree).isEmpty();
    }

    @Test
    void withKillsAlwaysAKillIsShownPastEveryCap() {
        Asking kill = Asking.of(0, 1, REGION, 10f).asKill();

        List<Integer> shown = admitted(tuned("region=1 kills=2"), filled(9, REGION, 1), kill);

        assertThat(shown).containsExactly(0);
    }

    @Test
    void anEnemyCarriesNoMoreRisingNumbersThanItsCap() {
        DamageNumberTuning tuning = tuned("enemy=2 region=off");

        List<Integer> shown = admitted(tuning, new Air(), Asking.of(0, 1, REGION, 5f), Asking.of(1, 1, REGION, 30f),
                Asking.of(2, 1, REGION, 10f), Asking.of(3, 1, REGION, 20f));

        assertThat(shown).containsExactlyInAnyOrder(1, 3);
    }

    @Test
    void aFullRegionTurnsAHitAwayWhileAQuietOneStillShowsIts() {
        DamageNumberTuning tuning = tuned("region=3 enemy=off");

        List<Integer> shown = admitted(tuning, filled(9, REGION, 3),
                Asking.of(0, 1, REGION, 50f), Asking.of(1, 2, OTHER_REGION, 5f));

        assertThat(shown).containsExactly(1);
    }

    @Test
    void aHitUnderTheBarEarnsNoNumber() {
        DamageNumberTuning tuning = tuned("floor=5 ceiling=5");

        List<Integer> shown = admitted(tuning, new Air(), Asking.of(0, 1, REGION, 4f), Asking.of(1, 2, REGION, 6f));

        assertThat(shown).containsExactly(1);
    }

    @Test
    void zerosAreTheFirstToGoOnceTheBarLeavesTheFloor() {
        DamageNumberTuning tuning = tuned("floor=0.1 ceiling=0.1");

        List<Integer> shown = admitted(tuning, new Air(),
                Asking.of(0, 1, REGION, 0f).asZero(), Asking.of(1, 2, REGION, 1f));

        assertThat(shown).containsExactly(1);
    }

    @Test
    void theBoardCapTurnsAwayWhatTheLocalCapsWouldLetThrough() {
        DamageNumberTuning tuning = tuned("board=3 enemy=off region=off");

        List<Integer> shown = admitted(tuning, new Air(), Asking.of(0, 1, 10, 5f), Asking.of(1, 2, 20, 5f),
                Asking.of(2, 3, 30, 5f), Asking.of(3, 4, 40, 5f), Asking.of(4, 5, 50, 5f));

        assertThat(shown).hasSize(3);
    }

    @Test
    void allShowsEveryHitInTheOrderItLandedUpToTheCeiling() {
        List<Asking> asking = List.of(Asking.of(0, 1, REGION, 1f), Asking.of(1, 1, REGION, 90f),
                Asking.of(2, 1, REGION, 2f), Asking.of(3, 2, REGION, 0f).asZero(), Asking.of(4, 2, REGION, 3f),
                Asking.of(5, 3, REGION, 4f), Asking.of(6, 3, REGION, 5f), Asking.of(7, 3, REGION, 6f));

        List<Asking> shown = NumberAdmission.everyOneUpTo(5, asking, new Air());

        assertThat(shown).extracting(Asking::hit).containsExactly(0, 1, 2, 3, 4);
    }

    @Test
    void nothingIsAdmittedPastTheCeilingNotEvenACrit() {
        Air full = filled(9, OTHER_REGION, CEILING);

        List<Integer> shown = admitted(DamageNumberTuning.defaults(), full, Asking.of(0, 1, REGION, 90f).asCritical());

        assertThat(shown).isEmpty();
    }

    @Test
    void aHitsWeightIsItsShareOfMaxHealthOrItsPoints() {
        int thirty = DamageUnits.ofPoints(30);
        int ten = DamageUnits.ofPoints(10);
        int threeHundred = DamageUnits.ofPoints(300);

        assertThat(NumberAdmission.weight(thirty, ten, 200, false)).isEqualTo(20f);
        assertThat(NumberAdmission.weight(thirty, ten, 200, true)).isEqualTo(40f);
        assertThat(NumberAdmission.weight(threeHundred, 0, 200, false)).isEqualTo(150f);
    }

    @Test
    void aBoardWithNoRegionsIsOneRegion() {
        int cell = 32;

        int near = NumberAdmission.regionOf(5f, 5f, cell, Float.POSITIVE_INFINITY);
        int far = NumberAdmission.regionOf(900f, 700f, cell, Float.POSITIVE_INFINITY);
        int insideEdge = NumberAdmission.regionOf(3 * cell - 1f, 5f, cell, 3f);
        int pastEdge = NumberAdmission.regionOf(3 * cell + 1f, 5f, cell, 3f);

        assertThat(near).isEqualTo(far);
        assertThat(insideEdge).isNotEqualTo(pastEdge);
    }
}
