package td.tower.sniper;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.fixtures.FakeEnemyMob;
import td.tower.TowerTerm;
import td.tower.targeting.ExecuteThreshold;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SniperMechanicTest {

    private static final SniperShot BASE = SniperShot.of(AttackProfile.critChance(0.05f).withCritMultiplier(2f));
    private static final ExecuteThreshold LINE = new ExecuteThreshold(0.25f, Rank.CHAMPION);
    private static final float GRUDGE_STEP = 0.25f;
    private static final float GRUDGE_MOST = 0.5f;
    /** A Sniper's damage stat for the Grudge's shots, in hundredths. */
    private static final int DAMAGE = 1000;

    private final RecordingShotActions actions = new RecordingShotActions();

    @Test
    void executionerKillsAWoundedEnemyUpToEliteThatACritLeftUnderTheLineAndKeepsTheCrit() {
        ExecutionerMechanic mechanic = new ExecutionerMechanic(LINE);
        EnemyMob veteran = FakeEnemyMob.at(0, 0).ranked(Rank.VETERAN).atHealthFraction(0.2f);
        EnemyMob elite = FakeEnemyMob.at(0, 0).ranked(Rank.ELITE).atHealthFraction(0.2f);

        ShotResult settled = mechanic.settle(ShotResult.of(veteran, true, false, List.of()), this.actions);
        mechanic.settle(ShotResult.of(elite, true, false, List.of()), this.actions);

        assertThat(this.actions.executed).containsExactly(veteran, elite);
        assertThat(settled).isEqualTo(ShotResult.of(veteran, true, true, List.of()));
    }

    @Test
    void executionerLeavesAShotThatDidNotCritAnEnemyOnTheLineAChampionABossAndADeadOneAlone() {
        ExecutionerMechanic mechanic = new ExecutionerMechanic(LINE);
        ShotResult plain = ShotResult.of(FakeEnemyMob.at(0, 0).atHealthFraction(0.05f), false, false, List.of());
        ShotResult onTheLine = ShotResult.of(FakeEnemyMob.at(0, 0).atHealthFraction(LINE.below()), true, false, List.of());
        ShotResult champion = ShotResult.of(FakeEnemyMob.at(0, 0).ranked(Rank.CHAMPION).atHealthFraction(0.05f),
                true, false, List.of());
        ShotResult boss = ShotResult.of(FakeEnemyMob.at(0, 0).ranked(Rank.BOSS).atHealthFraction(0.05f), true, false, List.of());
        ShotResult dead = ShotResult.of(FakeEnemyMob.at(0, 0).atHealthFraction(0f), true, true, List.of());

        assertThat(mechanic.settle(plain, this.actions)).isEqualTo(plain);
        assertThat(mechanic.settle(onTheLine, this.actions)).isEqualTo(onTheLine);
        assertThat(mechanic.settle(champion, this.actions)).isEqualTo(champion);
        assertThat(mechanic.settle(boss, this.actions)).isEqualTo(boss);
        assertThat(mechanic.settle(dead, this.actions)).isEqualTo(dead);
        assertThat(this.actions.executed).isEmpty();
    }

    @Test
    void anExecutionThatFailsToKillLeavesTheEnemyAlive() {
        this.actions.executionKills = false;
        EnemyMob wounded = FakeEnemyMob.at(0, 0).atHealthFraction(0.1f);

        ShotResult settled = new ExecutionerMechanic(LINE).settle(ShotResult.of(wounded, true, false, List.of()), this.actions);

        assertThat(settled).isEqualTo(ShotResult.of(wounded, true, false, List.of()));
    }

    @Test
    void executionsAreCountedForItsTally() {
        ExecutionerMechanic mechanic = new ExecutionerMechanic(LINE);
        EnemyMob wounded = FakeEnemyMob.at(0, 0).atHealthFraction(0.1f);
        mechanic.settle(ShotResult.of(wounded, true, false, List.of()), this.actions);
        mechanic.settle(ShotResult.of(wounded, false, false, List.of()), this.actions);
        this.actions.executionKills = false;
        mechanic.settle(ShotResult.of(wounded, true, false, List.of()), this.actions);
        this.actions.executionKills = true;

        mechanic.settle(ShotResult.of(wounded, true, false, List.of()), this.actions);

        assertThat(mechanic.executions()).map(ExecutionTally::count).contains(2);
        assertThat(new HeadhunterMechanic(GRUDGE_STEP, GRUDGE_MOST).executions()).isEmpty();
    }

    @Test
    void theTargetIsExecutableOnlyUnderItsThreshold() {
        ExecutionTally tally = new ExecutionerMechanic(LINE).executions().orElseThrow();

        assertThat(tally.canExecute(FakeEnemyMob.at(0, 0).ranked(Rank.ELITE).atHealthFraction(LINE.below() * 0.9f)))
                .isTrue();
        assertThat(tally.canExecute(FakeEnemyMob.at(0, 0).atHealthFraction(LINE.below()))).isFalse();
        assertThat(tally.canExecute(FakeEnemyMob.at(0, 0).ranked(Rank.CHAMPION).atHealthFraction(LINE.below() * 0.5f)))
                .isFalse();
        FakeEnemyMob dead = FakeEnemyMob.at(0, 0).atHealthFraction(LINE.below() * 0.5f);
        dead.invalidate();
        assertThat(tally.canExecute(dead)).isFalse();
    }

    @Test
    void ricochetAlwaysHopsOffEveryLandedShotAKillAndAPlainHitToo() {
        RicochetMechanic mechanic = new RicochetMechanic(Ricochet.always(3f, 0.5f));
        EnemyMob plain = FakeEnemyMob.at(0, 0);
        EnemyMob crit = FakeEnemyMob.at(10, 0);
        EnemyMob killed = FakeEnemyMob.at(20, 0);

        mechanic.react(ShotResult.of(plain, false, false, List.of()), this.actions);
        mechanic.react(ShotResult.of(crit, true, false, List.of()), this.actions);
        mechanic.react(ShotResult.of(killed, false, true, List.of()), this.actions);

        assertThat(this.actions.ricochets).containsExactly(plain, crit, killed);
    }

    @Test
    void ricochetOnCritHopsOffACritButNotOffAPlainHit() {
        RicochetMechanic mechanic = new RicochetMechanic(Ricochet.onCrit(3f, 0.5f, 3));
        EnemyMob plain = FakeEnemyMob.at(0, 0);
        EnemyMob crit = FakeEnemyMob.at(10, 0);
        EnemyMob killingCrit = FakeEnemyMob.at(20, 0);

        mechanic.react(ShotResult.of(plain, false, false, List.of()), this.actions);
        mechanic.react(ShotResult.of(crit, true, false, List.of()), this.actions);
        mechanic.react(ShotResult.of(killingCrit, true, true, List.of()), this.actions);

        assertThat(this.actions.ricochets).containsExactly(crit, killingCrit);
    }

    @Test
    void hollowPointBleedsTheEnemyItsRoundHitsAndLivesButNotAnotherShotOrAKill() {
        HollowPointMechanic mechanic = new HollowPointMechanic(0.3f);
        EnemyMob plain = FakeEnemyMob.at(0, 0);
        EnemyMob other = FakeEnemyMob.at(5, 0);
        EnemyMob round = FakeEnemyMob.at(10, 0);
        EnemyMob killed = FakeEnemyMob.at(20, 0);

        mechanic.react(ShotResult.of(plain, true, false, List.of()), this.actions);
        mechanic.react(ShotResult.of(other, false, false, List.of(TowerTerm.SILVER_ROUND)), this.actions);
        mechanic.react(ShotResult.of(round, false, false, List.of(TowerTerm.HOLLOW_POINT)), this.actions);
        mechanic.react(ShotResult.of(killed, false, true, List.of(TowerTerm.HOLLOW_POINT)), this.actions);

        assertThat(this.actions.bled).containsExactly(round);
        assertThat(this.actions.bleedShares).containsExactly(0.3f);
    }

    @Test
    void exposingCritsExposeACritTargetThatLivesButNotAPlainHitOrAKill() {
        ExposingMechanic mechanic = new ExposingMechanic();
        EnemyMob plain = FakeEnemyMob.at(0, 0);
        EnemyMob crit = FakeEnemyMob.at(10, 0);
        EnemyMob killed = FakeEnemyMob.at(20, 0);

        mechanic.react(ShotResult.of(plain, false, false, List.of()), this.actions);
        mechanic.react(ShotResult.of(crit, true, false, List.of()), this.actions);
        mechanic.react(ShotResult.of(killed, true, true, List.of()), this.actions);

        assertThat(this.actions.exposed).containsExactly(crit);
    }

    @Test
    void grudgeGrowsWithEveryHitOnAHuntedEnemyThatDoesNotCritUpToItsMostAndRaisesAShotAtAnyEnemy() {
        HeadhunterMechanic mechanic = new HeadhunterMechanic(GRUDGE_STEP, GRUDGE_MOST);
        EnemyMob elite = FakeEnemyMob.at(0, 0).ranked(Rank.ELITE);
        EnemyMob boss = FakeEnemyMob.at(10, 0).ranked(Rank.BOSS);
        EnemyMob veteran = FakeEnemyMob.at(20, 0).ranked(Rank.VETERAN);

        mechanic.react(ShotResult.of(elite, false, false, List.of()), this.actions);
        int afterOne = mechanic.shape(BASE, veteran).amountOn(DAMAGE);
        mechanic.react(ShotResult.of(elite, false, true, List.of()).asHop(), this.actions);
        mechanic.react(ShotResult.of(boss, false, false, List.of()), this.actions);
        int afterThree = mechanic.shape(BASE, boss).amountOn(DAMAGE);

        assertThat(afterOne).isEqualTo(Math.round(DAMAGE * (1f + GRUDGE_STEP)));
        assertThat(afterThree).isEqualTo(Math.round(DAMAGE * (1f + GRUDGE_MOST)));
    }

    @Test
    void theFirstCritOfAnAimedShotAtAnyEnemyCarriesTheGrudgeAndSpendsItAll() {
        for (Rank rank : List.of(Rank.VETERAN, Rank.ELITE)) {
            HeadhunterMechanic mechanic = new HeadhunterMechanic(GRUDGE_STEP, GRUDGE_MOST);
            EnemyMob struck = FakeEnemyMob.at(0, 0).ranked(rank);
            mechanic.react(ShotResult.of(FakeEnemyMob.at(10, 0).ranked(Rank.ELITE), false, false, List.of()), this.actions);
            int crit = mechanic.shape(BASE, struck).amountOn(DAMAGE);

            mechanic.react(ShotResult.of(struck, true, false, List.of()), this.actions);

            assertThat(crit).as(rank.name()).isEqualTo(Math.round(DAMAGE * (1f + GRUDGE_STEP)));
            assertThat(mechanic.shape(BASE, struck).amountOn(DAMAGE)).as(rank.name()).isEqualTo(DAMAGE);
            assertThat(mechanic.condition()).as(rank.name()).isEmpty();
        }
    }

    @Test
    void grudgeIsNeverSpentByAHopsCritNorGrownByAHitOnAnEnemyRankedBelowElite() {
        HeadhunterMechanic mechanic = new HeadhunterMechanic(GRUDGE_STEP, GRUDGE_MOST);
        EnemyMob elite = FakeEnemyMob.at(0, 0).ranked(Rank.ELITE);
        EnemyMob veteran = FakeEnemyMob.at(10, 0).ranked(Rank.VETERAN);
        mechanic.react(ShotResult.of(elite, false, false, List.of()), this.actions);

        mechanic.react(ShotResult.of(veteran, false, false, List.of()), this.actions);
        mechanic.react(ShotResult.of(veteran, true, false, List.of()).asHop(), this.actions);
        mechanic.react(ShotResult.of(elite, true, false, List.of()).asHop(), this.actions);

        assertThat(mechanic.shape(BASE, elite).amountOn(DAMAGE)).isEqualTo(Math.round(DAMAGE * (1f + GRUDGE_STEP)));
    }
}
