package td.enemy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.board.BoardMood;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.util.GameStartupException;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/** A caller that walks onto the board from off its edge with an escort of two ahead of it and two behind. */
class EscortRuleTest {

    private static final float SPEED = 2f;
    private static final List<Float> POSTS = List.of(2f, 1f, -1f, -2f);
    private static final int GUARDS = POSTS.size();
    private static final int HIT = 1000;
    private static final int FULL_POINTS = 10_000;
    private static final float HEALTH_SHARE = 0.05f;
    private static final int ENTERED = 10;
    private static final int HELD = 30;
    private static final int LONG = 200;
    private static final double CELL = BoardFixtures.SCALE;
    private static final double A_TICKS_WALK = SPEED + 1e-3;

    private final GameWorld world = onLaneFromOffTheBoard(1000);
    private final EnemyClock clock = EnemyClock.over(this.world);
    private final DefinedEnemyMob caller = this.enters();

    @Test
    void itCallsItsEscortOnceAsSoonAsTheLastOfThemStandsWholeOnTheBoard() {
        double radius = this.caller.definition().archetype().radiusOn(BoardFixtures.SCALE, Rank.GRUNT);

        this.untilCalled();
        double last = this.bodies().getLast().getX();
        this.clock.tick(LONG);

        assertThat(last - radius).isBetween(0.0, 2 * A_TICKS_WALK);
        assertThat(this.bodies()).hasSize(GUARDS);
    }

    @Test
    void eachComesAtItsPostWithItsShareOfTheCallersFullHealth() {
        this.untilCalled();

        this.assertEachAtItsPost();
        assertThat(this.bodies()).allMatch(body -> body.getMaxHealthPoints() == Math.round(FULL_POINTS * HEALTH_SHARE))
                .allMatch(body -> body.getBounty() == 0);
    }

    @Test
    void allKeepTheirPostsWhileTheCallerWalksStandsAndWalksOn() {
        this.untilCalled();

        this.clock.tick(LONG);
        this.assertEachAtItsPost();
        this.hold(this.caller);
        this.clock.tick(HELD / 2);
        this.assertEachAtItsPost();
        this.clock.tick(LONG);
        this.assertEachAtItsPost();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void oneLeftBehindComesBackToItsPostAndKeepsThePaceFromThere(int post) {
        this.untilCalled();
        DefinedEnemyMob body = this.bodies().get(post);

        this.hold(body);
        this.clock.tick(HELD / 2);
        double missed = this.offItsPost(post);
        this.clock.tick(HELD / 2 + 2 * HELD);
        this.assertEachAtItsPost();
        this.clock.tick(LONG);
        this.assertEachAtItsPost();

        assertThat(missed).isGreaterThan(CELL / 2);
    }

    @Test
    void aSlowedOneIsLeftBehindUntilItIsFree() {
        this.untilCalled();

        this.bodies().getFirst().applyEffect(Effect.chill(0.5f, LONG, DamageSink.none()));
        this.clock.tick(HELD);
        double missed = this.offItsPost(0);
        this.clock.tick(HELD);
        double missedLater = this.offItsPost(0);
        this.clock.tick(3 * LONG);

        assertThat(missedLater).isGreaterThan(missed).isGreaterThan(CELL / 2);
        this.assertEachAtItsPost();
    }

    @Test
    void thePostOfOneThatFallsStaysEmpty() {
        this.untilCalled();

        kill(this.bodies().get(1));
        kill(this.bodies().get(2));
        this.clock.tick(LONG);

        assertThat(this.offItsPost(0)).isLessThanOrEqualTo(A_TICKS_WALK);
        assertThat(this.offItsPost(3)).isLessThanOrEqualTo(A_TICKS_WALK);
    }

    @Test
    void itsShieldHoldsBeforeItCallsAndEachThatLivesAddsToItUntilTheLastIsGone() {
        this.clock.tick(ENTERED);
        Damage alone = this.taken();
        this.untilCalled();
        Damage withAll = this.taken();

        assertThat(alone).isEqualTo(Damage.physical(HIT * 60 / 100));
        assertThat(withAll).isEqualTo(Damage.physical(HIT * 20 / 100));
        for (int gone = 1; gone < GUARDS; gone++) {
            kill(this.bodies().get(gone - 1));
            this.clock.tick(1);
            assertThat(this.taken()).isEqualTo(Damage.physical(HIT * (20 + 10 * gone) / 100));
        }
        kill(this.bodies().getLast());
        this.clock.tick(1);
        assertThat(this.taken()).isEqualTo(Damage.physical(HIT));
    }

    @Test
    void trueDamageGoesPastItsShield() {
        this.clock.tick(ENTERED);

        Damage landed = this.caller.doDamage(Damage.trueDamage(DamageType.PHYSICAL, HIT));

        assertThat(landed.amount()).isEqualTo(HIT);
    }

    @Test
    void damageOverTimeIsHeldOffAsMuchAsAnyHit() {
        this.clock.tick(ENTERED);

        Damage magic = this.caller.takeHit(Damage.magic(HIT), AttackProfile.none().asPeriodic()).landed();
        Damage physical = this.caller.takeHit(Damage.physical(HIT), AttackProfile.none().asPeriodic()).landed();

        assertThat(magic).isEqualTo(Damage.magic(HIT * 60 / 100));
        assertThat(physical).isEqualTo(Damage.physical(HIT * 60 / 100));
    }

    @Test
    void itsFirstPhaseEndsOnceTheLastIsGoneKilledOrGotThrough() {
        this.untilCalled();
        this.bodies().stream().skip(1).forEach(EscortRuleTest::kill);
        this.clock.tick(1);
        int before = this.caller.stats().phase();

        double end = this.caller.motion().course().orElseThrow().totalLength();
        this.caller.jumpToDistance(end - POSTS.getFirst() * CELL - SPEED);
        this.bodies().getFirst().jumpToDistance(end - SPEED);
        this.clock.tick(ENTERED);

        assertThat(before).isZero();
        assertThat(this.bodies().getFirst().fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(this.caller.stats().phase()).isEqualTo(1);
        assertThat(this.taken()).isEqualTo(Damage.physical(HIT));
    }

    @Test
    void nothingThatHoldsTheCallerOnceItHasRoomKeepsItsEscortOff() {
        this.caller.jumpToDistance(this.placeOfCalling() + SPEED);
        this.hold(this.caller);
        this.caller.applyEffect(Effect.silenced(HELD, DamageSink.none()));

        this.clock.tick(1);

        assertThat(this.bodies()).hasSize(GUARDS);
    }

    @Test
    void thoseLeftOnceTheCallerFallsWalkOnAtTheirOwnPace() {
        this.untilCalled();
        this.clock.tick(HELD);
        kill(this.caller);
        this.clock.tick(2);
        List<Double> from = this.bodies().stream().map(body -> body.motion().distance()).toList();

        this.clock.tick(HELD);

        for (int i = 0; i < GUARDS; i++) {
            assertThat(this.bodies().get(i).motion().distance() - from.get(i)).isCloseTo(SPEED * HELD, within(1e-3));
        }
    }

    @Test
    void anEscortNoneOfWhomWalkWithTheCallerIsRejected() {
        EnemyDefinition noPosts = definition().withMechanics(List.of(escort()));

        assertThatThrownBy(() -> new EnemyCatalog().register(noPosts)).isInstanceOf(GameStartupException.class);
    }

    /** Where the last post is whole on the board: half a cell of lane lies off it, and the post two cells behind. */
    private double placeOfCalling() {
        return CELL / 2 + 2 * CELL + this.caller.definition().archetype().radiusOn(BoardFixtures.SCALE, Rank.GRUNT);
    }

    private void untilCalled() {
        for (int i = 0; i < LONG && this.bodies().isEmpty(); i++) {
            this.clock.tick(1);
        }
    }

    private List<DefinedEnemyMob> bodies() {
        return this.caller.life().calledBodies();
    }

    private void assertEachAtItsPost() {
        for (int i = 0; i < GUARDS; i++) {
            assertThat(this.offItsPost(i)).as("post " + i).isLessThanOrEqualTo(A_TICKS_WALK);
        }
    }

    private double offItsPost(int post) {
        double place = this.caller.motion().distance() + POSTS.get(post) * CELL;
        return Math.abs(place - this.bodies().get(post).motion().distance());
    }

    private void hold(DefinedEnemyMob body) {
        body.applyEffect(Effect.dazed(HELD, DamageSink.none()));
    }

    private Damage taken() {
        return this.caller.takeHit(Damage.physical(HIT), AttackProfile.none()).landed();
    }

    private static void kill(DefinedEnemyMob body) {
        body.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
    }

    private DefinedEnemyMob enters() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("guard").withBaseSpeed(SPEED));
        return EnemyFixtures.liveMob(this.world, definition());
    }

    private static EnemyDefinition definition() {
        return EnemyFixtures.simpleDefinition("caller").withHealthAndPrice(FULL_POINTS, 1).withBaseSpeed(SPEED)
                .withPhases(Phases.startingIn(BoardMood.calm()).thenOnceCalledGone(BoardMood.calm()))
                .withMechanics(List.of(escort(), new AttendRule("guard", new RetinuePlaces.Posts(POSTS, 2f))));
    }

    private static EscortRule escort() {
        return new EscortRule(new SpawnEnemiesAction("guard", new AbilitySpawnShape(GUARDS, 0.0).withCastersHealth(HEALTH_SHARE).unpaid(),
                false), 0.4f, 0.1f);
    }

    private static GameWorld onLaneFromOffTheBoard(double length) {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.setPath(new Path(List.of(new Vec2(-CELL / 2, 100), new Vec2(length * CELL, 100))));
        world.economy().startEconomy(0, 100);
        return world;
    }
}
