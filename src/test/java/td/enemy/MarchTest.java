package td.enemy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.effect.DazeTemplate;
import td.effect.EffectKind;
import td.effect.SprintTemplate;
import td.fixtures.EnemyClock;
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
    private EnemyClock clock;

    @BeforeEach
    void registerTheMarcher() {
        this.world = WorldFixtures.newWorldOnStraightPath();
        this.clock = EnemyClock.over(this.world);
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("marcher"));
        this.world.economy().startEconomy(0, 100);
    }

    @Test
    void eachMarcherKilledTakesArmorOffItsCallerDownToNothing() {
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
    void neitherALeakNorTheDeathOfAnothersMarcherTakesArmorOffIt() {
        DefinedEnemyMob boss = this.boss();
        DefinedEnemyMob other = this.boss();
        this.clock.tick(EVERY);
        DefinedEnemyMob stranger = EnemyFixtures.plainMob(this.world, 100, 1);
        DefinedEnemyMob leaker = marchersOf(boss).getFirst();

        stranger.doDamage(Damage.physical(LETHAL));
        marchersOf(other).getFirst().doDamage(Damage.physical(LETHAL));
        leaker.jumpToDistance(leaker.distanceToExit() - 0.1);
        this.clock.tick(2);

        assertThat(leaker.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(boss.stats().value(EnemyStat.ARMOR)).isEqualTo(ARMOR);
        assertThat(other.stats().value(EnemyStat.ARMOR)).isEqualTo(ARMOR - PER_FALLEN);
    }

    @Test
    void theRankOfACallClimbsWithTheCallsMadeAndStaysAtTheLast() {
        MarchAction march = MarchAction.of("marcher", List.of(Rank.GRUNT, Rank.ELITE), OF_EACH, MOST);

        assertThat(List.of(0, 1, 2, 9)).extracting(march::rankAfter)
                .containsExactly(Rank.GRUNT, Rank.GRUNT, Rank.ELITE, Rank.ELITE);
    }

    @Test
    void noneIsCalledWhileAsManyAsMayLiveDoAndThatCallIsNotCounted() {
        DefinedEnemyMob boss = this.boss();
        this.clock.tick(EVERY * (MOST + 2));
        CalledTally full = boss.life().called();

        marchersOf(boss).getFirst().doDamage(Damage.physical(LETHAL));
        this.clock.tick(EVERY);

        assertThat(full).isEqualTo(new CalledTally(MOST, MOST, 0));
        assertThat(boss.life().called()).isEqualTo(new CalledTally(MOST + 1, MOST, 1));
    }

    @Test
    void aCallerWithOtherBodiesAliveStillCallsAsManyMarchersAsMayLive() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("other"));
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, marching().withAdditionalAbilities(List.of(IdentifiedAbility.anonymous(
                new Ability(AbilityTerm.REINFORCE, new OnceTrigger(1),
                        new SpawnEnemiesAction("other", new AbilitySpawnShape(MOST, 0.0).unpaid(), false))))));

        this.clock.tick(EVERY * (MOST + 2));

        assertThat(marchersOf(boss)).filteredOn(body -> body.definition().id().equals("marcher")).hasSize(MOST);
        assertThat(marchersOf(boss)).filteredOn(body -> body.definition().id().equals("other")).hasSize(MOST);
    }

    @Test
    void aRefillingCallBringsAsManyAsMakeItsMostAliveAllAtOnceAndNoneOnOnePixel() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss").withAbilities(List.of(
                new Ability(AbilityTerm.MARCH, new PeriodicTrigger(EVERY), MarchAction.of("marcher", List.of(Rank.GRUNT), 1, MOST)
                        .refilling()))));
        this.clock.tick(EVERY);
        int first = marchersOf(boss).size();
        marchersOf(boss).getFirst().doDamage(Damage.physical(LETHAL));

        this.clock.tick(10 * EVERY);

        assertThat(first).isEqualTo(MOST);
        List<DefinedEnemyMob> alive = marchersOf(boss).stream().filter(body -> !body.isDead()).toList();
        assertThat(alive).hasSize(MOST);
        assertThat(alive).extracting(DefinedEnemyMob::pathShare).doesNotHaveDuplicates();
    }

    @Test
    void aMarcherEntersWhereTheLaneBeginsAndPaysNothing() {
        DefinedEnemyMob boss = this.boss();
        boss.shoveAlong(50);

        this.clock.tick(EVERY);
        DefinedEnemyMob marcher = marchersOf(boss).getFirst();

        assertThat(marcher.pathShare()).isZero();
        assertThat(boss.pathShare()).isPositive();
        assertThat(marcher.credits()).isZero();
    }

    @Test
    void whatACallerGivesItsMarchReachesItselfAndItsMarchersAndNoOther() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, marching().withAdditionalAbilities(
                List.of(IdentifiedAbility.anonymous(new Ability(AbilityTerm.LAST_MILE, new PeriodicTrigger(EVERY),
                        new ApplyEffectAction(new SprintTemplate(EVERY), new MarchTarget()))))));
        DefinedEnemyMob stranger = EnemyFixtures.plainMob(this.world, 100, 1);

        this.clock.tick(EVERY);

        assertThat(boss.hasEffect(EffectKind.SPRINTING)).isTrue();
        assertThat(marchersOf(boss)).singleElement().matches(body -> body.hasEffect(EffectKind.SPRINTING));
        assertThat(stranger.hasEffect(EffectKind.SPRINTING)).isFalse();
    }

    @Test
    void aCallersDeathReachesEveryMarcherOnTheBoardForTheFullTimeEvenFromDaylight() {
        int lasts = 20;
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, marching().withAdditionalAbilities(
                List.of(IdentifiedAbility.anonymous(new Ability(AbilityTerm.BEREFT, new OnDeathTrigger(),
                        new ApplyEffectAction(new DazeTemplate(lasts), new CalledTarget()))))));
        DefinedEnemyMob stranger = EnemyFixtures.plainMob(this.world, 100, 1);
        this.clock.tick(EVERY * 2);
        List<DefinedEnemyMob> marchers = marchersOf(boss);
        this.world.daylight().add(boss.getX(), boss.getY(), 1f);

        boss.doDamage(Damage.physical(LETHAL));
        this.clock.tick(1);
        boolean strangerDazed = stranger.hasEffect(EffectKind.DAZED);
        this.clock.tick(lasts - 2);
        boolean dazedToTheEnd = marchers.stream().allMatch(body -> body.hasEffect(EffectKind.DAZED));
        this.clock.tick(2);

        assertThat(marchers).hasSize(2).noneMatch(body -> body.hasEffect(EffectKind.DAZED));
        assertThat(strangerDazed).isFalse();
        assertThat(dazedToTheEnd).isTrue();
    }

    @Test
    void aCallersFightCountsItsTimeOnTheBoardAndItsCalls() {
        BoardMood dark = BoardMood.dark(Darkness.DARK);
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, marching().withPhases(Phases.startingIn(BoardMood.calm())
                .thenAfterTicks(2, dark).thenAfterCalls(1, dark)));

        this.clock.tick(EVERY - 1);
        int afterItsTime = boss.life().phase().reached();
        this.clock.tick(2);

        assertThat(afterItsTime).isEqualTo(1);
        assertThat(boss.life().phase().reached()).isEqualTo(2);
    }

    private DefinedEnemyMob boss() {
        return EnemyFixtures.liveMob(this.world, marching());
    }

    private static EnemyDefinition marching() {
        return EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(1000, 1).withArmor(ARMOR).withMagicResist(ARMOR)
                .withTraits(List.of(new SharedFaithTrait(PER_FALLEN, ARMOR)))
                .withAbilities(List.of(new Ability(AbilityTerm.MARCH, new PeriodicTrigger(EVERY),
                        MarchAction.of("marcher", List.of(Rank.GRUNT), OF_EACH, MOST))));
    }

    private static List<DefinedEnemyMob> marchersOf(DefinedEnemyMob boss) {
        return boss.life().calledBodies();
    }

    private void callAndKill(DefinedEnemyMob boss) {
        this.clock.tick(EVERY);
        marchersOf(boss).getLast().doDamage(Damage.physical(LETHAL));
        this.clock.tick(1);
    }

    @Test
    void aBossPowerMovesEveryRankOfItsMarchUpOrDownTheLadderOfWhatItCalls() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("stepper"),
                RankGrowth.stepped(200, 400, 800, 1600).paying(1, 1, 1, 1)).build());
        EnemyDefinition caller = EnemyFixtures.simpleDefinition("caller").withAbilities(List.of(new Ability(AbilityTerm.MARCH,
                new PeriodicTrigger(EVERY), MarchAction.of("stepper", List.of(Rank.GRUNT, Rank.SOLDIER), OF_EACH, MOST))));

        assertThat(marchedRanks(caller.atPower(new BossPower(400), catalog))).containsExactly(Rank.VETERAN, Rank.ELITE);
        assertThat(marchedRanks(caller.atPower(new BossPower(1000), catalog))).containsExactly(Rank.ELITE, Rank.CHAMPION);
        assertThat(marchedRanks(caller.atPower(new BossPower(50), catalog))).containsExactly(Rank.GRUNT, Rank.GRUNT);
    }

    private static List<Rank> marchedRanks(EnemyDefinition caller) {
        return caller.action(MarchAction.class).orElseThrow().ranks();
    }
}
