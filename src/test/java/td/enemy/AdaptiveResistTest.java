package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.damage.DamageMix;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.fixtures.EnemyFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class AdaptiveResistTest {
    private static final AdaptiveResist PLATING = AdaptiveResist.against(DamageType.PHYSICAL, 25f, 400f);

    @Test
    void againstDominantResolvesToNoResistAtAnEvenOrEmptyMix() {
        AdaptiveResist adaptive = AdaptiveResist.againstDominant(25f);
        DamageMix even = DamageMix.of(Damage.physical(10)).plus(DamageMix.of(Damage.magic(10)));

        assertThat(adaptive.resolvedFor(DamageMix.none())).isEmpty();
        assertThat(adaptive.resolvedFor(even)).isEmpty();
    }

    @Test
    void againstDominantResolvesToTheFullResistAgainstAOneSidedMixsTypeOnly() {
        Trait resist = AdaptiveResist.againstDominant(25f).resolvedFor(DamageMix.of(Damage.magic(10))).orElseThrow();

        assertThat(EnemyFixtures.landedThrough(resist, Damage.magic(100))).isEqualTo(Damage.magic(80));
        assertThat(EnemyFixtures.landedThrough(resist, Damage.physical(100))).isEqualTo(Damage.physical(100));
    }

    @Test
    void againstDominantResolvesToAProportionallyWeakerResistAtAPartlyOneSidedMix() {
        DamageMix threeToOne = DamageMix.of(Damage.physical(75)).plus(DamageMix.of(Damage.magic(25)));

        Trait resist = AdaptiveResist.againstDominant(25f).resolvedFor(threeToOne).orElseThrow();

        assertThat(EnemyFixtures.landedThrough(resist, Damage.physical(100))).isEqualTo(Damage.physical(89));
    }

    @Test
    void aFixedTypeResistKeepsItsEvenStrengthWithNoDamageAnEvenSplitOrAMagicHeavyMix() {
        DamageMix even = DamageMix.of(Damage.physical(10)).plus(DamageMix.of(Damage.magic(10)));
        DamageMix allMagic = DamageMix.of(Damage.magic(10));

        for (DamageMix mix : new DamageMix[] {DamageMix.none(), even, allMagic}) {
            Trait resist = PLATING.resolvedFor(mix).orElseThrow();
            assertThat(EnemyFixtures.landedThrough(resist, Damage.physical(100))).isEqualTo(Damage.physical(80));
        }
    }

    @Test
    void aPerHitResistTakesItsPointsOffEveryHitOfItsTypeInsteadOfAShare() {
        Trait resist = AdaptiveResist.perHitAgainst(DamageType.PHYSICAL, 5f, 5f).resolvedFor(DamageMix.none())
                .orElseThrow();

        assertThat(EnemyFixtures.landedThrough(resist, Damage.physical(DamageUnits.ofPoints(100))))
                .isEqualTo(Damage.physical(DamageUnits.ofPoints(95)));
        assertThat(EnemyFixtures.landedThrough(resist, Damage.physical(DamageUnits.ofPoints(30))))
                .isEqualTo(Damage.physical(DamageUnits.ofPoints(25)));
        assertThat(EnemyFixtures.landedThrough(resist, Damage.magic(100))).isEqualTo(Damage.magic(100));
    }

    @Test
    void aFixedTypeResistHardensLinearlyToItsFullStrengthAsTheMixLeansTowardItsType() {
        DamageMix threeToOne = DamageMix.of(Damage.physical(75)).plus(DamageMix.of(Damage.magic(25)));

        Trait halfway = PLATING.resolvedFor(threeToOne).orElseThrow();
        Trait full = PLATING.resolvedFor(DamageMix.of(Damage.physical(10))).orElseThrow();

        assertThat(EnemyFixtures.landedThrough(halfway, Damage.physical(100))).isEqualTo(Damage.physical(32));
        assertThat(EnemyFixtures.landedThrough(full, Damage.physical(100))).isEqualTo(Damage.physical(20));
        assertThat(EnemyFixtures.landedThrough(full, Damage.magic(100))).isEqualTo(Damage.magic(100));
    }

    @Test
    void aPerHitResistAgainstTheDominantTypeTakesItsPointsOffThatTypesHitsOnlyAndNothingAtAnEvenMix() {
        AdaptiveResist adaptive = AdaptiveResist.perHitAgainstDominant(5f);
        DamageMix even = DamageMix.of(Damage.magic(10)).plus(DamageMix.of(Damage.physical(10)));

        Trait resist = adaptive.resolvedFor(DamageMix.of(Damage.magic(10))).orElseThrow();

        assertThat(EnemyFixtures.landedThrough(resist, Damage.magic(DamageUnits.ofPoints(100))))
                .isEqualTo(Damage.magic(DamageUnits.ofPoints(95)));
        assertThat(EnemyFixtures.landedThrough(resist, Damage.physical(DamageUnits.ofPoints(100))))
                .isEqualTo(Damage.physical(DamageUnits.ofPoints(100)));
        assertThat(adaptive.resolvedFor(even)).isEmpty();
    }
}
