package td.enemy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.result.BossRow;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class BossLogTest {

    private static final BossScore SCORE = new BossScore(100);

    private GameWorld world;
    private EnemyClock clock;

    @BeforeEach
    void registerWhatTheBossBreaksInto() {
        this.world = WorldFixtures.newWorldOnStraightPath();
        this.clock = EnemyClock.over(this.world);
        this.world.getEnemyCatalog().register(RankedEnemy.bossBody(EnemyFixtures.simpleDefinition("half")
                .withLeakCost(LeakCost.LIVES)));
        this.world.economy().startEconomy(0, 10);
    }

    @Test
    void aBossKilledInPiecesIsOneRowWrittenAsItsLastPieceDiesWithTheTimeAndTheScoreOfThatKill() {
        this.clock.tick(50);
        DefinedEnemyMob boss = this.boss();
        this.clock.tick(1);
        int entered = this.clock.now();
        this.clock.tick(20);
        this.kill(boss);
        List<DefinedEnemyMob> halves = this.alive();
        this.clock.tick(5);
        this.kill(halves.getFirst());
        List<BossRow> beforeTheLast = this.world.enemies().bossLog().rows();
        int scoreBefore = this.world.economy().getScore();
        this.clock.tick(10);

        this.kill(halves.getLast());
        int killedAt = this.clock.now();
        this.clock.tick(10);

        int scored = this.world.economy().getScore() - scoreBefore;
        assertThat(beforeTheLast).isEmpty();
        assertThat(scored).isPositive();
        assertThat(this.world.enemies().bossLog().rows())
                .containsExactly(new BossRow("boss", BossRow.End.KILLED, killedAt - entered, scored));
    }

    @Test
    void aBossOnePieceOfWhichGotThroughIsOneRowThatSaysSoThoughTheOtherIsKilledAfter() {
        DefinedEnemyMob boss = this.boss();
        this.clock.tick(1);
        this.kill(boss);
        List<DefinedEnemyMob> halves = this.alive();
        halves.getLast().jumpToDistance(halves.getLast().distanceToExit() + halves.getLast().getX());
        this.clock.tick(1);
        List<BossRow> asItGotThrough = this.world.enemies().bossLog().rows();

        this.kill(halves.getFirst());

        assertThat(halves.getLast().fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(halves.getFirst().fate()).isEqualTo(EnemyInspection.Fate.KILLED);
        assertThat(asItGotThrough).extracting(BossRow::enemy, BossRow::end)
                .containsExactly(tuple("boss", BossRow.End.GOT_THROUGH));
        assertThat(this.world.enemies().bossRows(this.clock.now())).isEqualTo(asItGotThrough);
    }

    @Test
    void aBossStillFightingInTwoPiecesIsOneStandingRowAndOneYetToEnterIsNone() {
        DefinedEnemyMob boss = this.boss();
        this.clock.tick(1);
        int entered = this.clock.now();
        this.kill(boss);
        this.world.enemies().add(new DefinedEnemyMob(bossDefinition(), this.world,
                SpawnParameters.afterTicks(1000, 100, 5, 1f, 1f, new Vec2(0, 0), 0), Rank.BOSS));
        this.clock.tick(30);

        List<BossRow> rows = this.world.enemies().bossRows(this.clock.now());

        assertThat(this.alive()).hasSize(3);
        assertThat(rows).containsExactly(new BossRow("boss", BossRow.End.STANDING, this.clock.now() - entered, 0));
        assertThat(this.world.enemies().bossLog().rows()).isEmpty();
    }

    @Test
    void anEnemyThatIsNoBossLeavesNoRowKilledOrStanding() {
        DefinedEnemyMob killed = EnemyFixtures.plainMob(this.world, 100, 5);
        EnemyFixtures.plainMob(this.world, 100, 5);
        this.clock.tick(1);

        this.kill(killed);

        assertThat(this.world.enemies().bossRows(this.clock.now())).isEmpty();
    }

    private static EnemyDefinition bossDefinition() {
        return EnemyFixtures.simpleDefinition("boss").withBossScore(SCORE).withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new SplitAction("half", 0.5f, 1f, 1f))));
    }

    private DefinedEnemyMob boss() {
        return EnemyFixtures.liveMob(this.world, bossDefinition(), Rank.BOSS);
    }

    private List<DefinedEnemyMob> alive() {
        return Arrays.stream(this.world.enemies().getEnemies()).filter(mob -> !mob.isDead())
                .map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED)).toList();
    }

    private void kill(DefinedEnemyMob body) {
        body.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.clock.tick(1);
    }
}
