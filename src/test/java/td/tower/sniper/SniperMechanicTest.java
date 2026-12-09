package td.tower.sniper;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.fixtures.FakeEnemyMob;

import static org.assertj.core.api.Assertions.assertThat;

class SniperMechanicTest {

    private static final SniperShot BASE = SniperShot.of(AttackProfile.critChance(0.05f).withCritMultiplier(2f));

    private final RecordingShotActions actions = new RecordingShotActions();

    @Test
    void executionerKillsAWoundedEnemyBelowEliteThatACritLeftAndKeepsTheCrit() {
        EnemyMob wounded = FakeEnemyMob.at(0, 0).ranked(Rank.VETERAN).atHealthFraction(0.14f);

        ShotResult settled = new ExecutionerMechanic().settle(new ShotResult(wounded, true, false), this.actions);

        assertThat(this.actions.executed).containsExactly(wounded);
        assertThat(settled).isEqualTo(new ShotResult(wounded, true, true));
    }

    @Test
    void executionerLeavesAShotThatDidNotCritAHealthierEnemyAnEliteABossAndADeadOneAlone() {
        ExecutionerMechanic mechanic = new ExecutionerMechanic();
        ShotResult plain = new ShotResult(FakeEnemyMob.at(0, 0).atHealthFraction(0.05f), false, false);
        ShotResult healthy = new ShotResult(FakeEnemyMob.at(0, 0).atHealthFraction(0.15f), true, false);
        ShotResult elite = new ShotResult(FakeEnemyMob.at(0, 0).ranked(Rank.ELITE).atHealthFraction(0.05f), true, false);
        ShotResult boss = new ShotResult(FakeEnemyMob.at(0, 0).ranked(Rank.BOSS).atHealthFraction(0.05f), true, false);
        ShotResult dead = new ShotResult(FakeEnemyMob.at(0, 0).atHealthFraction(0f), true, true);

        assertThat(mechanic.settle(plain, this.actions)).isEqualTo(plain);
        assertThat(mechanic.settle(healthy, this.actions)).isEqualTo(healthy);
        assertThat(mechanic.settle(elite, this.actions)).isEqualTo(elite);
        assertThat(mechanic.settle(boss, this.actions)).isEqualTo(boss);
        assertThat(mechanic.settle(dead, this.actions)).isEqualTo(dead);
        assertThat(this.actions.executed).isEmpty();
    }

    @Test
    void anExecutionThatFailsToKillLeavesTheEnemyAlive() {
        this.actions.executionKills = false;
        EnemyMob wounded = FakeEnemyMob.at(0, 0).atHealthFraction(0.1f);

        ShotResult settled = new ExecutionerMechanic().settle(new ShotResult(wounded, true, false), this.actions);

        assertThat(settled).isEqualTo(new ShotResult(wounded, true, false));
    }

    @Test
    void executionsAreCountedForItsTally() {
        ExecutionerMechanic mechanic = new ExecutionerMechanic();
        EnemyMob wounded = FakeEnemyMob.at(0, 0).atHealthFraction(0.1f);
        mechanic.settle(new ShotResult(wounded, true, false), this.actions);
        mechanic.settle(new ShotResult(wounded, false, false), this.actions);
        this.actions.executionKills = false;
        mechanic.settle(new ShotResult(wounded, true, false), this.actions);
        this.actions.executionKills = true;

        mechanic.settle(new ShotResult(wounded, true, false), this.actions);

        assertThat(mechanic.executions()).map(ExecutionTally::count).contains(2);
        assertThat(new HeadhunterMechanic().executions()).isEmpty();
    }

    @Test
    void theTargetIsExecutableOnlyUnderItsThreshold() {
        ExecutionTally tally = new ExecutionerMechanic().executions().orElseThrow();
        float line = tally.line().below();

        assertThat(tally.canExecute(FakeEnemyMob.at(0, 0).ranked(Rank.VETERAN).atHealthFraction(line * 0.9f))).isTrue();
        assertThat(tally.canExecute(FakeEnemyMob.at(0, 0).atHealthFraction(line))).isFalse();
        assertThat(tally.canExecute(FakeEnemyMob.at(0, 0).ranked(tally.line().sparedFrom()).atHealthFraction(line * 0.5f)))
                .isFalse();
        FakeEnemyMob dead = FakeEnemyMob.at(0, 0).atHealthFraction(line * 0.5f);
        dead.invalidate();
        assertThat(tally.canExecute(dead)).isFalse();
    }

    @Test
    void ricochetHopsOnACritButNotOnAPlainHitOrAKill() {
        RicochetMechanic mechanic = new RicochetMechanic();
        EnemyMob plain = FakeEnemyMob.at(0, 0);
        EnemyMob crit = FakeEnemyMob.at(10, 0);
        EnemyMob killed = FakeEnemyMob.at(20, 0);

        mechanic.react(new ShotResult(plain, false, false), this.actions);
        mechanic.react(new ShotResult(crit, true, false), this.actions);
        mechanic.react(new ShotResult(killed, false, true), this.actions);

        assertThat(this.actions.ricochets).containsExactly(crit);
    }

    @Test
    void hemorrhageBleedsACritTargetThatLivesButNotAPlainHitOrAKill() {
        HemorrhageMechanic mechanic = new HemorrhageMechanic();
        EnemyMob plain = FakeEnemyMob.at(0, 0);
        EnemyMob crit = FakeEnemyMob.at(10, 0);
        EnemyMob killed = FakeEnemyMob.at(20, 0);

        mechanic.react(new ShotResult(plain, false, false), this.actions);
        mechanic.react(new ShotResult(crit, true, false), this.actions);
        mechanic.react(new ShotResult(killed, true, true), this.actions);

        assertThat(this.actions.bled).containsExactly(crit);
    }

    @Test
    void exposingCritsExposeACritTargetThatLivesButNotAPlainHitOrAKill() {
        ExposingMechanic mechanic = new ExposingMechanic();
        EnemyMob plain = FakeEnemyMob.at(0, 0);
        EnemyMob crit = FakeEnemyMob.at(10, 0);
        EnemyMob killed = FakeEnemyMob.at(20, 0);

        mechanic.react(new ShotResult(plain, false, false), this.actions);
        mechanic.react(new ShotResult(crit, true, false), this.actions);
        mechanic.react(new ShotResult(killed, true, true), this.actions);

        assertThat(this.actions.exposed).containsExactly(crit);
    }

    @Test
    void headhunterRaisesCritChanceAgainstAnEliteAndAChampionButNotARankBelow() {
        HeadhunterMechanic mechanic = new HeadhunterMechanic();

        float veteran = mechanic.shape(BASE, FakeEnemyMob.at(0, 0).ranked(Rank.VETERAN)).attack().critChance();
        float elite = mechanic.shape(BASE, FakeEnemyMob.at(0, 0).ranked(Rank.ELITE)).attack().critChance();
        float champion = mechanic.shape(BASE, FakeEnemyMob.at(0, 0).ranked(Rank.CHAMPION)).attack().critChance();

        assertThat(veteran).isEqualTo(BASE.attack().critChance());
        assertThat(elite).isGreaterThan(veteran);
        assertThat(champion).isEqualTo(elite);
    }

    @Test
    void theHeadhunterCritsNoMoreOnABoss() {
        HeadhunterMechanic mechanic = new HeadhunterMechanic();

        float boss = mechanic.shape(BASE, FakeEnemyMob.at(0, 0).ranked(Rank.BOSS)).attack().critChance();

        assertThat(boss).isEqualTo(BASE.attack().critChance());
    }
}
