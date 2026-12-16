package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** A shedder on a straight lane from x 0 to x 1000, standing at x 500, that sheds swarms of kin by sevenths of its health. */
class ShedRuleTest {

    private static final int HEALTH = 700;
    private static final int PARTS = 7;
    private static final int MEMBERS = 3;
    private static final float APART_CELLS = 1f;
    private static final int AT = 500;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);
    private final DefinedEnemyMob shedder;

    ShedRuleTest() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("kin").withBaseSpeed(0f));
        ShedRule rule = new ShedRule("kin", MEMBERS, APART_CELLS, PARTS);
        this.shedder = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("shedder").withHealthAndPrice(HEALTH, 1)
                .withBaseSpeed(0f)
                .withMechanics(List.of(rule))
                .withAbilities(List.of(new Ability(AbilityTerm.BLEED, new OnDeathTrigger(), new MechanicAction(rule)))));
        this.shedder.jumpToDistance(AT);
    }

    @Test
    void itHasShedASwarmForEachPartOfItsHealthItLost() {
        this.shedder.doDamage(Damage.physical(DamageUnits.ofPoints(3 * HEALTH / PARTS + 1)));

        this.clock.tick(2);

        assertThat(this.kin()).hasSize(3 * MEMBERS);
    }

    @Test
    void killedFromAboveEveryMarkItShedsEverySwarmItHeld() {
        this.shedder.doDamage(Damage.physical(DamageUnits.ofPoints(HEALTH / PARTS + 1)));
        this.clock.tick(1);

        this.shedder.doDamage(Damage.physical(DamageUnits.ofPoints(2 * HEALTH)));
        this.clock.tick(1);

        assertThat(this.kin()).hasSize(PARTS * MEMBERS);
    }

    @Test
    void aSwarmLiesBehindItACellApartAndNoneAhead() {
        this.shedder.doDamage(Damage.physical(DamageUnits.ofPoints(HEALTH / PARTS + 1)));

        this.clock.tick(1);

        double cell = this.shedder.cellSize();
        assertThat(this.kin()).extracting(DefinedEnemyMob::getX).map(x -> (AT - x) / cell)
                .satisfiesExactlyInAnyOrder(back -> assertThat(back).isCloseTo(1, within(0.01)),
                        back -> assertThat(back).isCloseTo(2, within(0.01)),
                        back -> assertThat(back).isCloseTo(3, within(0.01)));
    }

    private List<DefinedEnemyMob> kin() {
        return EnemyFixtures.bodiesOf(this.world, "kin");
    }
}
