package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.InvisibleTemplate;
import td.effect.ShieldTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Abilities that wind up before they take effect: when they are released, how their caster stands, what breaks them. */
class CastingTest {

    private static final int PERIOD = 5;
    private static final int WIND_UP = 10;
    /** A cast starts the tick its trigger holds and counts that tick as its first. */
    private static final int RELEASE_TICK = PERIOD + WIND_UP - 1;
    private static final int LONG = 1000;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private static Ability shielding(AbilityTrigger trigger, CastTime cast) {
        return new Ability(AbilityTerm.GUARD, trigger, new ApplyEffectAction(new ShieldTemplate(10f, LONG), new SelfTarget()))
                .withCast(cast);
    }

    private DefinedEnemyMob caster(Ability... abilities) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caster").withAbilities(List.of(abilities)));
    }

    private DefinedEnemyMob periodicShielder(CastTime cast) {
        return this.caster(shielding(new PeriodicTrigger(PERIOD), cast));
    }

    private static boolean shielded(DefinedEnemyMob mob) {
        return mob.hasEffect(EffectKind.SHIELD);
    }

    @Test
    void aCastTakesEffectOnlyOnceItIsWoundUp() {
        DefinedEnemyMob mob = this.periodicShielder(CastTime.walking(WIND_UP));

        EnemyFixtures.tickEnemies(this.world, 1, RELEASE_TICK - 1);
        boolean shieldedEarly = shielded(mob);
        mob.doTick(RELEASE_TICK);

        assertThat(shieldedEarly).isFalse();
        assertThat(shielded(mob)).isTrue();
        assertThat(mob.moments().casting().endedWithin(RELEASE_TICK, RELEASE_TICK)).map(CastEnd::outcome).contains(CastOutcome.RELEASED);
    }

    private static CastState onlyCast(DefinedEnemyMob mob) {
        return mob.inspect().casts().getFirst();
    }

    @Test
    void anInspectedCastSaysHowLongUntilItIsDueAndThenHowFarItIsWoundUp() {
        DefinedEnemyMob mob = this.periodicShielder(CastTime.walking(WIND_UP));

        EnemyFixtures.tickEnemies(this.world, 1, 2);
        CastState due = onlyCast(mob);
        EnemyFixtures.tickEnemies(this.world, 3, PERIOD + 2);
        CastState casting = onlyCast(mob);

        assertThat(due.stage()).isEqualTo(CastState.Stage.IDLE);
        assertThat(due.nextTicks()).hasValue(PERIOD - 2);
        assertThat(casting.stage()).isEqualTo(CastState.Stage.CASTING);
        assertThat(casting.woundTicks()).isEqualTo(3f);
    }

    @Test
    void anInspectedCastNamesOnlyTheBreakersItsCasterCanTake() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caster")
                .withTraits(List.of(new ImmunityTrait(EffectKind.SILENCED)))
                .withAbilities(List.of(shielding(new PeriodicTrigger(PERIOD), CastTime.walking(WIND_UP)))));

        assertThat(onlyCast(mob).brokenBy()).containsExactlyInAnyOrder(EffectKind.FREEZE, EffectKind.DAZED);
    }

    @Test
    void aCastThatComesOnceNeverTellsItsMomentAndIsSpentOnceReleased() {
        DefinedEnemyMob mob = this.caster(shielding(OnceTrigger.within(PERIOD, PERIOD), CastTime.walking(WIND_UP)));

        CastState before = onlyCast(mob);
        EnemyFixtures.tickEnemies(this.world, 1, RELEASE_TICK + PERIOD);

        assertThat(before.nextTicks()).isEmpty();
        assertThat(onlyCast(mob).stage()).isEqualTo(CastState.Stage.SPENT);
    }

    @Test
    void aFocusedCasterStandsStillUntilItsCastIsReleased() {
        DefinedEnemyMob mob = this.periodicShielder(CastTime.focused(WIND_UP));
        EnemyFixtures.tickEnemies(this.world, 1, PERIOD);
        double whereItStopped = mob.getX();

        EnemyFixtures.tickEnemies(this.world, PERIOD + 1, RELEASE_TICK);
        double atRelease = mob.getX();
        mob.doTick(RELEASE_TICK + 1);

        assertThat(atRelease).isEqualTo(whereItStopped);
        assertThat(mob.getX()).isGreaterThan(atRelease);
    }

    @Test
    void aCastWindingUpAsItsCasterLeavesTheAbilitysPhasesNeverLands() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caster")
                .withAbilities(List.of(shielding(new PeriodicTrigger(PERIOD), CastTime.focused(WIND_UP)).inPhases(PhaseSpan.between(0, 0))))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())));
        EnemyFixtures.tickEnemies(this.world, 1, PERIOD + 2);

        mob.doDamage(Damage.physical(mob.getHealth() * 3 / 4));
        EnemyFixtures.tickEnemies(this.world, PERIOD + 3, RELEASE_TICK + PERIOD);

        assertThat(mob.moments().casting().windUp()).isEmpty();
        assertThat(shielded(mob)).isFalse();
    }

    @Test
    void aCasterThatNeedsNoFocusKeepsWalking() {
        DefinedEnemyMob mob = this.periodicShielder(CastTime.walking(WIND_UP));
        EnemyFixtures.tickEnemies(this.world, 1, PERIOD);
        double whereItStarted = mob.getX();

        EnemyFixtures.tickEnemies(this.world, PERIOD + 1, RELEASE_TICK - 1);

        assertThat(mob.getX()).isGreaterThan(whereItStarted);
    }

    @Test
    void aSilenceDuringTheWindUpLosesAPeriodicCastAndItWaitsAFullIntervalAgain() {
        DefinedEnemyMob mob = this.periodicShielder(CastTime.walking(WIND_UP));
        EnemyFixtures.tickEnemies(this.world, 1, PERIOD + 2);

        mob.applyEffect(Effect.silenced(LONG, DamageSink.none()));
        mob.doTick(PERIOD + 3);
        mob.clearEffects();
        EnemyFixtures.tickEnemies(this.world, PERIOD + 4, 2 * PERIOD + 2);

        assertThat(mob.moments().casting().endedWithin(2 * PERIOD + 2, 2 * PERIOD + 2)).map(CastEnd::outcome).contains(CastOutcome.BROKEN);
        assertThat(mob.moments().casting().windUp()).isEmpty();
        assertThat(shielded(mob)).isFalse();
    }

    @Test
    void aFreezeBreaksAOneTimeCastWhichStartsOverOnceTheCasterIsFree() {
        DefinedEnemyMob mob = this.caster(shielding(new HealthThresholdTrigger(0.5f), CastTime.focused(WIND_UP)));
        mob.doDamage(Damage.physical(mob.getHealth() * 3 / 4));
        EnemyFixtures.tickEnemies(this.world, 1, 3);

        mob.applyEffect(Effect.freeze(LONG, DamageSink.none()));
        mob.doTick(4);
        boolean brokenWhileFrozen = mob.moments().casting().windUp().isEmpty();
        mob.clearEffects();
        EnemyFixtures.tickEnemies(this.world, 5, 4 + WIND_UP);

        assertThat(brokenWhileFrozen).isTrue();
        assertThat(shielded(mob)).isTrue();
    }

    @Test
    void anInterruptingHitBreaksTheCastWhereAnOrdinaryHitDoesNot() {
        DefinedEnemyMob mob = this.periodicShielder(CastTime.walking(WIND_UP));
        EnemyFixtures.tickEnemies(this.world, 1, PERIOD + 1);

        mob.takeHit(Damage.physical(1), AttackProfile.none());
        mob.doTick(PERIOD + 2);
        boolean castingAfterOrdinaryHit = mob.moments().casting().windUp().isPresent();
        mob.takeHit(Damage.physical(1), AttackProfile.none().interrupting());
        mob.doTick(PERIOD + 3);

        assertThat(castingAfterOrdinaryHit).isTrue();
        assertThat(mob.moments().casting().windUp()).isEmpty();
        assertThat(mob.moments().casting().endedWithin(PERIOD + 3, PERIOD + 3)).map(CastEnd::outcome).contains(CastOutcome.BROKEN);
    }

    @Test
    void aCastWhoseTriggerHeldMidCastWaitsForTheRunningOneToBeReleased() {
        Ability vanishing = new Ability(AbilityTerm.PHASE, new PeriodicTrigger(PERIOD),
                new ApplyEffectAction(new InvisibleTemplate(LONG), new SelfTarget())).withCast(CastTime.walking(WIND_UP));
        DefinedEnemyMob mob = this.caster(shielding(new PeriodicTrigger(PERIOD), CastTime.walking(WIND_UP)), vanishing);

        EnemyFixtures.tickEnemies(this.world, 1, RELEASE_TICK);
        boolean vanishedWithTheShield = mob.hasEffect(EffectKind.INVISIBLE);
        EnemyFixtures.tickEnemies(this.world, RELEASE_TICK + 1, RELEASE_TICK + WIND_UP);

        assertThat(shielded(mob)).isTrue();
        assertThat(vanishedWithTheShield).isFalse();
        assertThat(mob.hasEffect(EffectKind.INVISIBLE)).isTrue();
    }

    @Test
    void aDragStretchesTheWindUpByItsShare() {
        DefinedEnemyMob mob = this.periodicShielder(CastTime.walking(WIND_UP));
        mob.applyEffect(Effect.dragged(0.5f, LONG, DamageSink.none()));

        EnemyFixtures.tickEnemies(this.world, 1, PERIOD + 2 * WIND_UP - 2);
        boolean shieldedEarly = shielded(mob);
        mob.doTick(PERIOD + 2 * WIND_UP - 1);

        assertThat(shieldedEarly).isFalse();
        assertThat(shielded(mob)).isTrue();
    }

    @Test
    void aChillSlowsTheWalkButLeavesTheWindUpAlone() {
        DefinedEnemyMob mob = this.periodicShielder(CastTime.walking(WIND_UP));
        mob.applyEffect(Effect.chill(0.5f, LONG, DamageSink.none()));

        EnemyFixtures.tickEnemies(this.world, 1, RELEASE_TICK);

        assertThat(shielded(mob)).isTrue();
    }

    @Test
    void hasteHalvesTheWindUp() {
        DefinedEnemyMob mob = this.periodicShielder(CastTime.walking(WIND_UP));
        mob.applyEffect(Effect.hastened(LONG, DamageSink.none()));

        EnemyFixtures.tickEnemies(this.world, 1, PERIOD + WIND_UP / 2 - 1);

        assertThat(shielded(mob)).isTrue();
    }

    @Test
    void aCasterThatDiesMidCastReleasesNothing() {
        DefinedEnemyMob healer = this.caster(new Ability(AbilityTerm.MEND, new PeriodicTrigger(PERIOD),
                new ApplyEffectAction(new HealTemplate(1f, 20), new RadiusTarget(2.5f))).withCast(CastTime.walking(WIND_UP)));
        DefinedEnemyMob ally = EnemyFixtures.plainMob(this.world, 100, 4);
        ally.doDamage(Damage.physical(50));
        int woundedHealth = ally.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, PERIOD + 1);

        healer.doDamage(Damage.physical(1_000_000_000));
        EnemyFixtures.tickEnemies(this.world, PERIOD + 2, RELEASE_TICK + 1);

        assertThat(ally.getHealth()).isEqualTo(woundedHealth);
    }

    @Test
    void anAbilityThatAnswersAnEventCannotWindUp() {
        Ability onDeath = new Ability(AbilityTerm.LAST_RITES, new OnDeathTrigger(),
                new ApplyEffectAction(new HealTemplate(1f, 20), new RadiusTarget(2.5f)));

        assertThatThrownBy(() -> onDeath.withCast(CastTime.walking(WIND_UP))).isInstanceOf(IllegalArgumentException.class);
    }
}
