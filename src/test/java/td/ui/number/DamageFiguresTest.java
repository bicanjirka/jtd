package td.ui.number;

import org.junit.jupiter.api.Test;
import td.damage.DamageUnits;

import java.util.OptionalInt;

import static org.assertj.core.api.Assertions.assertThat;

class DamageFiguresTest {

    @Test
    void aHitShowsWhatItWasWorthInWholePoints() {
        DamageFigures.Shown shown = DamageFigures.of(DamageUnits.ofPoints(150), 0);

        assertThat(shown.worth()).isEqualTo(OptionalInt.of(150));
        assertThat(shown.shield()).isEmpty();
    }

    @Test
    void aHitWorthUnderHalfAPointShowsZeroAndFromHalfAPointOne() {
        int justUnderHalf = DamageUnits.PER_POINT / 2 - 1;

        DamageFigures.Shown underHalf = DamageFigures.of(justUnderHalf, 0);
        DamageFigures.Shown half = DamageFigures.of(DamageUnits.PER_POINT / 2, 0);

        assertThat(underHalf.worth()).isEqualTo(OptionalInt.of(0));
        assertThat(underHalf.isZero()).isTrue();
        assertThat(half.worth()).isEqualTo(OptionalInt.of(1));
        assertThat(half.isZero()).isFalse();
    }

    @Test
    void aShieldsShareShowsAsANumberOfItsOwn() {
        DamageFigures.Shown shown = DamageFigures.of(DamageUnits.ofPoints(100), DamageUnits.ofPoints(300));

        assertThat(shown.worth()).isEqualTo(OptionalInt.of(100));
        assertThat(shown.shield()).isEqualTo(OptionalInt.of(300));
    }

    @Test
    void aHitAShieldSoakedWholeShowsOnlyTheShieldsShare() {
        DamageFigures.Shown shown = DamageFigures.of(0, DamageUnits.ofPoints(400));

        assertThat(shown.worth()).isEmpty();
        assertThat(shown.shield()).isEqualTo(OptionalInt.of(400));
        assertThat(shown.isZero()).isFalse();
    }
}
