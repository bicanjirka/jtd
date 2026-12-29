package td.spell;

import org.junit.jupiter.api.Test;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.enemy.DefinedEnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.tower.spell.SpellAim;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ArcherSpellTest {

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private int tick;
    private final CastStock stock = new CastStock(() -> false);
    private final List<Vec2> shotAt = new ArrayList<>();
    private final ArcherSpell archers = new ArcherSpell(this.world.enemies(), this.world::level, (archer, from, to, speed, landed) -> {
        this.shotAt.add(to);
        this.world.projectiles().loose(archer, from, to, speed, landed);
    }, () -> this.tick, this.stock);

    private Vec2 house() {
        this.world.installLevel(this.world.level().withGround(BoardFixtures.groundWith(Landmark.at(LandmarkKind.TREE, 8, 0), Landmark.at(LandmarkKind.HOUSE, 4, 1))));
        return this.world.level().middleOf(this.world.level().landmarks().getLast());
    }

    private DefinedEnemyMob mob(int healthPoints) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("walker").withHealthAndPrice(healthPoints, 0));
    }

    private void play(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.tick++;
            EnemyFixtures.tickEnemies(this.world, this.tick, this.tick);
            this.world.projectiles().doTick(this.tick);
            this.archers.settle(this.tick, true);
        }
    }

    @Test
    void eachVolleyIsAnArrowAtEachOfTheTwoFurthestAlongInRange() {
        Vec2 house = this.house();
        DefinedEnemyMob first = this.mob(100_000);
        this.play(8);
        DefinedEnemyMob second = this.mob(100_000);
        this.play(8);
        DefinedEnemyMob third = this.mob(100_000);
        this.play(1);

        boolean cast = this.archers.cast(SpellAim.at(house));
        this.play(20);
        int shots = this.shotAt.size();
        this.play(20);

        assertThat(cast).isTrue();
        assertThat(shots).isEqualTo(ArcherSpell.TARGETS * ArcherSpell.VOLLEYS_PER_SECOND);
        assertThat(List.of(first.damageTaken() > 0, second.damageTaken() > 0, third.damageTaken() > 0))
                .containsExactly(true, true, false);
    }

    @Test
    void theyLeaveOnceTheirTimeIsOverAndShootNoMore() {
        Vec2 house = this.house();
        this.archers.cast(SpellAim.at(house));
        this.play(ArcherSpell.STAY_TICKS);
        this.mob(100_000);
        this.play(40);

        assertThat(this.shotAt).isEmpty();
        assertThat(this.archers.marks()).isEmpty();
    }

    @Test
    void onlyABuildingWithNoArchersOnItTakesThem() {
        Vec2 house = this.house();
        this.stock.roundWon();

        boolean onATree = this.archers.cast(SpellAim.at(this.world.level().middleOf(this.world.level().landmarks().getFirst())));
        boolean onTheHouse = this.archers.cast(SpellAim.at(house));
        boolean again = this.archers.cast(SpellAim.at(house));

        assertThat(List.of(onATree, onTheHouse, again)).containsExactly(false, true, false);
        assertThat(this.stock.held()).isEqualTo(1);
    }

    @Test
    void withTheRoundOverTheyShootNobody() {
        this.archers.cast(SpellAim.at(this.house()));
        this.mob(100_000);
        this.play(1);
        this.archers.roundOver(this.tick);
        this.shotAt.clear();
        this.play(20);

        assertThat(this.shotAt).isEmpty();
    }
}
