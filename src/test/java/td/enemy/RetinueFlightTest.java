package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.SealTemplate;
import td.enemy.MobMoments.Moment;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.world.GameWorld;
import td.zone.ZoneKind;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * A caller on the way back of a lane out and back, sealing itself, and the body of its retinue it called, still on the
 * way out where it is out of feeding reach.
 */
class RetinueFlightTest {

    private static final float REACH_CELLS = 2f;
    private static final float FIRST_CELLS = 1f;
    private static final float FLIES = 20f;
    private static final float KIN_SPEED = 2f;
    private static final double CALLER_AT = 1900;
    private static final int ENTERED = 20;
    private static final int FLOWN = 40;

    private final GameWorld world = onLaneOutAndBack();
    private final EnemyClock clock = EnemyClock.over(this.world);
    private final DefinedEnemyMob caller;

    RetinueFlightTest() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("kin").withBaseSpeed(KIN_SPEED));
        this.caller = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller").withHealthAndPrice(10_000, 1)
                .withBaseSpeed(0f)
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.dark(Darkness.BLACK))
                        .thenAtMoment(Moment.HATCHED, BoardMood.calm()))
                .withMechanics(List.of(new SealRule(new SealTemplate(200), List.of(1), new SealRule.Shell(0.5f, 1f, 0f),
                                new SealRule.Feeding(new SealRule.Kin("kin", "Kin", FLIES), REACH_CELLS, 4, 0.04f)),
                        new AttendRule("kin", new RetinuePlaces.File(FIRST_CELLS, 0.5f))))
                .withAbilities(List.of(new Ability(AbilityTerm.RETINUE, new OnceTrigger(1),
                        MarchAction.of("kin", List.of(Rank.GRUNT), 1, 1)))));
        this.caller.jumpToDistance(CALLER_AT);
    }

    @Test
    void asItSealsItsAttendantOutOfReachFliesAlongAStraightCutAndStopsAtItsSlotWithinReach() {
        DefinedEnemyMob kin = this.enteredKin();
        Vec2 tookOff = new Vec2(kin.getX(), kin.getY());

        this.seal();
        this.clock.tick(2);
        Vec2 onTheWay = new Vec2(kin.getX(), kin.getY());
        this.clock.tick(FLOWN);
        Vec2 landed = new Vec2(kin.getX(), kin.getY());
        this.clock.tick(FLOWN);

        assertThat(offTheLine(tookOff, landed, onTheWay)).isCloseTo(0.0, within(1e-6));
        assertThat(onTheWay).isNotEqualTo(tookOff).isNotEqualTo(landed);
        assertThat(kin.distanceToExit() - this.caller.distanceToExit())
                .isCloseTo((double) FIRST_CELLS * BoardFixtures.SCALE, within((double) KIN_SPEED));
        assertThat(Math.hypot(kin.getX() - this.caller.getX(), kin.getY() - this.caller.getY()))
                .isLessThanOrEqualTo(REACH_CELLS * BoardFixtures.SCALE);
        assertThat(new Vec2(kin.getX(), kin.getY())).isEqualTo(landed);
    }

    @Test
    void aFlierIsAirborneWhileItFliesAndNotOnceItHasLanded() {
        DefinedEnemyMob kin = this.enteredKin();
        boolean airborneBefore = !kin.standsOn(ZoneKind.BURNING_GROUND);

        this.seal();
        boolean airborneInFlight = !kin.standsOn(ZoneKind.BURNING_GROUND) && !kin.heldBy(ZoneKind.TAR);
        this.clock.tick(FLOWN);

        assertThat(airborneBefore).isFalse();
        assertThat(airborneInFlight).isTrue();
        assertThat(kin.standsOn(ZoneKind.BURNING_GROUND)).isTrue();
    }

    @Test
    void anAttendantAlreadyWithinReachWalksOn() {
        this.caller.jumpToDistance(ENTERED * KIN_SPEED + (FIRST_CELLS + REACH_CELLS) / 2 * BoardFixtures.SCALE);
        DefinedEnemyMob kin = this.enteredKin();
        double at = kin.motion().distance();

        this.seal();
        this.clock.tick(1);

        assertThat(kin.motion().isFlying()).isFalse();
        assertThat(kin.motion().distance() - at).isCloseTo(2 * KIN_SPEED, within(1e-3));
    }

    private DefinedEnemyMob enteredKin() {
        this.clock.tick(ENTERED);
        return this.caller.life().calledBodies().getFirst();
    }

    /** Wounds it past its mark, and it seals itself on the next tick. */
    private void seal() {
        this.caller.doDamage(Damage.physical(this.caller.getHealth() - DamageUnits.ofPoints(this.caller.getMaxHealthPoints() * 0.4f)));
        this.clock.tick(1);
    }

    /** How far {@code point} lies off the straight line through {@code from} and {@code to}. */
    private static double offTheLine(Vec2 from, Vec2 to, Vec2 point) {
        double dx = to.x() - from.x();
        double dy = to.y() - from.y();
        return Math.abs(dx * (point.y() - from.y()) - dy * (point.x() - from.x())) / Math.hypot(dx, dy);
    }

    private static GameWorld onLaneOutAndBack() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.setPath(new Path(List.of(new Vec2(0, 100), new Vec2(1000, 100), new Vec2(1000, 200), new Vec2(0, 200))));
        world.economy().startEconomy(0, 100);
        return world;
    }
}
