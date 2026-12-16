package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.ArcLengthPath;
import td.path.Point;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A straight lane from x 0 to x 1000, with two places to stand on it, about 300 and 600 along, and a mob whose
 * second phase begins at half its health and its third at a quarter.
 */
class StandRuleTest {

    private static final float SPEED = 10f;
    private static final int HEALTH = 1000;
    private static final float FLOOR = 0.25f;
    private static final double BETWEEN = 400;
    private static final int CELL = 32;
    private static final double SECOND_PLACE = 18.5 * CELL;
    private static final int LONG = 100;
    private static final int TICKS = 10;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);
    private final DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("stander")
            .withHealthAndPrice(HEALTH, 0).withBaseSpeed(SPEED)
            .withMechanics(List.of(new StandRule(1, List.of(new Point(18, 0), new Point(9, 0)), FLOOR)))
            .withAbilities(List.of(new Ability(AbilityTerm.GUARD, MomentCameTrigger.stands(),
                    new SpawnEnemiesAction("sign", 1, false)).waitingOutHolds()))
            .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())
                    .thenAtHealth(FLOOR, BoardMood.calm())));

    StandRuleTest() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("sign").withBaseSpeed(0f));
        this.mob.jumpToDistance(BETWEEN);
    }

    @Test
    void itsPhaseBegunItWindsItselfForwardToTheNextPlaceAndStandsThereAtOnceFreeOfWhatStoppedIt() {
        this.mob.applyEffect(Effect.dazed(LONG, DamageSink.none()));
        boolean dazed = this.mob.hasEffect(EffectKind.DAZED);

        this.halve();
        double stood = this.mob.motion().distance();
        this.clock.tick(TICKS);

        assertThat(dazed).isTrue();
        assertThat(this.stand().isStanding()).isTrue();
        assertThat(stood).isEqualTo(SECOND_PLACE);
        assertThat(this.mob.motion().distance()).isEqualTo(stood);
        assertThat(this.mob.hasEffect(EffectKind.DAZED)).isFalse();
    }

    @Test
    void oneHitFromFullHealthLeavesItAboveTheFloorUntilItStandsAndThenItMayFall() {
        this.clock.tick(1);
        this.hit(HEALTH);
        int before = this.mob.getHealth();

        this.clock.tick(1);
        this.hit(HEALTH);

        assertThat((float) before / this.mob.getMaxHealth()).isGreaterThan(FLOOR);
        assertThat(this.mob.isDead()).isTrue();
    }

    @Test
    void aLaterPhaseSetsItWalkingAgain() {
        this.halve();
        this.hit(HEALTH * 0.3f);
        this.clock.tick(1);
        double at = this.mob.motion().distance();

        this.clock.tick(TICKS);

        assertThat(this.stand().stand()).isInstanceOf(MobStand.Stand.Done.class);
        assertThat(this.mob.motion().distance() - at).isEqualTo(SPEED * TICKS);
    }

    @Test
    void whatAnswersItsStandWhileItIsSilencedWaitsUntilItIsFree() {
        this.mob.applyEffect(Effect.silenced(TICKS, DamageSink.none()));
        this.halve();
        int called = this.calledNow();

        this.clock.tick(2 * TICKS);

        assertThat(this.stand().isStanding()).isTrue();
        assertThat(called).isZero();
        assertThat(this.calledNow()).isEqualTo(1);
    }

    private void halve() {
        this.hit(HEALTH * 0.6f);
        this.clock.tick(1);
    }

    private void hit(float points) {
        this.mob.takeHit(Damage.physical(DamageUnits.ofPoints(points)), AttackProfile.none());
    }

    @Test
    void aPlaceItsLaneDoesNotRunThroughIsTold() {
        ArcLengthPath lane = this.mob.motion().course().orElseThrow();
        Point off = new Point(9, 5);

        assertThat(new StandRule(1, List.of(new Point(18, 0), off), FLOOR).placeOff(lane, CELL)).contains(off);
        assertThat(new StandRule(1, List.of(new Point(18, 0)), FLOOR).placeOff(lane, CELL)).isEmpty();
    }

    private int calledNow() {
        return this.world.enemies().calledBy(this.mob.id()).called();
    }

    private MobStand stand() {
        return this.mob.mechanics().find(MobStand.class).orElseThrow();
    }
}
