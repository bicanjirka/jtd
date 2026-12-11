package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.effect.AgilityShieldTemplate;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.EnGardeTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** An enemy that farms agility as it walks, and what follows that agility. */
class FarmedAgilityTest {

    private static final float PER_CELL = 5f;
    private static final float PER_CRIT = 10f;
    private static final int REST = Farmed.CRIT_REST_TICKS;
    private static final float BASE = 30f;
    private static final float HALF = 0.5f;
    private static final float ROUNDING = 0.01f;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private EnemyDefinition definition() {
        return EnemyFixtures.simpleDefinition("farmer").withHealthAndPrice(10_000, 1).withAgility(BASE)
                .withTraits(List.of(new FarmedAgilityTrait(PER_CELL, PER_CRIT)));
    }

    private static float agility(DefinedEnemyMob mob) {
        return mob.stats().value(EnemyStat.AGILITY);
    }

    private float cellsWalked(DefinedEnemyMob mob) {
        return (float) (mob.appearance().walked(1) / this.world.getBoard().scale());
    }

    private void tick(int from, int to) {
        EnemyFixtures.tickEnemies(this.world, from, to);
    }

    @Test
    void agilityGrowsWithTheCellsWalkedAndNotWithTheTimeItTakes() {
        DefinedEnemyMob walker = EnemyFixtures.liveMob(this.world, this.definition());
        DefinedEnemyMob held = EnemyFixtures.liveMob(this.world, this.definition());
        held.applyEffect(Effect.chill(HALF, 1000, DamageSink.none()));

        this.tick(1, 40);

        assertThat(this.cellsWalked(held)).isLessThan(this.cellsWalked(walker));
        assertThat(agility(walker)).isCloseTo(BASE + PER_CELL * this.cellsWalked(walker), within(ROUNDING));
        assertThat(agility(held)).isCloseTo(BASE + PER_CELL * this.cellsWalked(held), within(ROUNDING));
    }

    @Test
    void aCritTakesAgilityOnceAndAgainOnlyAfterItsRest() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, this.definition().withBaseSpeed(0f));
        this.tick(1, 1);

        crit(mob);
        crit(mob);
        float afterTwoAtOnce = agility(mob);
        this.tick(2, REST);
        crit(mob);
        float justBefore = agility(mob);
        this.tick(REST + 1, REST + 1);
        crit(mob);

        assertThat(afterTwoAtOnce).isEqualTo(BASE - PER_CRIT);
        assertThat(justBefore).isEqualTo(BASE - PER_CRIT);
        assertThat(agility(mob)).isEqualTo(BASE - 2 * PER_CRIT);
    }

    @Test
    void frozenItHasNoneAndThawedItHasItsFarmAgainLessTheCritsItTook() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, this.definition().withBaseSpeed(0f));
        this.tick(1, 1);

        mob.applyEffect(Effect.freeze(5, DamageSink.none()));
        crit(mob);
        this.tick(2, 3);
        float frozen = agility(mob);
        this.tick(4, 10);

        assertThat(frozen).isZero();
        assertThat(agility(mob)).isEqualTo(BASE - PER_CRIT);
    }

    @Test
    void agilityFollowsSpiritAboveAndBelowZero() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, this.definition().withBaseSpeed(0f).withSpirit(20f));
        this.tick(1, 1);

        float above = agility(mob);
        mob.applyEffect(Effect.sickened(50));
        this.tick(2, 3);

        assertThat(above).isEqualTo(BASE + 20f);
        assertThat(agility(mob)).isEqualTo(BASE - 30f);
    }

    @Test
    void speedFollowsAgilityOnlyFromItsPhase() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, this.definition().withAgility(100f)
                .withTraits(List.of(new PhasedTrait(PhaseSpan.from(1), new AgileStrideTrait(4f)))).withPhases(inHalves()));
        this.tick(1, 2);
        float before = mob.getSpeed();

        mob.doDamage(Damage.physical(mob.getHealth() / 2));
        this.tick(3, 4);

        assertThat(mob.getSpeed()).isCloseTo(before * 1.25f, within(ROUNDING));
    }

    @Test
    void eachStanceItTakesAddsAStackForGoodAndABrokenOneAddsNone() {
        Ability stance = new Ability(AbilityTerm.GUARD, new PeriodicTrigger(10),
                new ApplyEffectAction(new EnGardeTemplate(), new SelfTarget())).withCast(CastTime.focused(4));
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("poser")
                .withAbilities(List.of(stance)));
        this.tick(1, 25);
        int twice = mob.effectStacks(EffectKind.EN_GARDE);

        this.tick(26, 31);
        mob.applyEffect(Effect.dazed(2, DamageSink.none()));
        this.tick(32, 37);

        assertThat(twice).isEqualTo(2);
        assertThat(mob.effectStacks(EffectKind.EN_GARDE)).isEqualTo(2);
    }

    @Test
    void theShieldAPhaseRaisesFollowsAgilityAndThereIsNoneWithoutAny() {
        float share = 0.001f;
        EnemyDefinition shielded = EnemyFixtures.simpleDefinition("shielded").withHealthAndPrice(1000, 1).withAgility(BASE)
                .withPhases(inHalves()).withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PhaseBeganTrigger(1),
                        new ApplyEffectAction(new AgilityShieldTemplate(share), new SelfTarget()))));
        DefinedEnemyMob free = EnemyFixtures.liveMob(this.world, shielded);
        DefinedEnemyMob held = EnemyFixtures.liveMob(this.world, shielded);
        this.tick(1, 1);

        held.applyEffect(Effect.dazed(20, DamageSink.none()));
        free.doDamage(Damage.physical(free.getHealth() * 3 / 5));
        held.doDamage(Damage.physical(held.getHealth() * 3 / 5));
        this.tick(2, 2);

        assertThat(free.appearance().shield().remaining()).isCloseTo(1000 * share * BASE, within(ROUNDING));
        assertThat(held.hasEffect(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void aShieldThatWaitsOutAHoldIsWorthTheAgilityItsBossHasOnceFree() {
        float share = 0.001f;
        DefinedEnemyMob held = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("held")
                .withHealthAndPrice(1000, 1).withAgility(BASE).withPhases(inHalves())
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PhaseBeganTrigger(1),
                        new ApplyEffectAction(new AgilityShieldTemplate(share), new SelfTarget())).waitingOutHolds())));
        this.tick(1, 1);
        held.applyEffect(Effect.dazed(20, DamageSink.none()));
        held.doDamage(Damage.physical(held.getHealth() * 3 / 5));
        this.tick(2, 2);
        boolean whileHeld = held.hasEffect(EffectKind.SHIELD);

        held.clearEffects();
        this.tick(3, 3);

        assertThat(whileHeld).isFalse();
        assertThat(held.appearance().shield().remaining()).isCloseTo(1000 * share * BASE, within(ROUNDING));
    }

    private static Phases inHalves() {
        return Phases.startingIn(BoardMood.calm()).thenAtHealth(HALF, BoardMood.calm());
    }

    private static void crit(DefinedEnemyMob mob) {
        mob.takeHit(new Damage(1, DamageType.PHYSICAL, true), AttackProfile.none());
    }
}
