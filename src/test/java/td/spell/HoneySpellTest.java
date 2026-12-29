package td.spell;

import org.junit.jupiter.api.Test;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.enemy.SpawnParameters;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.tower.spell.SpellAim;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HoneySpellTest {

    private static final int CELL = 40;
    /** The first column of the wood: the wall comes down west of it. */
    private static final int WOOD = 15;
    private static final double LOW = 800;
    private static final double HIGH = 200;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private int tick;
    private final RoundCast casts = new RoundCast(() -> true);
    private final HoneySpell honey = new HoneySpell(this.world.enemies(), this.world::level, () -> this.tick, this.casts);

    /** A lane in from the east along the bottom, up on the west and back east along the top, with wood on the east. */
    private void aLaneThatClimbs() {
        this.world.installLevel(LevelFixtures.lanes(CELL, new Path(List.of(new Vec2(900, LOW), new Vec2(100, LOW),
                new Vec2(100, HIGH), new Vec2(900, HIGH)))).withGround(BoardFixtures.groundWith(Landmark.at(LandmarkKind.TREE, WOOD, 0))));
    }

    private DefinedEnemyMob at(double along, Rank rank) {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("walker").withHealthAndPrice(1000, 0);
        DefinedEnemyMob mob = new DefinedEnemyMob(definition, this.world, SpawnParameters.atSlot(0, definition.baseSpeed(), 1000, 0, 0), rank);
        this.world.enemies().add(mob);
        this.play(1);
        mob.setBack(0);
        while (mob.pathShare() * 2200 < along) {
            this.play(1);
        }
        return mob;
    }

    private void play(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.tick++;
            EnemyFixtures.tickEnemies(this.world, this.tick, this.tick);
            this.honey.settle(this.tick, true);
        }
    }

    private void playOut() {
        this.play(this.honey.marks().getFirst().until() - this.tick + 1);
    }

    @Test
    void whoStandsHighInTheCombIsSetDownOnTheLowestSpotOfItsLaneBelowIt() {
        this.aLaneThatClimbs();
        DefinedEnemyMob high = this.at(1700, Rank.GRUNT);
        double x = high.getX();
        int health = high.getHealth();

        boolean cast = this.honey.cast(SpellAim.at(new Vec2(0, 0)));
        while (this.honey.marks().getFirst().dragged().isEmpty()) {
            this.play(1);
        }
        boolean away = !high.validTarget();
        while (!high.validTarget()) {
            this.play(1);
        }

        assertThat(cast).isTrue();
        assertThat(away).isTrue();
        assertThat(high.getY()).isEqualTo(LOW);
        // It walked on until the front came, and a step since it was set down.
        assertThat(high.getX()).isBetween(x - CELL, x + 2 * CELL);
        assertThat(high.getHealth()).isEqualTo(health);
        assertThat(high.pathShare()).isLessThan(0.5f);
    }

    @Test
    void aBossAndWhoeverIsPastTheWoodOrAlreadyLowestStay() {
        this.aLaneThatClimbs();
        DefinedEnemyMob boss = this.at(1700, Rank.BOSS);
        this.world.enemies().clear();
        DefinedEnemyMob pastTheWood = this.at(2150, Rank.GRUNT);
        DefinedEnemyMob low = this.at(400, Rank.GRUNT);
        this.world.enemies().add(boss);

        boolean overNobody = this.honey.cast(SpellAim.at(new Vec2(0, 0)));
        DefinedEnemyMob high = this.at(1500, Rank.GRUNT);
        this.honey.cast(SpellAim.at(new Vec2(0, 0)));
        this.playOut();

        assertThat(overNobody).isFalse();
        assertThat(this.honey.marks().getFirst().dragged()).extracting(HoneyMark.Dragged::enemy).containsExactly(high);
        assertThat(boss.getY()).isLessThan(LOW);
        assertThat(List.of(pastTheWood, low, boss)).allMatch(mob -> mob.pathShare() > 0.15f);
    }

    @Test
    void aStepBackInTimeLeavesWhoWasSetDownWhereItIs() {
        this.aLaneThatClimbs();
        DefinedEnemyMob high = this.at(1700, Rank.GRUNT);
        this.honey.cast(SpellAim.at(new Vec2(0, 0)));
        this.playOut();
        float share = high.pathShare();

        high.setBack(1000);

        assertThat(high.pathShare()).isLessThanOrEqualTo(share);
        assertThat(high.validTarget()).isTrue();
    }
}
