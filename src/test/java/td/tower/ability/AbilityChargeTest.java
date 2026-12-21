package td.tower.ability;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeTerm;
import td.term.TermText;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AbilityChargeTest {

    private static final FakeTerm SPELL = new FakeTerm("fake.spell", "Spell", TermText.of("a fake spell"));
    private static final FakeTerm SPARK = new FakeTerm("fake.spark", "Spark", TermText.of("a fake currency"));
    private static final int COST = 2;

    @Test
    void aBarThePlayerCastsFromStopsAtItsCostAndChargesAgainAfterACast() {
        AbilityCharge charge = new AbilityCharge(Ability.of(SPELL, SPARK, COST).castByPlayer());

        charge.earn(AbilityUnits.whole(AbilityBar.CAPACITY), 7);
        AbilityUnits full = charge.state().bar().fill();
        int readySince = charge.readySince();
        charge.spend();
        charge.earn(AbilityUnits.whole(1), 9);

        assertThat(full).isEqualTo(AbilityUnits.whole(COST));
        assertThat(readySince).isEqualTo(7);
        assertThat(charge.state().bar().fill()).isEqualTo(AbilityUnits.whole(1));
    }

    @Test
    void aBarItsTowerCastsFromFillsPastItsCost() {
        AbilityCharge charge = new AbilityCharge(Ability.of(SPELL, SPARK, COST));

        charge.earn(AbilityUnits.whole(AbilityBar.CAPACITY), 7);

        assertThat(charge.state().bar().fill()).isEqualTo(AbilityUnits.whole(AbilityBar.CAPACITY));
    }

    @Test
    void aChargeIsReadySinceTheTickItsCostCameInAndNotALaterEarning() {
        AbilityCharge charge = new AbilityCharge(Ability.of(SPELL, SPARK, COST).castByPlayer());

        charge.earn(AbilityUnits.of(0.5f), 3);
        charge.earn(AbilityUnits.of(0.5f), 5);
        charge.earn(AbilityUnits.whole(1), 8);

        assertThat(charge.readySince()).isEqualTo(5);
    }

    @Test
    void aKeptBarThePlayerCastsFromHoldsNoMoreThanItsCostWhenRenewedOrRestored() {
        Ability kept = Ability.of(SPELL, SPARK, COST).keptBetweenWaves().castByPlayer();
        AbilityCharge renewed = new AbilityCharge(kept);
        renewed.earn(AbilityUnits.whole(AbilityBar.CAPACITY), 1);
        AbilityCharge carried = new AbilityCharge(kept);
        AbilityCharge restored = new AbilityCharge(kept);

        carried.keepFrom(renewed);
        restored.restore(AbilityUnits.whole(AbilityBar.CAPACITY));

        assertThat(List.of(renewed, carried, restored)).allSatisfy(charge ->
                assertThat(charge.state().bar().fill()).isEqualTo(AbilityUnits.whole(COST)));
    }
}
