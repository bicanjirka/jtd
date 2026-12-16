package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.StatCurves;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** What Backlash does to a live mob's heals and shields, and which mobs it is worth casting on. */
class BacklashTest {

    private static final int LONG = 1000;
    private static final float POOL = 1000f;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    /** Hexes {@code mob} with a Backlash whose pool outlasts every restore, crediting what it deals to {@code credited}. */
    private static void backlash(DefinedEnemyMob mob, List<Damage> credited) {
        backlash(mob, Float.MAX_VALUE, credited);
    }

    /** Hexes {@code mob} with a Backlash that turns {@code pool} units, crediting what it deals to {@code credited}. */
    private static void backlash(DefinedEnemyMob mob, float pool, List<Damage> credited) {
        mob.applyEffect(Effect.backlash(LONG, pool, damage -> {
            credited.add(damage);
            mob.doDamage(damage);
        }));
    }

    @Test
    void aBacklashedEnemysOwnRegenerationIsDealtToItAsMagicCreditedToTheHex() {
        float pointsPerSecond = 20f;
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("mending")
                .withTraits(List.of(new RegenerationTrait(pointsPerSecond))));
        enemy.doDamage(Damage.physical(enemy.getHealth() / 2));
        List<Damage> credited = new ArrayList<>();
        backlash(enemy, credited);
        int wounded = enemy.getHealth();

        enemy.doTick(1);

        assertThat(credited).containsExactly(Damage.magic(Math.round(DamageUnits.ofPoints(pointsPerSecond) / TickRate.TICKS_PER_SECOND)));
        assertThat(enemy.getHealth()).isLessThan(wounded);
    }

    @Test
    void aShieldOnABacklashedEnemyIsOneHitOfItsPointsAndNeverGoesOn() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 4);
        List<Damage> credited = new ArrayList<>();
        backlash(enemy, credited);

        enemy.applyEffect(Effect.shield(1500f, 100, DamageSink.none()));

        assertThat(credited).containsExactly(Damage.magic(1500));
        assertThat(enemy.hasEffect(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void aBossIsStruckLikeAnyEnemyForAllItsPoolTurns() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss")
                .withTraits(List.of(new RegenerationTrait(20f))), Rank.BOSS);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        List<Damage> credited = new ArrayList<>();
        backlash(boss, credited);
        int wounded = boss.getHealth();

        boss.applyEffect(Effect.shield(1500f, 100, DamageSink.none()));
        boss.doTick(1);

        assertThat(credited).first().isEqualTo(Damage.magic(1500));
        assertThat(credited).hasSize(2);
        assertThat(boss.getHealth()).isLessThan(wounded);
    }

    @Test
    void aPoolIsSpentAcrossRestoresAndTheHexEndsOnceNothingIsLeftOfIt() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 4);
        List<Damage> credited = new ArrayList<>();
        backlash(enemy, POOL, credited);

        enemy.applyEffect(Effect.shield(POOL / 2, 100, DamageSink.none()));
        boolean hexedAfterTheFirst = enemy.hasEffect(EffectKind.BACKLASH);
        enemy.applyEffect(Effect.shield(POOL / 2, 100, DamageSink.none()));

        assertThat(credited).containsExactly(Damage.magic(Math.round(POOL / 2)), Damage.magic(Math.round(POOL / 2)));
        assertThat(hexedAfterTheFirst).isTrue();
        assertThat(enemy.hasEffect(EffectKind.BACKLASH)).isFalse();
        assertThat(enemy.hasEffect(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void aShieldLargerThanWhatThePoolHasLeftStrikesForThatAndGoesOnThinnerByIt() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 4);
        List<Damage> credited = new ArrayList<>();
        backlash(enemy, POOL, credited);

        enemy.applyEffect(Effect.shield(POOL * 3, 100, DamageSink.none()));

        assertThat(credited).containsExactly(Damage.magic(Math.round(POOL)));
        assertThat(enemy.activeEffect(EffectKind.SHIELD).map(Effect::shieldRemaining).orElseThrow()).isCloseTo(POOL * 2, within(1f));
        assertThat(enemy.hasEffect(EffectKind.BACKLASH)).isFalse();
    }

    @Test
    void aHealLargerThanWhatThePoolHasLeftStrikesForThatAndGoesOnShorterInProportion() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 4);
        List<Damage> credited = new ArrayList<>();
        int perTick = 20;
        int ticks = 100;
        float worth = StatCurves.restoreFactor(0f);
        float pool = perTick * ticks * worth / 4;
        backlash(enemy, pool, credited);

        enemy.applyEffect(Effect.heal(perTick, ticks, DamageSink.none()));

        assertThat(credited).containsExactly(Damage.magic((int) pool));
        assertThat(enemy.activeEffect(EffectKind.HEAL).map(Effect::remainingTicks)).hasValue(ticks * 3 / 4);
    }

    @Test
    void aHealThatLandedPastASpentPoolStrikesForWhatItHasLeftWhenBacklashLandsAgain() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 4);
        enemy.doDamage(Damage.physical(enemy.getHealth() / 2));
        List<Damage> credited = new ArrayList<>();
        int perTick = 20;
        int ticks = 100;
        float worth = StatCurves.restoreFactor(0f);
        backlash(enemy, perTick * ticks * worth / 4, credited);
        enemy.applyEffect(Effect.heal(perTick, ticks, DamageSink.none()));
        credited.clear();

        backlash(enemy, credited);

        assertThat(credited).containsExactly(Damage.magic(Math.round(perTick * ticks * worth * 3 / 4)));
        assertThat(enemy.hasEffect(EffectKind.HEAL)).isFalse();
    }

    @Test
    void regenerationPastWhatThePoolHasLeftHealsAgainOnceItIsSpent() {
        float pointsPerSecond = 20f;
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("mending")
                .withTraits(List.of(new RegenerationTrait(pointsPerSecond))));
        enemy.doDamage(Damage.physical(enemy.getHealth() / 2));
        List<Damage> credited = new ArrayList<>();
        float perTick = DamageUnits.ofPoints(pointsPerSecond) / TickRate.TICKS_PER_SECOND;
        backlash(enemy, perTick * 2, credited);
        int wounded = enemy.getHealth();

        for (int tick = 1; tick <= 3; tick++) {
            enemy.doTick(tick);
        }

        assertThat(credited).containsExactly(Damage.magic(Math.round(perTick)), Damage.magic(Math.round(perTick)));
        assertThat(enemy.hasEffect(EffectKind.BACKLASH)).isFalse();
        assertThat(enemy.getHealth()).isEqualTo(wounded - Math.round(perTick));
    }

    @Test
    void tenacityShrinksWhatABacklashTurnsAndLeavesItsTimeAlone() {
        float tenacity = 100f;
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("stubborn")
                .withTenacity(tenacity));
        List<Damage> credited = new ArrayList<>();
        backlash(enemy, POOL, credited);
        int ticksLeft = enemy.activeEffect(EffectKind.BACKLASH).map(Effect::remainingTicks).orElseThrow();

        enemy.applyEffect(Effect.shield(POOL, 100, DamageSink.none()));

        assertThat(ticksLeft).isEqualTo(LONG);
        assertThat(credited).containsExactly(Damage.magic(Math.round(POOL * StatCurves.durationFactor(tenacity))));
    }

    @Test
    void aHealOnABacklashedEnemyIsOneHitOfAllItWouldGiveAndNeverGoesOn() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 4);
        List<Damage> credited = new ArrayList<>();
        backlash(enemy, credited);

        enemy.applyEffect(Effect.heal(30, 50, DamageSink.none()));

        assertThat(credited).containsExactly(Damage.magic(Math.round(30 * 50 * StatCurves.restoreFactor(0f))));
        assertThat(enemy.hasEffect(EffectKind.HEAL)).isFalse();
    }

    @Test
    void aHealRenewedBeforeItRanOutStrikesOnlyWhatTheRenewalAdds() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 4);
        List<Damage> credited = new ArrayList<>();
        backlash(enemy, credited);
        AttackOrigin mender = AttackOrigin.fresh();
        enemy.applyEffect(Effect.heal(30, 50, DamageSink.none()), mender);
        for (int tick = 1; tick <= 20; tick++) {
            enemy.doTick(tick);
        }
        credited.clear();

        enemy.applyEffect(Effect.heal(30, 50, DamageSink.none()), mender);

        assertThat(credited).containsExactly(Damage.magic(Math.round(30 * 20 * StatCurves.restoreFactor(0f))));
    }

    @Test
    void aHealTheEnemyHadWhenBacklashLandedStrikesAtOnceWhatItHadLeft() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 4);
        enemy.doDamage(Damage.physical(enemy.getHealth() / 2));
        enemy.applyEffect(Effect.heal(30, 50, DamageSink.none()));
        List<Damage> credited = new ArrayList<>();

        backlash(enemy, credited);

        assertThat(credited).containsExactly(Damage.magic(Math.round(30 * 50 * StatCurves.restoreFactor(0f))));
        assertThat(enemy.hasEffect(EffectKind.HEAL)).isFalse();
    }

    @Test
    void anEnemyAppliesEffectsOnlyWhenOneOfItsAbilitiesGivesOne() {
        DefinedEnemyMob healer = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("healer")
                .withAbilities(List.of(new Ability(AbilityTerm.MEND, new PeriodicTrigger(20),
                        new ApplyEffectAction(new HealTemplate(1f, 20), new RadiusTarget(2.5f))))));
        DefinedEnemyMob blinder = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("blinder")
                .withAbilities(List.of(new Ability(AbilityTerm.BLINDING_BURST, new OnDeathTrigger(),
                        LeaveZoneAction.blindingField(2f, 0.5f)))));

        assertThat(healer.appliesEffects()).isTrue();
        assertThat(blinder.appliesEffects()).isFalse();
        assertThat(EnemyFixtures.plainMob(this.world, 100, 4).appliesEffects()).isFalse();
    }

    @Test
    void anEnemyRegeneratesOnlyWhenATickWouldBringItHealth() {
        DefinedEnemyMob regenerating = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("regenerating")
                .withTraits(List.of(new RegenerationTrait(20f))));
        DefinedEnemyMob crumbling = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("crumbling")
                .withTraits(List.of(new CrumbleTrait(20f))));
        DefinedEnemyMob spiritless = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("spiritless")
                .withTraits(List.of(new RegenerationTrait(20f)))
                .withSpirit(-100f));

        assertThat(regenerating.regenerates()).isTrue();
        assertThat(crumbling.regenerates()).isFalse();
        assertThat(spiritless.regenerates()).isFalse();
        assertThat(EnemyFixtures.plainMob(this.world, 100, 4).regenerates()).isFalse();
    }
}
