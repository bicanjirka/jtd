package td.damage;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DamageMixTest {

    @Test
    void noDamageAndAnEvenSplitLeanTowardNeitherType() {
        DamageMix even = new DamageMix(50L, 50L);

        assertThat(DamageMix.none().lean(DamageType.PHYSICAL)).isZero();
        assertThat(even.lean(DamageType.PHYSICAL)).isZero();
        assertThat(even.lean(DamageType.MAGIC)).isZero();
    }

    @Test
    void aOneSidedMixLeansFullyTowardThatType() {
        DamageMix mix = new DamageMix(0L, 30L);

        assertThat(mix.dominant()).isEqualTo(DamageType.MAGIC);
        assertThat(mix.lean(DamageType.MAGIC)).isEqualTo(1f);
    }

    @Test
    void aThreeToOneMixLeansHalfwayTowardTheLargerTypeAndNotAtAllTowardTheOther() {
        DamageMix mix = new DamageMix(75L, 25L);

        assertThat(mix.dominant()).isEqualTo(DamageType.PHYSICAL);
        assertThat(mix.lean(DamageType.PHYSICAL)).isEqualTo(0.5f);
        assertThat(mix.lean(DamageType.MAGIC)).isZero();
    }

    @Test
    void noneIsTheIdentityOfPlus() {
        DamageMix mix = new DamageMix(7L, 0L);

        assertThat(mix.plus(DamageMix.none())).isEqualTo(mix);
        assertThat(DamageMix.none().plus(mix)).isEqualTo(mix);
    }
}
