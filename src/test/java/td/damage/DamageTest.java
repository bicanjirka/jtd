package td.damage;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DamageTest {

    @Test
    void noneIsTheIdentityElementOnBothSides() {
        Damage damage = Damage.physical(40);

        assertThat(Damage.none().plus(damage)).isEqualTo(damage);
        assertThat(damage.plus(Damage.none())).isEqualTo(damage);
    }

    @Test
    void plusIsAssociativeAcrossThreeAmounts() {
        Damage a = Damage.physical(10);
        Damage b = Damage.physical(20);
        Damage c = Damage.physical(30);

        assertThat(a.plus(b).plus(c)).isEqualTo(a.plus(b.plus(c)));
    }

    @Test
    void constructionClampsNegativeAmountsToZero() {
        assertThat(Damage.physical(-5).amount()).isZero();
        assertThat(new Damage(-5, DamageType.PHYSICAL).amount()).isZero();
    }

    @Test
    void aLethalDamageStaysLethalWhenAddedToScaledOrCapped() {
        Damage lethal = Damage.lethal(DamageType.PHYSICAL);

        assertThat(Damage.none().plus(lethal).lethal()).isTrue();
        assertThat(lethal.plus(Damage.physical(500)).lethal()).isTrue();
        assertThat(lethal.scaledBy(0.5f).lethal()).isTrue();
        assertThat(lethal.cappedAt(100).lethal()).isTrue();
    }

    @Test
    void trueDamageStaysTrueWhenAddedToScaledOrCappedAndWillNotMixWithAReducedOne() {
        Damage exact = Damage.trueDamage(DamageType.MAGIC, 500);

        assertThat(exact.plus(Damage.trueDamage(DamageType.MAGIC, 300))).isEqualTo(Damage.trueDamage(DamageType.MAGIC, 800));
        assertThat(Damage.none().plus(exact)).isEqualTo(exact);
        assertThat(exact.scaledBy(0.5f).reducible()).isFalse();
        assertThat(exact.cappedAt(100).reducible()).isFalse();
        assertThatThrownBy(() -> exact.plus(Damage.magic(300))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void scaledByAppliesTheFactorAndRoundsToTheNearestInt() {
        assertThat(Damage.physical(1000).scaledBy(0.75f).amount()).isEqualTo(750);
    }

    @Test
    void scalingByANegativeFactorClampsAtZeroRatherThanHealing() {
        assertThat(Damage.physical(100).scaledBy(-0.5f).amount()).isZero();
    }

    @Test
    void scaledByPreservesType() {
        assertThat(Damage.magic(1000).scaledBy(0.5f).type()).isEqualTo(DamageType.MAGIC);
    }

    @Test
    void aZeroAmountDamageIsTheIdentityRegardlessOfEitherSidesType() {
        Damage physical = Damage.physical(40);

        assertThat(Damage.magic(0).plus(physical)).isEqualTo(physical);
        assertThat(physical.plus(Damage.magic(0))).isEqualTo(physical);
    }

    @Test
    void combiningTwoNonZeroDamagesOfDifferentTypesThrows() {
        Damage physical = Damage.physical(10);
        Damage magic = Damage.magic(10);

        assertThatThrownBy(() -> physical.plus(magic)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cappedAtLimitsTheAmountAndPreservesType() {
        Damage capped = Damage.magic(100).cappedAt(30);

        assertThat(capped.amount()).isEqualTo(30);
        assertThat(capped.type()).isEqualTo(DamageType.MAGIC);
    }

    @Test
    void cappedAtAboveTheCurrentAmountLeavesItUnchanged() {
        assertThat(Damage.physical(30).cappedAt(100)).isEqualTo(Damage.physical(30));
    }

    @Test
    void freshDamageIsNotCriticalByDefault() {
        assertThat(Damage.physical(100).critical()).isFalse();
        assertThat(new Damage(100, DamageType.PHYSICAL).critical()).isFalse();
    }

    @Test
    void scaledByPreservesTheCriticalFlag() {
        assertThat(new Damage(1500, DamageType.PHYSICAL, true).scaledBy(0.5f).critical()).isTrue();
    }

    @Test
    void cappedAtPreservesTheCriticalFlag() {
        assertThat(new Damage(1500, DamageType.PHYSICAL, true).cappedAt(500).critical()).isTrue();
    }

    @Test
    void combiningTwoNonZeroDamagesIsCriticalIfEitherSideWas() {
        Damage crit = new Damage(15, DamageType.PHYSICAL, true);
        Damage normal = Damage.physical(10);

        assertThat(crit.plus(normal).critical()).isTrue();
        assertThat(normal.plus(crit).critical()).isTrue();
    }
}
