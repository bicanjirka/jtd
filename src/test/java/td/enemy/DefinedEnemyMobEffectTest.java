package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.PoolBurner;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.stat.StatBreakdown;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermText;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class DefinedEnemyMobEffectTest {

    private int clock;

    private static GameWorld newContext() {
        return WorldFixtures.newWorldOnBoard(1, 1001, 1001);
    }

    /** A mob of {@code rank} with no speed of its own: it counts as walking whenever nothing stops it. */
    private static DefinedEnemyMob stillMob(Rank rank) {
        return EnemyFixtures.liveMob(newContext(), EnemyDefinition.of("still", "Still", 100, 1, 0f, BodyArchetype.CIRCLE),
                rank);
    }

    private void walk(EnemyMob enemy, int ticks) {
        for (int i = 0; i < ticks; i++) {
            enemy.doTick(++this.clock);
        }
    }

    /** Ticks {@code enemy} until {@code kind} ends and returns how many ticks it lasted. */
    private int ticksUnder(EnemyMob enemy, EffectKind kind) {
        int held = 0;
        while (enemy.activeEffectKinds().contains(kind)) {
            enemy.doTick(++this.clock);
            held++;
        }
        return held;
    }

    private int freezeFor(EnemyMob enemy, int durationTicks) {
        enemy.applyEffect(Effect.freeze(durationTicks, DamageSink.none()));
        return this.ticksUnder(enemy, EffectKind.FREEZE);
    }

    @Test
    void aStatusReportsTheShareOfItsTimeLeft() {
        DefinedEnemyMob enemy = stillMob(Rank.GRUNT);
        enemy.applyEffect(Effect.withered(40, DamageSink.none()));
        float fresh = enemy.appearance().timeLeftShare(EffectKind.WITHERED);

        this.walk(enemy, 10);

        assertThat(fresh).isEqualTo(1f);
        assertThat(enemy.appearance().timeLeftShare(EffectKind.WITHERED)).isEqualTo(0.75f);
    }

    @Test
    void timeFrozenShortensTheNextFreeze() {
        DefinedEnemyMob enemy = stillMob(Rank.GRUNT);
        int oneSecond = Math.round(TickRate.TICKS_PER_SECOND);

        int first = this.freezeFor(enemy, oneSecond);
        int second = this.freezeFor(enemy, oneSecond);

        assertThat(first).isEqualTo(oneSecond);
        assertThat(second).isEqualTo(oneSecond / 2);
    }

    @Test
    void walkingWinsTheTimeFrozenBackAtItsRanksDrain() {
        DefinedEnemyMob enemy = stillMob(Rank.GRUNT);
        int oneSecond = Math.round(TickRate.TICKS_PER_SECOND);
        this.freezeFor(enemy, oneSecond);

        this.walk(enemy, (int) Math.ceil(oneSecond / Rank.GRUNT.freezeDrain()));

        assertThat(this.freezeFor(enemy, oneSecond)).isEqualTo(oneSecond);
    }

    @Test
    void aFreezeReappliedWhileFrozenIsNotRenewed() {
        DefinedEnemyMob enemy = stillMob(Rank.GRUNT);
        enemy.applyEffect(Effect.freeze(20, DamageSink.none()));
        this.walk(enemy, 5);

        enemy.applyEffect(Effect.freeze(20, DamageSink.none()));

        assertThat(this.ticksUnder(enemy, EffectKind.FREEZE)).isEqualTo(15);
    }

    @Test
    void underFreezesEveryTickAnEnemyStaysFrozenNoLongerThanItsRankAllows() {
        int authored = 10;
        for (Rank rank : Rank.values()) {
            DefinedEnemyMob enemy = stillMob(rank);
            int frozen = 0;
            int walked = 0;

            for (int t = 1; t <= 40_000; t++) {
                enemy.applyEffect(Effect.freeze(authored, DamageSink.none()));
                boolean isFrozen = enemy.activeEffectKinds().contains(EffectKind.FREEZE);
                enemy.doTick(t);
                frozen += isFrozen ? 1 : 0;
                walked += isFrozen ? 0 : 1;

                // What the meter holds can't outgrow the point where a freeze would last under a tick.
                assertThat(frozen).isLessThanOrEqualTo(Math.round(
                        rank.freezeDrain() * walked + authored * TickRate.TICKS_PER_SECOND) + authored);
            }

            float cap = rank.freezeDrain() / (1f + rank.freezeDrain());
            assertThat((float) frozen / (frozen + walked)).isLessThan(cap + 0.02f).isGreaterThan(cap / 2f);
        }
    }

    private int dazeFor(EnemyMob enemy, int durationTicks) {
        enemy.applyEffect(Effect.dazed(durationTicks, DamageSink.none()));
        return this.ticksUnder(enemy, EffectKind.DAZED);
    }

    @Test
    void aDazeHasNoLimitOnHowOftenItLands() {
        DefinedEnemyMob enemy = stillMob(Rank.GRUNT);

        List<Integer> durations = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            durations.add(this.dazeFor(enemy, 20));
        }

        assertThat(durations).containsOnly(20);
    }

    @Test
    void aDazeRefreshesKeepingTheLonger() {
        DefinedEnemyMob enemy = stillMob(Rank.GRUNT);
        enemy.applyEffect(Effect.dazed(5, DamageSink.none()));

        int dazed = this.dazeFor(enemy, 20);

        assertThat(dazed).isEqualTo(20);
    }

    @Test
    void aDazeNeitherFillsNorDrainsTheFreezeMeter() {
        DefinedEnemyMob enemy = stillMob(Rank.GRUNT);
        int oneSecond = Math.round(TickRate.TICKS_PER_SECOND);
        this.freezeFor(enemy, oneSecond);

        this.dazeFor(enemy, 4 * oneSecond);

        assertThat(this.freezeFor(enemy, oneSecond)).isEqualTo(oneSecond / 2);
    }

    @Test
    void aDazedEnemyStopsButKeepsItsBurnAndItsChill() {
        EnemyMob enemy = EnemyFixtures.plainMob(newContext(), 100, 3);
        enemy.applyEffect(Effect.burn(Damage.magic(1), DamageSink.none()));
        enemy.applyEffect(Effect.chill(0.3f, 40, DamageSink.none()));

        enemy.applyEffect(Effect.dazed(20, DamageSink.none()));

        assertThat(enemy.activeEffectKinds()).contains(EffectKind.BURN, EffectKind.CHILL, EffectKind.DAZED);
        assertThat(enemy.getSpeed()).isZero();
    }

    @Test
    void eachTowerKeepsItsOwnShareOfADebuffInSharesAndARecastRenewsOnlyItsOwn() {
        EnemyMob enemy = EnemyFixtures.plainMob(newContext(), 50, 3);
        AttackOrigin first = AttackOrigin.fresh();

        enemy.applyEffect(Effect.exposed(100, DamageSink.none()), first);
        enemy.applyEffect(Effect.exposed(100, DamageSink.none()), first);
        enemy.applyEffect(Effect.exposed(100, DamageSink.none()), AttackOrigin.fresh());

        assertThat(enemy.effectStacks(EffectKind.EXPOSED)).isEqualTo(2);
    }

    @Test
    void aSlowReducesTheDistanceCoveredInOneTick() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        float fullSpeed = enemy.getSpeed();

        enemy.applyEffect(Effect.chill(0.5f, 5, DamageSink.none()));
        enemy.doTick(1);

        assertThat(enemy.getX()).isCloseTo(fullSpeed * 0.5f, within(1e-6));
    }

    @Test
    void aFreezeHaltsMovementForExactlyItsDurationInTicks() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);

        enemy.applyEffect(Effect.freeze(2, DamageSink.none()));
        enemy.doTick(1);
        enemy.doTick(2);
        assertThat(enemy.getX()).isEqualTo(0.0);

        enemy.doTick(3); // the freeze has expired by now
        assertThat(enemy.getX()).isGreaterThan(0.0);
    }

    @Test
    void aBurnThatKillsTheEnemyStopsItsMovementInTheSameTick() {
        GameWorld context = newContext();
        context.enemies().setCount(1);
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        EnemyMob enemy = EnemyFixtures.plainMob(context, 1, 3); // 100 health

        enemy.applyEffect(Effect.burn(Damage.magic(100_000), enemy::doDamage));
        enemy.doTick(1);

        assertThat(enemy.isDead()).isTrue();
        assertThat(enemy.getX()).isEqualTo(0.0);
    }

    @Test
    void aBurnEffectDealsItsFirstPulseThroughItsBoundSinkOnItsFirstTick() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        EnemyMob enemy = EnemyFixtures.plainMob(context, 100, 3); // 10000 health

        enemy.applyEffect(Effect.burn(Damage.magic(2000), enemy::doDamage));
        enemy.doTick(1);

        // A pool burns at a rate that would empty it in its burn time, as its root falls evenly.
        int firstTick = Math.round(2 * 2000 / PoolBurner.burnTicksOf(2000));
        assertThat(enemy.getHealth()).isEqualTo(10_000 - firstTick);
    }

    @Test
    void aHealEffectRestoresHealthEveryTickUntilItExpires() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        EnemyMob enemy = EnemyFixtures.plainMob(context, 100, 3); // 10000 health
        enemy.doDamage(Damage.physical(4000)); // down to 6000

        enemy.applyEffect(Effect.heal(1000, 2, DamageSink.none()));
        enemy.doTick(1);

        assertThat(enemy.getHealth()).isEqualTo(7000);
    }

    @Test
    void aHealTooSmallForOneUnitPerTickStillAddsUpAtReducedSpirit() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        EnemyMob enemy = EnemyFixtures.liveMob(context,
                EnemyDefinition.of("dull", "Dull", 100_000, 5, 0f, BodyArchetype.CIRCLE).withSpirit(-50f));
        enemy.doDamage(Damage.physical(4000));
        int damaged = enemy.getHealth();

        enemy.applyEffect(Effect.heal(1, 10, DamageSink.none()));
        for (int t = 1; t <= 10; t++) {
            enemy.doTick(t);
        }

        assertThat(enemy.getHealth() - damaged).isEqualTo(5);
    }

    @Test
    void spiritScalesWhatEveryRegenerationTickRestoresATraitsIncluded() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        float pointsPerSecond = 20f;
        EnemyMob enemy = EnemyFixtures.liveMob(context, EnemyDefinition.of("mending", "Mending", 100_000, 5, 0f,
                BodyArchetype.CIRCLE).withSpirit(50f).withTraits(List.of(new RegenerationTrait(pointsPerSecond))));
        enemy.doDamage(Damage.physical(40_000));
        int damaged = enemy.getHealth();

        enemy.doTick(1);

        assertThat(enemy.getHealth() - damaged)
                .isEqualTo(Math.round(DamageUnits.ofPoints(pointsPerSecond) * 1.5f / TickRate.TICKS_PER_SECOND));
    }

    @Test
    void aWitherHoldsBackTheRegenerationATraitGivesUntilItEnds() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        EnemyMob enemy = EnemyFixtures.liveMob(context, EnemyDefinition.of("mending", "Mending", 100_000, 5, 0f,
                BodyArchetype.CIRCLE).withTraits(List.of(new RegenerationTrait(20f))));
        enemy.doDamage(Damage.physical(40_000));
        enemy.applyEffect(Effect.withered(10, DamageSink.none()));
        int damaged = enemy.getHealth();

        this.walk(enemy, 5);
        int withered = enemy.getHealth();
        this.walk(enemy, 10);

        assertThat(withered).isEqualTo(damaged);
        assertThat(enemy.getHealth()).isGreaterThan(damaged);
    }

    @Test
    void theRegenerationBreakdownEndsAtWhatATickRestoresWithSpiritAsItsOwnLine() {
        GameWorld context = newContext();
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(context, EnemyFixtures.simpleDefinition("blessed").withSpirit(60f));
        enemy.applyEffect(Effect.heal(100, 40, DamageSink.none()));

        StatBreakdown breakdown = enemy.inspect().breakdowns().get(EnemyStat.REGENERATION);

        assertThat(breakdown.together()).isEqualTo(100f);
        assertThat(breakdown.scaled()).extracting(part -> part.modifier().multiply()).containsExactly(1.6f);
        assertThat(breakdown.current()).isCloseTo(160f, within(1e-3f));
    }

    @Test
    void aHealEffectNeverRestoresHealthAboveTheMobsMax() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        EnemyMob enemy = EnemyFixtures.plainMob(context, 100, 3); // 10000 health
        enemy.doDamage(Damage.physical(500)); // down to 9500

        enemy.applyEffect(Effect.heal(1000, 2, DamageSink.none()));
        enemy.doTick(1);

        assertThat(enemy.getHealth()).isEqualTo(10000);
    }

    @Test
    void aHealEffectNeverAppliesToAMobAlreadyKilledThisTick() {
        GameWorld context = newContext();
        context.enemies().setCount(1);
        context.setPath(LevelFixtures.straightPath(1, 0, 100));
        EnemyMob enemy = EnemyFixtures.plainMob(context, 1, 3); // 100 health

        enemy.applyEffect(Effect.heal(1000, 5, DamageSink.none()));
        enemy.doDamage(Damage.physical(100)); // kills it before this tick's doTick runs
        enemy.doTick(1);

        assertThat(enemy.isDead()).isTrue();
        assertThat(enemy.getHealth()).isZero();
    }

    @Test
    void anEnemyHiddenOfItselfOrByACloakStillHidesWhileRevealedAndAPlainOneNeverHides() {
        GameWorld context = newContext();
        EnemyMob stealthy = EnemyFixtures.liveMob(context, EnemyFixtures.simpleDefinition("stealthy")
                .withBase(EnemyStat.STEALTH, 1f));
        EnemyMob cloaked = EnemyFixtures.plainMob(context, 100, 3);
        EnemyMob plain = EnemyFixtures.plainMob(context, 100, 3);
        cloaked.applyEffect(Effect.invisible(100, DamageSink.none()));

        for (EnemyMob enemy : List.of(stealthy, cloaked, plain)) {
            enemy.applyEffect(Effect.revealed(100, DamageSink.none()));
        }

        assertThat(List.of(stealthy, cloaked, plain)).noneMatch(EnemyMob::isHidden);
        assertThat(stealthy.hides()).isTrue();
        assertThat(cloaked.hides()).isTrue();
        assertThat(plain.hides()).isFalse();
    }

    @Test
    void aRevealedEnemyStaysInSightOfACloakCastOnIt() {
        GameWorld context = newContext();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 100000, 3);
        enemy.applyEffect(Effect.invisible(100, DamageSink.none()));
        enemy.applyEffect(Effect.revealed(100, DamageSink.none()));

        enemy.applyEffect(Effect.invisible(100, DamageSink.none()));

        assertThat(enemy.canBeTargeted()).isTrue();
        assertThat(enemy.activeEffectKinds()).contains(EffectKind.REVEALED);
    }

    @Test
    void anInvisibleEnemyIsHiddenFromAimedTowersButStillCaughtByAreaDamage() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(newContext(), 100, 3);

        enemy.applyEffect(Effect.invisible(100, DamageSink.none()));

        assertThat(enemy.canBeTargeted()).isFalse();
        assertThat(enemy.isHidden()).isTrue();
        assertThat(enemy.validTarget()).isTrue();
    }

    @Test
    void aShieldedImmunityKeepsItsKindsOutOnlyWhileAShieldHolds() {
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(newContext(), EnemyFixtures.simpleDefinition("warded")
                .withTraits(List.of(new ShieldedImmunityTrait(TraitTerm.UNSTOPPABLE, Set.of(EffectKind.CHILL)))));
        enemy.applyEffect(Effect.shield(DamageUnits.ofPoints(50f), 10, DamageSink.none()));

        enemy.applyEffect(Effect.chill(0.5f, 100, DamageSink.none()));
        enemy.applyEffect(Effect.anchored(100, DamageSink.none()));
        boolean chilledWhileShielded = enemy.activeEffectKinds().contains(EffectKind.CHILL);
        this.ticksUnder(enemy, EffectKind.SHIELD);
        enemy.applyEffect(Effect.chill(0.5f, 100, DamageSink.none()));

        assertThat(chilledWhileShielded).isFalse();
        assertThat(enemy.activeEffectKinds()).contains(EffectKind.CHILL, EffectKind.ANCHORED);
    }

    /** Stands in for a reveal: sets stealth to zero, which beats invisibility's one. */
    private record RevealTrait() implements Trait {
        @Override
        public StatModifiers<EnemyStat> modifiers(TraitContext context) {
            return StatModifiers.of(EnemyStat.STEALTH, StatModifier.setTo(0f));
        }

        @Override
        public TraitEntry entry() {
            return TraitEntry.of(TraitTerm.ADRENALINE, TermText.of("reveals it"));
        }
    }

    @Test
    void aTraitThatRevealsBeatsAnInvisibilityThatKeepsRunning() {
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(newContext(),
                EnemyFixtures.simpleDefinition("revealed").withTraits(List.of(new RevealTrait())));

        enemy.applyEffect(Effect.invisible(100, DamageSink.none()));

        assertThat(enemy.activeEffectKinds()).contains(EffectKind.INVISIBLE);
        assertThat(enemy.isHidden()).isFalse();
        assertThat(enemy.canBeTargeted()).isTrue();
    }
}
