package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Enemies that freeze towers: which towers, when, and what stops it. */
class FreezingTowersTest {

    private static final int PERIOD = 10;
    private static final int WIND_UP = 5;
    /** A cast starts the tick its trigger holds and counts that tick as its first. */
    private static final int RELEASED = PERIOD + WIND_UP - 1;
    private static final int FROZEN = 20;
    private static final float HALF = 0.5f;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final AttackOrigin worst = AttackOrigin.fresh();
    private final AttackOrigin second = AttackOrigin.fresh();
    private final AttackOrigin third = AttackOrigin.fresh();

    private DefinedEnemyMob boss(Ability ability) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss").withAbilities(List.of(ability))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(HALF, BoardMood.calm())));
    }

    private DefinedEnemyMob breather() {
        return this.boss(new Ability(AbilityTerm.GUARD, new PeriodicTrigger(PERIOD), new FreezeAttackersAction(FROZEN))
                .withCast(CastTime.focused(WIND_UP)));
    }

    private static void hit(DefinedEnemyMob boss, AttackOrigin tower, int points) {
        boss.takeHit(Damage.physical(points), AttackProfile.none().withOrigin(tower));
    }

    /** All three hurt it, the third least. */
    private void hurtByAll(DefinedEnemyMob boss) {
        hit(boss, this.third, 1);
        hit(boss, this.second, 2);
        hit(boss, this.worst, 3);
    }

    private List<AttackOrigin> frozenAt(int tick) {
        return Stream.of(this.worst, this.second, this.third)
                .filter(tower -> this.world.towerFreezes().isFrozen(tower, 900, 900, tick)).toList();
    }

    @Test
    void aBreathFreezesTheTowerThatHurtItMostOnceItIsWoundUp() {
        DefinedEnemyMob boss = this.breather();
        this.hurtByAll(boss);

        EnemyFixtures.tickEnemies(this.world, 1, RELEASED);

        assertThat(this.frozenAt(RELEASED - 1)).isEmpty();
        assertThat(this.frozenAt(RELEASED)).containsExactly(this.worst);
        assertThat(this.frozenAt(RELEASED + FROZEN)).isEmpty();
    }

    @Test
    void aBreathFreezesOneTowerMoreForEachPhaseBegun() {
        DefinedEnemyMob boss = this.breather();
        hit(boss, this.worst, boss.getHealth() / 2);
        hit(boss, this.third, 1);
        hit(boss, this.second, 2);

        EnemyFixtures.tickEnemies(this.world, 1, RELEASED);

        assertThat(this.frozenAt(RELEASED)).containsExactly(this.worst, this.second);
    }

    @Test
    void eachBreathCountsOnlyWhatHurtItSinceTheLast() {
        DefinedEnemyMob boss = this.breather();
        this.hurtByAll(boss);
        EnemyFixtures.tickEnemies(this.world, 1, RELEASED);

        hit(boss, this.third, 1);
        EnemyFixtures.tickEnemies(this.world, RELEASED + 1, RELEASED + FROZEN);

        assertThat(this.frozenAt(RELEASED + FROZEN)).containsExactly(this.third);
    }

    @Test
    void aBreathFreezesNoTowerWhileNoneHurtsIt() {
        this.breather();

        EnemyFixtures.tickEnemies(this.world, 1, RELEASED);

        assertThat(this.frozenAt(RELEASED)).isEmpty();
    }

    @Test
    void aBreathPicksItsTowersAsItStartsToWindUp() {
        DefinedEnemyMob boss = this.breather();
        hit(boss, this.second, 1);
        EnemyFixtures.tickEnemies(this.world, 1, PERIOD);

        hit(boss, this.worst, 10);
        EnemyFixtures.tickEnemies(this.world, PERIOD + 1, RELEASED);

        assertThat(this.frozenAt(RELEASED)).containsExactly(this.second);
    }

    @Test
    void aBrokenBreathFreezesNothingAndTheNextStillCountsWhatHurtItBefore() {
        DefinedEnemyMob boss = this.breather();
        this.hurtByAll(boss);
        EnemyFixtures.tickEnemies(this.world, 1, PERIOD + 1);

        boss.applyEffect(Effect.dazed(2, DamageSink.none()));
        EnemyFixtures.tickEnemies(this.world, PERIOD + 2, RELEASED);
        List<AttackOrigin> afterTheBrokenOne = this.frozenAt(RELEASED);
        EnemyFixtures.tickEnemies(this.world, RELEASED + 1, 2 * RELEASED + WIND_UP);

        assertThat(afterTheBrokenOne).isEmpty();
        assertThat(this.world.towerFreezes().lastOn(this.worst, 900, 900)).isPresent();
    }

    @Test
    void aBreathThatWaitsOutAHoldIsWoundUpAnewOnceItsCasterIsFree() {
        DefinedEnemyMob boss = this.boss(new Ability(AbilityTerm.GUARD, new PeriodicTrigger(PERIOD),
                new FreezeAttackersAction(FROZEN)).withCast(CastTime.focused(WIND_UP)).waitingOutHolds());
        this.hurtByAll(boss);
        EnemyFixtures.tickEnemies(this.world, 1, PERIOD + 1);
        boss.applyEffect(Effect.dazed(100, DamageSink.none()));
        EnemyFixtures.tickEnemies(this.world, PERIOD + 2, PERIOD + 4);

        boss.clearEffects();
        int released = PERIOD + 4 + WIND_UP;
        EnemyFixtures.tickEnemies(this.world, PERIOD + 5, released);

        assertThat(this.frozenAt(released - 1)).isEmpty();
        assertThat(this.frozenAt(released)).containsExactly(this.worst);
    }

    @Test
    void aCutTakesOneTowerForEachShareOfAgilityUpToItsMost() {
        assertThat(this.cutAt(99f)).isEmpty();
        assertThat(this.cutAt(250f)).containsExactly(this.worst, this.second);
        assertThat(this.cutAt(1000f)).containsExactly(this.worst, this.second);
    }

    /** Which towers are cut as a boss of {@code agility}, hurt by all, begins its phase: one for each 100, at most two. */
    private List<AttackOrigin> cutAt(float agility) {
        this.world.towerFreezes().clear();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss").withAgility(agility)
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PhaseBeganTrigger(1),
                        new CutAttackersAction(100f, 2, FROZEN))))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(HALF, BoardMood.calm())));
        boss.doTick(1);
        this.hurtByAll(boss);

        boss.doDamage(Damage.physical(boss.getHealth() * 3 / 5));
        boss.doTick(2);
        return this.frozenAt(2);
    }

    @Test
    void aBlackoutItsPhasesLiftByTheShareEndsWithItsDeathThoughItIsSilenced() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(1000, 1)
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, PhaseBeganTrigger.each(), new BlackoutAction(2))))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(HALF, BoardMood.calm())));
        boss.applyEffect(Effect.silenced(100, DamageSink.none()));
        boss.doTick(1);
        int entered = this.darkAt(1);

        boss.doDamage(Damage.physical(boss.getHealth() * 3 / 4));
        boss.doTick(2);
        int halfway = this.darkAt(2);
        boss.doDamage(Damage.physical(boss.getHealth()));
        boss.doTick(3);

        assertThat(List.of(entered, halfway, this.darkAt(3))).containsExactly(2, 1, 0);
    }

    @Test
    void aBlackoutEndsWithABossThatLeaks() {
        DefinedEnemyMob boss = this.boss(new Ability(AbilityTerm.GUARD, PhaseBeganTrigger.each(), new BlackoutAction(2)));
        boss.doTick(1);
        int entered = this.darkAt(1);

        boss.jumpToDistance(100_000);
        boss.doTick(2);

        assertThat(entered).isEqualTo(2);
        assertThat(boss.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(this.darkAt(2)).isZero();
    }

    @Test
    void aBlackoutEndsWithABossThatIsTakenOffTheBoard() {
        DefinedEnemyMob boss = this.boss(new Ability(AbilityTerm.GUARD, PhaseBeganTrigger.each(), new BlackoutAction(2)));
        boss.doTick(1);
        int entered = this.darkAt(1);

        this.world.enemies().remove(boss);
        EnemyFixtures.tickEnemies(this.world, 2, 2);

        assertThat(entered).isEqualTo(2);
        assertThat(this.darkAt(2)).isZero();
    }

    /** How many of two lamps are dark as their turns at {@code tick} begin. */
    private int darkAt(int tick) {
        return (int) Stream.of(this.worst, this.second)
                .filter(lamp -> this.world.towerFreezes().blackouts().isDark(lamp, 900, 900, tick)).count();
    }

    @Test
    void aBlizzardAPhaseBringsFreezesTheTowersNearThoughItsBossIsHeld() {
        DefinedEnemyMob boss = this.boss(new Ability(AbilityTerm.GUARD, new PhaseBeganTrigger(1),
                new FreezeNearAction(2f, FROZEN)));
        boss.doTick(1);
        boss.applyEffect(Effect.silenced(100, DamageSink.none()));
        boss.applyEffect(Effect.dazed(100, DamageSink.none()));
        double twoCells = 2 * this.world.getBoard().scale();

        boss.doDamage(Damage.physical(boss.getHealth() * 3 / 4));
        boss.doTick(2);

        assertThat(this.world.towerFreezes().isFrozen(this.worst, boss.getX() + twoCells, boss.getY(), 2)).isTrue();
        assertThat(this.world.towerFreezes().isFrozen(this.worst, boss.getX() + twoCells + 1, boss.getY(), 2)).isFalse();
    }
}
