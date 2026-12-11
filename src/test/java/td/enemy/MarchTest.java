package td.enemy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.effect.DazeTemplate;
import td.effect.EffectKind;
import td.effect.SprintTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MarchTest {

    private static final int EVERY = 5;
    private static final int OF_EACH = 2;
    private static final int MOST = 3;
    private static final float ARMOR = 100f;
    private static final float PER_FALLEN = 40f;
    private static final int LETHAL = 1_000_000;

    private GameWorld world;
    private int time;

    @BeforeEach
    void aLaneThatPilgrimsMayWalk() {
        this.world = WorldFixtures.newWorldOnStraightPath();
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("pilgrim"));
        this.world.economy().startEconomy(0, 100);
    }

    @Test
    void eachPilgrimKilledTakesArmorOffItsCallerDownToNothing() {
        DefinedEnemyMob boss = this.boss();

        this.callAndKill(boss);
        float afterOne = boss.stats().value(EnemyStat.ARMOR);
        this.callAndKill(boss);
        this.callAndKill(boss);

        assertThat(afterOne).isEqualTo(ARMOR - PER_FALLEN);
        assertThat(boss.stats().value(EnemyStat.ARMOR)).isZero();
        assertThat(boss.stats().value(EnemyStat.MAGIC_RESIST)).isZero();
    }

    @Test
    void neitherALeakNorTheDeathOfAnothersPilgrimTakesArmorOffIt() {
        DefinedEnemyMob boss = this.boss();
        DefinedEnemyMob other = this.boss();
        this.tick(EVERY);
        DefinedEnemyMob stranger = EnemyFixtures.plainMob(this.world, 100, 1);
        DefinedEnemyMob leaker = pilgrimsOf(boss).getFirst();

        stranger.doDamage(Damage.physical(LETHAL));
        pilgrimsOf(other).getFirst().doDamage(Damage.physical(LETHAL));
        leaker.jumpToDistance(leaker.distanceToExit() - 0.1);
        this.tick(2);

        assertThat(leaker.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(boss.stats().value(EnemyStat.ARMOR)).isEqualTo(ARMOR);
        assertThat(other.stats().value(EnemyStat.ARMOR)).isEqualTo(ARMOR - PER_FALLEN);
    }

    @Test
    void theRankOfACallClimbsWithTheCallsMadeAndStaysAtTheLast() {
        MarchAction march = new MarchAction("pilgrim", List.of(Rank.GRUNT, Rank.ELITE), OF_EACH, MOST);

        assertThat(List.of(0, 1, 2, 9)).extracting(march::rankAfter)
                .containsExactly(Rank.GRUNT, Rank.GRUNT, Rank.ELITE, Rank.ELITE);
    }

    @Test
    void noneIsCalledWhileAsManyAsMayLiveDoAndThatCallIsNotCounted() {
        DefinedEnemyMob boss = this.boss();
        this.tick(EVERY * (MOST + 2));
        CalledTally full = boss.appearance().called();

        pilgrimsOf(boss).getFirst().doDamage(Damage.physical(LETHAL));
        this.tick(EVERY);

        assertThat(full).isEqualTo(new CalledTally(MOST, MOST, 0));
        assertThat(boss.appearance().called()).isEqualTo(new CalledTally(MOST + 1, MOST, 1));
    }

    @Test
    void aPilgrimEntersWhereTheLaneBeginsAndPaysNothing() {
        DefinedEnemyMob boss = this.boss();
        boss.shoveAlong(50);

        this.tick(EVERY);
        DefinedEnemyMob pilgrim = pilgrimsOf(boss).getFirst();

        assertThat(pilgrim.pathShare()).isZero();
        assertThat(boss.pathShare()).isPositive();
        assertThat(pilgrim.credits()).isZero();
    }

    @Test
    void whatItGivesItsMarchReachesItselfAndItsPilgrimsAndNoOther() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, marching().withAdditionalAbilities(
                List.of(IdentifiedAbility.anonymous(new Ability(AbilityTerm.LAST_MILE, new PeriodicTrigger(EVERY),
                        new ApplyEffectAction(new SprintTemplate(EVERY), new MarchTarget()))))));
        DefinedEnemyMob stranger = EnemyFixtures.plainMob(this.world, 100, 1);

        this.tick(EVERY);

        assertThat(boss.hasEffect(EffectKind.SPRINTING)).isTrue();
        assertThat(pilgrimsOf(boss)).singleElement().matches(body -> body.hasEffect(EffectKind.SPRINTING));
        assertThat(stranger.hasEffect(EffectKind.SPRINTING)).isFalse();
    }

    @Test
    void itsDeathReachesEveryPilgrimOnTheBoardForTheFullTimeEvenFromDaylight() {
        int lasts = 20;
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, marching().withAdditionalAbilities(
                List.of(IdentifiedAbility.anonymous(new Ability(AbilityTerm.BEREFT, new OnDeathTrigger(),
                        new ApplyEffectAction(new DazeTemplate(lasts), new CalledTarget()))))));
        DefinedEnemyMob stranger = EnemyFixtures.plainMob(this.world, 100, 1);
        this.tick(EVERY * 2);
        List<DefinedEnemyMob> pilgrims = pilgrimsOf(boss);
        this.world.daylight().add(boss.getX(), boss.getY(), 1f);

        boss.doDamage(Damage.physical(LETHAL));
        this.tick(1);

        assertThat(pilgrims).hasSize(2).allMatch(body -> body.hasEffect(EffectKind.DAZED));
        assertThat(stranger.hasEffect(EffectKind.DAZED)).isFalse();
        this.tick(lasts - 2);
        assertThat(pilgrims).allMatch(body -> body.hasEffect(EffectKind.DAZED));
        this.tick(2);
        assertThat(pilgrims).noneMatch(body -> body.hasEffect(EffectKind.DAZED));
    }

    @Test
    void aPhaseBeginsAfterItsTimeAndAfterItsCallsAndNoLaterOneBeforeIt() {
        BoardMood dark = BoardMood.dark(Darkness.DARK);
        Phases phases = Phases.startingIn(BoardMood.calm()).thenAfterTicks(50, dark).thenAfterCalls(3, dark)
                .thenAtHealth(0.5f, dark);

        assertThat(phases.reached(0, new FightStanding(0.1f, 49, called(3), 0))).isZero();
        assertThat(phases.reached(0, new FightStanding(0.1f, 50, called(2), 0))).isEqualTo(1);
        assertThat(phases.reached(1, new FightStanding(0.1f, 50, called(3), 0))).isEqualTo(3);
    }

    @Test
    void itsFightCountsItsTimeOnTheBoardAndItsCalls() {
        BoardMood dark = BoardMood.dark(Darkness.DARK);
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, marching().withPhases(Phases.startingIn(BoardMood.calm())
                .thenAfterTicks(2, dark).thenAfterCalls(1, dark)));

        this.tick(EVERY - 1);
        int afterItsTime = boss.appearance().phase().reached();
        this.tick(2);

        assertThat(afterItsTime).isEqualTo(1);
        assertThat(boss.appearance().phase().reached()).isEqualTo(2);
    }

    private DefinedEnemyMob boss() {
        return EnemyFixtures.liveMob(this.world, marching());
    }

    private static EnemyDefinition marching() {
        return EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(1000, 1).withArmor(ARMOR).withMagicResist(ARMOR)
                .withTraits(List.of(new SharedFaithTrait(PER_FALLEN, ARMOR)))
                .withAbilities(List.of(new Ability(AbilityTerm.MARCH, new PeriodicTrigger(EVERY),
                        new MarchAction("pilgrim", List.of(Rank.GRUNT), OF_EACH, MOST))));
    }

    private static CalledTally called(int bodies) {
        return new CalledTally(bodies, bodies, 0);
    }

    private static List<DefinedEnemyMob> pilgrimsOf(DefinedEnemyMob boss) {
        return boss.appearance().calledBodies();
    }

    private void callAndKill(DefinedEnemyMob boss) {
        this.tick(EVERY);
        pilgrimsOf(boss).getLast().doDamage(Damage.physical(LETHAL));
        this.tick(1);
    }

    private void tick(int ticks) {
        EnemyFixtures.tickEnemies(this.world, this.time + 1, this.time + ticks);
        this.time += ticks;
    }
}
