package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * A straight lane 1000 long, crossed at 300 and at 700 by a second lane 800 long that dips under it: the stop is at 700,
 * the second crossing, and the second lane passes it 700 along its own way.
 */
class CrossingStopRuleTest {

    private static final int CELL = 40;
    private static final int SPEED = 10;
    private static final int LENGTH = 1000;
    private static final int FIRST = 300;
    private static final int SECOND = 700;
    private static final int STAND = 20;
    private static final int SILENCE = 5;
    private static final int HEALTH = 1000;
    private static final int PRICE = 5;
    private static final int HEIR_HEALTH = 1000;
    private static final float SHIELD_SHARE = 0.5f;
    private static final float FLOOR = 0.25f;
    private static final int LONG = 10_000;
    private static final int CROSSING_ON_SECOND_LANE = 200 + (SECOND - FIRST) + 100;
    private static final int SECOND_LANE = 200 + (SECOND - FIRST) + 200;
    private static final int LIVES = 100;

    private final GameWorld world = crossedLanes();
    private int time;

    @Test
    void itStandsItsWholeStandAtTheCrossingWhereItStopsAndWalksOnPastTheOneBefore() {
        int plain = this.ticksToGo(EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("plain").withBaseSpeed(SPEED)));

        int stopping = this.ticksToGo(this.bearer(1));

        assertThat(stopping - plain).isBetween(STAND - 1, STAND + 1);
    }

    @Test
    void aSquadFromWhereTheCrossingLaneEndsRunsAgainstItThroughTheCrossingAndLeaksWhereItBegins() {
        DefinedEnemyMob bearer = this.bearer(1, CrossingStopRule.From.END, 1);
        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);
        this.tickAll(1);
        DefinedEnemyMob squaddie = this.bodiesOf("squaddie").getFirst();
        double bornToGo = squaddie.distanceToExit();

        this.tickUntil(() -> squaddie.fate() == EnemyInspection.Fate.LEAKED);

        assertThat(bornToGo).isGreaterThan(SECOND_LANE - 2.0 * SPEED);
        assertThat(squaddie.getX()).isEqualTo(FIRST, within(1.0));
        assertThat(squaddie.getY()).isLessThan(SPEED + 1.0);
    }

    @Test
    void aSquadFromWhereTheCrossingLaneBeginsRunsWithItThroughTheCrossing() {
        DefinedEnemyMob bearer = this.bearer(1, CrossingStopRule.From.START, 1);

        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);
        this.tickAll(1);

        assertThat(this.bodiesOf("squaddie")).singleElement()
                .satisfies(squaddie -> assertThat(squaddie.distanceToExit()).isGreaterThan(SECOND_LANE - 2.0 * SPEED));
    }

    @Test
    void aSquadOutOfTheDoorRunsHalfWithTheCrossingLaneAndHalfAgainstIt() {
        DefinedEnemyMob bearer = this.bearer(1, CrossingStopRule.From.DOOR, 2);

        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);
        this.tickAll(1);

        assertThat(this.bodiesOf("squaddie")).extracting(DefinedEnemyMob::distanceToExit).satisfiesExactlyInAnyOrder(
                toGo -> assertThat(toGo).isBetween(SECOND_LANE - CROSSING_ON_SECOND_LANE - 2.0 * SPEED, (double) SECOND_LANE - CROSSING_ON_SECOND_LANE),
                toGo -> assertThat(toGo).isBetween(CROSSING_ON_SECOND_LANE - 2.0 * SPEED, (double) CROSSING_ON_SECOND_LANE));
    }

    @Test
    void whatComesOutOfTheDoorIsPlatedAtOnce() {
        DefinedEnemyMob bearer = this.bearer(1, CrossingStopRule.From.DOOR, 2);

        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);
        this.tickAll(2);

        assertThat(this.bodiesOf("squaddie")).hasSize(2).allMatch(squaddie -> squaddie.hasEffect(EffectKind.SHIELD));
    }

    @Test
    void aSilenceKeepsItsSquadNeitherAwayNorUnplatedButPlatesNone() {
        DefinedEnemyMob bearer = this.bearer(1, CrossingStopRule.From.DOOR, 2);
        bearer.applyEffect(Effect.silenced(LONG, DamageSink.none()));

        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);
        this.tickAll(2);

        assertThat(this.bodiesOf("squaddie")).hasSize(2).noneMatch(squaddie -> squaddie.hasEffect(EffectKind.SHIELD));
    }

    @Test
    void whatHurtsItWhileItStandsOpenIsCarriedIntoItsHeirAndNothingWhileShut() {
        DefinedEnemyMob bearer = this.bearer(1);
        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);

        bearer.doDamage(Damage.physical(points(HEALTH * 0.2f)));
        this.tickUntil(() -> !(stand(bearer) instanceof MobCrossingStops.Stand.Open));
        bearer.doDamage(Damage.physical(points(HEALTH * 0.4f)));
        this.tickAll(3);

        assertThat(this.heir().getMaxHealthPoints()).isEqualTo(Math.round(HEIR_HEALTH * 0.8f));
    }

    @Test
    void itsHeirKeepsTheFloorOfItsHealthHoweverMuchWasCarried() {
        DefinedEnemyMob bearer = this.bearer(1);
        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);

        bearer.doDamage(Damage.physical(points(HEALTH * 0.9f)));
        this.tickAll(3);

        assertThat(this.heir().getMaxHealthPoints()).isEqualTo(Math.round(HEIR_HEALTH * FLOOR));
    }

    @Test
    void emptiedBeforeACrossingItGivesWayThereToAWholeHeir() {
        DefinedEnemyMob bearer = this.bearer(1);

        bearer.doDamage(Damage.physical(points(HEALTH * 0.6f)));
        this.tickUntil(() -> !this.bodiesOf("heir").isEmpty());

        assertThat(this.heir().getMaxHealthPoints()).isEqualTo(HEIR_HEALTH);
        assertThat(this.heir().getX()).isBetween((double) FIRST, (double) FIRST + 2 * SPEED);
    }

    @Test
    void givingWayIsItsKillAndPaysItsBounty() {
        DefinedEnemyMob bearer = this.bearer(1);
        int before = this.world.economy().getCredits();

        bearer.doDamage(Damage.physical(points(HEALTH * 0.6f)));
        this.tickUntil(() -> !this.bodiesOf("heir").isEmpty());

        assertThat(bearer.fate()).isEqualTo(EnemyInspection.Fate.KILLED);
        assertThat(this.world.economy().getCredits() - before).isEqualTo(PRICE);
    }

    @Test
    void emptiedPastTheLastCrossingItGivesWayAtOnce() {
        DefinedEnemyMob bearer = this.bearer(5);
        this.tickUntil(() -> bearer.getX() >= SECOND + 100);
        double at = bearer.getX();

        bearer.doDamage(Damage.physical(points(HEALTH * 0.6f)));
        this.tickUntil(() -> !this.bodiesOf("heir").isEmpty());

        assertThat(this.heir().getX()).isBetween(at, at + 2 * SPEED);
    }

    @Test
    void killedAtOnceFromAboveHalfItLeavesWhereItFellAnHeirLessWhatItCarried() {
        DefinedEnemyMob bearer = this.bearer(1);
        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);
        bearer.doDamage(Damage.physical(points(HEALTH * 0.2f)));
        this.tickUntil(() -> !(stand(bearer) instanceof MobCrossingStops.Stand.Open));

        bearer.doDamage(Damage.physical(points(HEALTH * 2f)));
        this.tickAll(2);

        assertThat(this.heir().getMaxHealthPoints()).isEqualTo(Math.round(HEIR_HEALTH * 0.8f));
        assertThat(this.heir().getX()).isBetween(bearer.getX(), bearer.getX() + 2 * SPEED);
    }

    @Test
    void aSilenceAtTheCrossingWhereItGivesWayDoesNotKeepItFromIt() {
        DefinedEnemyMob bearer = this.bearer(1);
        bearer.doDamage(Damage.physical(points(HEALTH * 0.6f)));

        bearer.applyEffect(Effect.silenced(LONG, DamageSink.none()));
        this.tickUntil(() -> bearer.getX() >= FIRST + 3 * SPEED);

        assertThat(this.bodiesOf("heir")).hasSize(1);
    }

    @Test
    void aFreezeOrASilenceDuringAStopDoesNotEndIt() {
        int plain = this.ticksToGo(EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("plain").withBaseSpeed(SPEED)));
        int born = this.time;
        DefinedEnemyMob bearer = this.bearer(1);
        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);

        bearer.applyEffect(Effect.freeze(2, DamageSink.none()));
        bearer.applyEffect(Effect.silenced(2, DamageSink.none()));
        this.ticksToGo(bearer);
        int stopping = this.time - born;

        assertThat(stopping - plain).isGreaterThanOrEqualTo(STAND - 1);
    }

    @Test
    void anEnemyAtTheOpenCrossingGainsAShieldOfItsOwnHealthOnceAStop() {
        DefinedEnemyMob comer = this.standingOnTheCrossingLane();
        DefinedEnemyMob bearer = this.bearer(1);
        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);
        this.tickAll(1);
        boolean shielded = comer.hasEffect(EffectKind.SHIELD);

        comer.doDamage(Damage.physical(points(HEALTH * SHIELD_SHARE + 1)));
        this.tickAll(2);

        assertThat(shielded).isTrue();
        assertThat(comer.hasEffect(EffectKind.SHIELD)).isFalse();
        assertThat(comer.getHealthFraction()).isLessThan(1f);
    }

    @Test
    void whileSilencedItPlatesNobodyAndOnceFreeItPlatesAgain() {
        DefinedEnemyMob bearer = this.bearer(1);
        this.tickUntil(() -> stand(bearer) instanceof MobCrossingStops.Stand.Open);
        bearer.applyEffect(Effect.silenced(SILENCE, DamageSink.none()));
        DefinedEnemyMob comer = this.standingOnTheCrossingLane();

        this.tickAll(2);
        boolean shieldedWhileSilenced = comer.hasEffect(EffectKind.SHIELD);
        this.tickAll(SILENCE);

        assertThat(shieldedWhileSilenced).isFalse();
        assertThat(comer.hasEffect(EffectKind.SHIELD)).isTrue();
    }

    private static GameWorld crossedLanes() {
        GameWorld world = WorldFixtures.newWorld();
        world.installLevel(LevelFixtures.lanes(CELL, new Path(List.of(new Vec2(0, 100), new Vec2(LENGTH, 100))),
                new Path(List.of(new Vec2(FIRST, 0), new Vec2(FIRST, 200), new Vec2(SECOND, 200), new Vec2(SECOND, 0)))));
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("heir").withHealthAndPrice(HEIR_HEALTH, 5));
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("squaddie").withBaseSpeed(SPEED));
        world.economy().startEconomy(0, LIVES);
        return world;
    }

    /** One that stops from crossing {@code firstStop} on, with no squad, and gives way to an heir once below half its health. */
    private DefinedEnemyMob bearer(int firstStop) {
        return this.bearer(new CrossingStopRule.Stops(firstStop, STAND));
    }

    /** One that stops from crossing {@code firstStop} on, its first stop bringing {@code members} squaddies {@code from} there. */
    private DefinedEnemyMob bearer(int firstStop, CrossingStopRule.From from, int members) {
        return this.bearer(new CrossingStopRule.Stops(firstStop, STAND, List.of(
                new CrossingStopRule.StopSquad(new SquadAction("squaddie", Rank.GRUNT, members, 0.1f, 0), from))));
    }

    private DefinedEnemyMob bearer(CrossingStopRule.Stops stops) {
        CrossingStopRule rule = new CrossingStopRule(stops, 1, new CrossingStopRule.Plating(1f, SHIELD_SHARE), FLOOR);
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("bearer").withHealthAndPrice(HEALTH, PRICE).withBaseSpeed(SPEED)
                .withMechanics(List.of(rule))
                .withAbilities(List.of(new Ability(AbilityTerm.REFORGE, new OnDeathTrigger(), new SpawnEnemiesAction("heir", 1, false))))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())));
    }

    /** One that stands still on the second lane where it crosses the first the second time, with the bearer's health. */
    private DefinedEnemyMob standingOnTheCrossingLane() {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("comer").withHealthAndPrice(HEALTH, 0).withBaseSpeed(0f);
        DefinedEnemyMob comer = new DefinedEnemyMob(definition, this.world,
                SpawnParameters.atSlot(0, definition.baseSpeed(), HEALTH, 0, 1), Rank.GRUNT);
        comer.jumpToDistance(CROSSING_ON_SECOND_LANE);
        this.world.enemies().add(comer);
        return comer;
    }

    private static MobCrossingStops.Stand stand(DefinedEnemyMob mob) {
        return mob.mechanics().find(MobCrossingStops.class).map(MobCrossingStops::stand).orElseThrow();
    }

    private DefinedEnemyMob heir() {
        return this.bodiesOf("heir").stream().findFirst().orElseThrow();
    }

    private List<DefinedEnemyMob> bodiesOf(String id) {
        return Arrays.stream(this.world.enemies().getEnemies()).map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(body -> body.definition().id().equals(id)).toList();
    }

    private static int points(float points) {
        return Math.round(points * 100);
    }

    private void tickAll(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.time++;
            EnemyFixtures.tickEnemies(this.world, this.time, this.time);
        }
    }

    private void tickUntil(BooleanSupplier done) {
        int from = this.time;
        while (!done.getAsBoolean() && this.time - from < LONG) {
            this.tickAll(1);
        }
    }

    /** @return how many ticks it took to be gone, leaked or dead */
    private int ticksToGo(DefinedEnemyMob mob) {
        int from = this.time;
        this.tickUntil(mob::isDead);
        return this.time - from;
    }
}
