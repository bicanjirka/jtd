package td.tower.proc;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.FakeEnemyMob;
import td.stat.DisruptionPenalty;
import td.stat.StatModifiers;
import td.tower.TowerBaseStats;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TowerTerm;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class HitBonusesTest {

    private static final TowerStats SHOT = TowerStats.of(new TowerBaseStats(10, 3f, 20), StatModifiers.none(),
            StatModifiers.none(), DisruptionPenalty.none(), 10, Set.of());

    private static HitContext hit(FakeEnemyMob target) {
        return HitContext.of(target, HitKind.DIRECT, 0.5f, SHOT);
    }

    private static final HitCondition EXPOSED = new HitCondition.TargetHasAnyOf(Set.of(EffectKind.EXPOSED));

    @Test
    void aConditionalBonusAppliesOnlyWhenItHolds() {
        HitBonus onExposed = HitBonus.when(EXPOSED, HitAdjustment.damage(0.4f));
        FakeEnemyMob exposed = FakeEnemyMob.at(0, 0);
        exposed.applyEffect(Effect.exposed(100, DamageSink.none()));

        HitAdjustment onTheExposed = HitBonuses.fold(List.of(onExposed), hit(exposed));
        HitAdjustment onAnother = HitBonuses.fold(List.of(onExposed), hit(FakeEnemyMob.at(0, 0)));

        assertThat(onTheExposed.damageFactor()).isCloseTo(1.4f, within(1e-6f));
        assertThat(onAnother).isEqualTo(HitAdjustment.none());
    }

    @Test
    void anAdjustmentRaisesTheAttacksCritChanceCritDamageAndAccuracy() {
        AttackProfile attack = AttackProfile.critChance(0.1f).withCritMultiplier(2f);

        AttackProfile adjusted = HitAdjustment.critChance(0.2f).plus(HitAdjustment.critMultiplier(1f))
                .plus(HitAdjustment.accuracy(10f)).applyTo(attack);

        assertThat(adjusted.critChance()).isCloseTo(0.3f, within(1e-6f));
        assertThat(adjusted.critMultiplier()).isCloseTo(3f, within(1e-6f));
        assertThat(adjusted.accuracy()).isCloseTo(10f, within(1e-6f));
    }

    @Test
    void bonusesAdd() {
        List<HitBonus> bonuses = List.of(HitBonus.when(new HitCondition.Always(), HitAdjustment.damage(0.4f)),
                HitBonus.when(new HitCondition.Always(), HitAdjustment.damage(0.5f)),
                HitBonus.when(new HitCondition.Always(), HitAdjustment.critChance(0.1f)));

        HitAdjustment total = HitBonuses.fold(bonuses, hit(FakeEnemyMob.at(0, 0)));

        assertThat(total.damageFactor()).isCloseTo(1.9f, within(1e-6f));
        assertThat(total.critChance()).isCloseTo(0.1f, within(1e-6f));
    }

    @Test
    void perFocusScalesWithTheFocusUpToItsMax() {
        HitBonus huntersMark = HitBonus.per(new HitScaling.PerFocus(TowerTerm.STEADY_AIM, 5), HitAdjustment.damage(0.2f));
        HitContext third = hit(FakeEnemyMob.at(0, 0)).withFocus(3, false);
        HitContext ninth = hit(FakeEnemyMob.at(0, 0)).withFocus(9, false);

        assertThat(huntersMark.adjustmentFor(third).damage()).isCloseTo(0.6f, within(1e-6f));
        assertThat(huntersMark.adjustmentFor(ninth).damage()).isCloseTo(1f, within(1e-6f));
    }

    @Test
    void perRangeShareScalesWithDistance() {
        HitBonus far = HitBonus.per(new HitScaling.PerRangeShare(), HitAdjustment.damage(1f));

        assertThat(far.adjustmentFor(hit(FakeEnemyMob.at(0, 0))).damage()).isCloseTo(0.5f, within(1e-6f));
    }

    @Test
    void aBonusThatGrowsWithFocusAloneIsAStatChangePerStepUpToItsMax() {
        HitAdjustment step = HitAdjustment.range(0.5f).plus(HitAdjustment.critChance(0.1f));
        HitBonus perStack = HitBonus.per(new HitScaling.PerFocus(TowerTerm.STEADY_AIM, 3), step);

        StatModifiers<TowerStat> none = perStack.standingAt(0);
        StatModifiers<TowerStat> two = perStack.standingAt(2);
        StatModifiers<TowerStat> pastMax = perStack.standingAt(9);

        assertThat(perStack.standing()).isTrue();
        assertThat(none).isEqualTo(StatModifiers.none());
        assertThat(two).isEqualTo(step.times(2f).asModifiers());
        assertThat(pastMax).isEqualTo(step.times(3f).asModifiers());
        assertThat(pastMax.get(TowerStat.RANGE).flat()).isEqualTo(1.5f);
    }

    @Test
    void aBonusThatWaitsOnTheTargetOrHoldsOnceIsNoStatChange() {
        HitBonus elites = HitBonus.when(EXPOSED, HitAdjustment.critChance(0.5f));
        HitBonus once = HitBonus.per(new HitScaling.Once(), HitAdjustment.critChance(0.5f));

        assertThat(elites.standing()).isFalse();
        assertThat(once.standing()).isFalse();
    }

    @Test
    void aRangeBonusThatWaitsOnTheTargetIsRejected() {
        assertThatThrownBy(() -> HitBonus.when(EXPOSED, HitAdjustment.range(1f)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> HitBonus.per(new HitScaling.PerRangeShare(), HitAdjustment.range(1f)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> HitBonus.per(new HitScaling.Once(), HitAdjustment.range(1f)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
