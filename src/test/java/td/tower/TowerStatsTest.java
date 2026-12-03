package td.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.stat.DisruptionPenalty;
import td.stat.StatModifiers;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class TowerStatsTest {

    private static final TowerBaseStats BASE = new TowerBaseStats(1, 2f, 20);

    private static TowerStats of(StatModifiers<TowerStat> own, DisruptionPenalty disruption) {
        return TowerStats.of(BASE, own, StatModifiers.none(), disruption, 10, Set.of());
    }

    @Test
    void aTowersPenetrationStatsShowOnItsAttack() {
        TowerStats stats = of(TowerModifiers.magicPenetration(0.25f)
                .plus(TowerModifiers.armorPenetration(0.5f)).plus(TowerModifiers.flatPenetration(1f)),
                DisruptionPenalty.none());

        assertThat(stats.attack().magicPenetration()).isEqualTo(0.25f);
        assertThat(stats.attack().armorPenetration()).isEqualTo(0.5f);
        assertThat(stats.attack().flatPenetration()).isEqualTo(1f);
    }

    @Test
    void aTowersAttackCapabilitiesShowOnItsAttack() {
        TowerStats plain = of(StatModifiers.none(), DisruptionPenalty.none());
        TowerStats capable = TowerStats.of(BASE, StatModifiers.none(), StatModifiers.none(), DisruptionPenalty.none(), 10,
                Set.of(TowerCapability.GUARANTEED_CRIT));

        assertThat(plain.attack().guaranteedCrit()).isFalse();
        assertThat(capable.attack().guaranteedCrit()).isTrue();
    }

    @Test
    void attackSpeedBonusesAdd() {
        TowerStats stats = of(TowerModifiers.attackSpeed(0.3f).plus(TowerModifiers.attackSpeed(0.25f)),
                DisruptionPenalty.none());

        assertThat(stats.attackRate()).isCloseTo(1.55, within(1e-6));
    }

    @Test
    void attackSpeedStaysBetweenAQuarterAndTenTimesTheBaseRate() {
        assertThat(of(TowerModifiers.attackSpeed(-2f), DisruptionPenalty.none()).attackRate())
                .isCloseTo(0.25, within(1e-6));
        assertThat(of(TowerModifiers.attackSpeed(20f), DisruptionPenalty.none()).attackRate())
                .isCloseTo(10.0, within(1e-6));
    }

    @Test
    void disruptionLowersRangeByCellsAndAttackSpeedByWhatTheAurasLeave() {
        TowerStats stats = of(TowerModifiers.disruptionTaken(0.5f), new DisruptionPenalty(0.4f, 0.6f));

        assertThat(stats.range()).isCloseTo(2f - 0.3f, within(1e-5f));
        assertThat(stats.attackRate()).isCloseTo(0.8, within(1e-6));
    }

    @Test
    void howHardATowerIsDisruptedIsTheLargestShareTakenOfItsSpeedItsReachOrItsHits() {
        StatModifiers<TowerStat> halfTaken = TowerModifiers.disruptionTaken(0.5f);

        float speed = of(halfTaken, new DisruptionPenalty(0.8f, 0.2f)).disruptionStrength();
        float reach = of(halfTaken, new DisruptionPenalty(0.1f, 1.2f)).disruptionStrength();
        float hits = of(halfTaken, new DisruptionPenalty(0.1f, 0.2f, 0.9f)).disruptionStrength();
        float whole = of(StatModifiers.none(), new DisruptionPenalty(1.5f, 0f)).disruptionStrength();

        assertThat(speed).isCloseTo(0.8f * 0.5f, within(1e-6f));
        assertThat(reach).isCloseTo(1.2f * 0.5f / 2f, within(1e-6f));
        assertThat(hits).isCloseTo(0.9f * 0.5f, within(1e-6f));
        assertThat(whole).isEqualTo(1f);
        assertThat(of(halfTaken, DisruptionPenalty.none()).disruptionStrength()).isZero();
    }

    @Test
    void anAuraTakesAShareOfTheMissChanceAwayToo() {
        TowerStats stats = of(TowerModifiers.disruptionTaken(0.5f), DisruptionPenalty.blinding(0.75f));

        assertThat(stats.missChance()).isEqualTo(0.375f);
    }

    @Test
    void missChancesOfSeveralFieldsCombineAsIndependentChances() {
        DisruptionPenalty both = DisruptionPenalty.blinding(0.5f).plus(DisruptionPenalty.blinding(0.5f));

        assertThat(both.missChance()).isEqualTo(0.75f);
    }

    @Test
    void disruptionTakenMultipliesAcrossAuras() {
        TowerStats stats = of(TowerModifiers.disruptionTaken(0.5f).plus(TowerModifiers.disruptionTaken(0.5f)),
                DisruptionPenalty.none());

        assertThat(stats.value(TowerStat.DISRUPTION_TAKEN)).isEqualTo(0.25f);
    }

    @Test
    void rangeNeverDropsBelowHalfACell() {
        TowerStats stats = of(TowerModifiers.range(-5f), new DisruptionPenalty(0f, 3f));

        assertThat(stats.range()).isEqualTo(0.5f);
    }

    @Test
    void anAuraBuffAndADisruptionPenaltyAddUp() {
        TowerStats stats = TowerStats.of(BASE, StatModifiers.none(), TowerFixtures.percent(TowerStat.RANGE, 0.5f),
                new DisruptionPenalty(0.25f, 0.2f), 10, java.util.Set.of());

        assertThat(stats.range()).isCloseTo((2f - 0.2f) * 1.5f, within(1e-5f));
        assertThat(stats.attackRate()).isCloseTo(0.75, within(1e-6));
    }

    @Test
    void reachForXpKeepsTheBuffedRangeAndIgnoresTheDisruption() {
        TowerStats stats = TowerStats.of(BASE, StatModifiers.none(), TowerFixtures.percent(TowerStat.RANGE, 0.5f),
                new DisruptionPenalty(0.25f, 0.2f), 10, java.util.Set.of());

        assertThat(stats.reachReal()).isCloseTo(2f * 1.5f * 10, within(1e-4f));
    }
}
