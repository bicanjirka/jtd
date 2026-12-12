package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Point;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A straight lane from x 0 to x 1000, with two places to stand beside it, about 300 and 600 along, and a mob whose
 * second phase begins at half its health and its third at a quarter.
 */
class StandRuleTest {

    private static final float SPEED = 10f;
    private static final int HEALTH = 1000;
    private static final float FLOOR = 0.25f;
    private static final double BETWEEN = 400;
    private static final double SECOND_PLACE = 18.5 * 32;
    private static final int WALK_ON = 40;
    private static final int TICKS = 10;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("stander")
            .withHealthAndPrice(HEALTH, 0).withBaseSpeed(SPEED)
            .withMechanics(List.of(new StandRule(1, List.of(new Point(18, 0), new Point(9, 0)), FLOOR)))
            .withAbilities(List.of(new Ability(AbilityTerm.GUARD, MomentCameTrigger.stands(),
                    new SpawnEnemiesAction("sign", 1, false)).waitingOutHolds()))
            .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())
                    .thenAtHealth(FLOOR, BoardMood.calm())));
    private int time;

    StandRuleTest() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("sign").withBaseSpeed(0f));
        this.mob.jumpToDistance(BETWEEN);
    }

    @Test
    void itsPhaseBegunBetweenTwoPlacesItWalksOnToTheNextAndStandsThere() {
        this.halve();

        this.tick(WALK_ON);
        double stood = this.mob.motion().distance();
        this.tick(TICKS);

        assertThat(this.stand().isStanding()).isTrue();
        assertThat(stood).isBetween(SECOND_PLACE, SECOND_PLACE + SPEED);
        assertThat(this.mob.motion().distance()).isEqualTo(stood);
    }

    @Test
    void itsHealthGoesNoLowerThanJustAboveTheFloorUntilItStandsAndThenMay() {
        this.halve();
        this.hit(HEALTH);
        int before = this.mob.getHealth();

        this.tick(WALK_ON);
        this.hit(HEALTH);

        assertThat((float) before / this.mob.getMaxHealth()).isGreaterThan(FLOOR);
        assertThat(this.mob.isDead()).isTrue();
    }

    @Test
    void aLaterPhaseSetsItWalkingAgain() {
        this.halve();
        this.tick(WALK_ON);
        this.hit(HEALTH * 0.3f);
        this.tick(1);
        double at = this.mob.motion().distance();

        this.tick(TICKS);

        assertThat(this.stand().stand()).isInstanceOf(MobStand.Stand.Done.class);
        assertThat(this.mob.motion().distance() - at).isEqualTo(SPEED * TICKS);
    }

    @Test
    void whatAnswersItsStandWhileItIsSilencedWaitsUntilItIsFree() {
        this.halve();
        this.mob.applyEffect(Effect.silenced(WALK_ON + TICKS, DamageSink.none()));
        this.tick(WALK_ON);
        int called = this.calledNow();

        this.tick(2 * TICKS);

        assertThat(this.stand().isStanding()).isTrue();
        assertThat(called).isZero();
        assertThat(this.calledNow()).isEqualTo(1);
    }

    private void halve() {
        this.hit(HEALTH * 0.6f);
        this.tick(1);
    }

    private void hit(float points) {
        this.mob.takeHit(Damage.physical(Math.round(points * 100)), AttackProfile.none());
    }

    private int calledNow() {
        return this.world.enemies().calledBy(this.mob.id()).called();
    }

    private MobStand stand() {
        return this.mob.mechanics().find(MobStand.class).orElseThrow();
    }

    private void tick(int ticks) {
        EnemyFixtures.tickEnemies(this.world, this.time + 1, this.time + ticks);
        this.time += ticks;
    }
}
