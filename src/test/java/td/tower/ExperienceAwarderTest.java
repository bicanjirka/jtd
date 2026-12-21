package td.tower;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyWalk;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyWalk;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.beacon.KinshipMechanic;
import td.tower.beacon.MentorMechanic;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExperienceAwarderTest {

    private final GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
    private final ExperienceAwarder awarder = ExperienceAwarder.awarding(this.world.towers());

    private <T extends Tower> T place(T tower) {
        this.world.towers().add(tower);
        return tower;
    }

    @Test
    void aTowerThatReachedTheWalkEarnsItsBountyAndOneThatDidNotEarnsNothing() {
        Tower near = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.world, 1, 1));
        Tower far = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.world, 10, 10));

        this.awarder.walkEnded(FakeEnemyWalk.killed(100).reaching(near));

        assertThat(near.experience().xp()).isEqualTo(100);
        assertThat(far.experience().xp()).isZero();
    }

    @Test
    void aTowerEarnsOnlyFromEnemiesThatEnteredAfterItWasBuilt() {
        long enteredBefore = this.world.enemies().recordEntry();
        Tower tower = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.world, 1, 1));
        long enteredAfter = this.world.enemies().recordEntry();

        this.awarder.walkEnded(FakeEnemyWalk.killed(100).enteredAs(enteredBefore).reaching(tower));
        this.awarder.walkEnded(FakeEnemyWalk.killed(7).enteredAs(enteredAfter).reaching(tower));

        assertThat(tower.experience().xp()).isEqualTo(7);
    }

    @Test
    void aBeaconWithNoTowerInItsLightEarnsNothingFromAWalkThatPassesIt() {
        Tower beacon = this.place(TowerFixtures.tower(TowerFactory.Type.BEACON, this.world, 3, 3));

        this.awarder.walkEnded(FakeEnemyWalk.killed(100).reaching(beacon));

        assertThat(beacon.experience().xp()).isZero();
    }

    @Test
    void aBeaconEarnsWhatTheTowersItLightsEarnWithWhatItsOwnLightAddsToIt() {
        Tower beacon = this.place(TowerFixtures.beaconBringing(this.world, 3, 3, KinshipMechanic::new));
        Tower near = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.world, 3, 2));

        this.awarder.walkEnded(FakeEnemyWalk.killed(100).reaching(near));

        assertThat(beacon.experience().xp()).isEqualTo(Math.round(100 * (1f + KinshipMechanic.xpFor(1))));
    }

    @Test
    void kinshipPaysItsShareForEachOtherTowerTypeInTheLight() {
        this.place(TowerFixtures.beaconBringing(this.world, 3, 3, KinshipMechanic::new));
        Tower sniper = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.world, 3, 2));
        this.place(TowerFixtures.tower(TowerFactory.Type.BURST, this.world, 3, 4));
        this.place(TowerFixtures.tower(TowerFactory.Type.MORTAR, this.world, 2, 3));

        this.awarder.walkEnded(FakeEnemyWalk.killed(100).reaching(sniper));

        assertThat(sniper.experience().xp()).isEqualTo(Math.round(100 * (1f + KinshipMechanic.xpFor(3))));
    }

    @Test
    void mentorDoublesWhatTheLitTowerWithTheLeastXpEarns() {
        this.place(TowerFixtures.beaconBringing(this.world, 3, 3, MentorMechanic::new));
        Tower veteran = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.world, 3, 2));
        Tower novice = this.place(TowerFixtures.tower(TowerFactory.Type.BURST, this.world, 3, 4));
        veteran.earnXp(500);

        this.awarder.walkEnded(FakeEnemyWalk.killed(100).reaching(veteran, novice));

        assertThat(veteran.experience().xp()).isEqualTo(500 + 100);
        assertThat(novice.experience().xp()).isEqualTo(Math.round(100 * (1f + MentorMechanic.XP)));
    }

    @Test
    void theFractionOfXpABonusCannotHoldCarriesToTheNextWalk() {
        this.place(TowerFixtures.beaconBringing(this.world, 3, 3, KinshipMechanic::new));
        Tower sniper = this.place(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.world, 3, 2));
        this.place(TowerFixtures.tower(TowerFactory.Type.BURST, this.world, 3, 4));
        int bounty = 5;
        int walks = 4;
        int otherTypes = List.of(TowerFactory.Type.BEACON, TowerFactory.Type.BURST).size();
        EnemyWalk walk = FakeEnemyWalk.killed(bounty).reaching(sniper);

        for (int i = 0; i < walks; i++) {
            this.awarder.walkEnded(walk);
        }

        assertThat(sniper.experience().xp())
                .isEqualTo(Math.round(walks * bounty * (1f + KinshipMechanic.xpFor(otherTypes))));
    }
}
