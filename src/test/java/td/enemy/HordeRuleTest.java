package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Point;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A straight lane 1000 long, crossed at 700 by a second lane that comes down from above and passes the crossing 100
 * along its own way; a mob whose second phase begins at half its health stands at the crossing and brings forth a wave
 * of an odd count every so often.
 */
class HordeRuleTest {

    private static final int CELL = 40;
    private static final float SPEED = 10f;
    private static final int HEALTH = 1000;
    private static final double CROSSING = 700;
    private static final double CROSSING_ON_SECOND_LANE = 100;
    private static final int MEMBERS = 3;
    private static final int EVERY = 20;
    private static final int WALK_ON = 15;
    private static final int LONG = 100;
    private static final int WIND_UP = 30;

    private final GameWorld world = crossedLanes();
    private final DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller")
            .withHealthAndPrice(HEALTH, 0).withBaseSpeed(SPEED)
            .withMechanics(List.of(new StandRule(1, List.of(new Point(17, 2)), 0.25f),
                    new HordeRule(List.of(List.of(new SquadAction("horde", Rank.GRUNT, MEMBERS, Optional.empty(), 0))), EVERY)))
            .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()).thenAtHealth(0.25f, BoardMood.calm())),
            Rank.BOSS);
    private int time;

    HordeRuleTest() {
        this.caller.jumpToDistance(CROSSING - 100);
    }

    @Test
    void eachWaveIsSharedEvenlyOverBothLanesOfTheCrossingAndBornThereTheOddOneOutOnEachInTurn() {
        this.halve();
        this.tick(WALK_ON);
        List<DefinedEnemyMob> first = this.horde();

        this.tick(EVERY);

        List<DefinedEnemyMob> both = this.horde();
        assertThat(first).hasSize(MEMBERS);
        assertThat(this.onLane(first, 0)).isBetween(MEMBERS / 2, MEMBERS / 2 + 1);
        assertThat(this.onLane(both, 0)).isEqualTo(MEMBERS);
        assertThat(this.onLane(both, 1)).isEqualTo(MEMBERS);
        assertThat(first).allSatisfy(body -> assertThat(body.motion().distance())
                .isBetween(body.pathIndex() == 0 ? CROSSING - CELL : CROSSING_ON_SECOND_LANE - CELL,
                        body.pathIndex() == 0 ? CROSSING + CELL : CROSSING_ON_SECOND_LANE + CELL));
    }

    @Test
    void theNextWaveComesThoughItIsFrozenDazedAndSilenced() {
        this.halve();
        this.tick(WALK_ON);
        this.caller.applyEffect(Effect.freeze(LONG, DamageSink.none()));
        this.caller.applyEffect(Effect.dazed(LONG, DamageSink.none()));
        this.caller.applyEffect(Effect.silenced(LONG, DamageSink.none()));

        this.tick(EVERY);

        assertThat(this.horde()).hasSize(2 * MEMBERS);
    }

    @Test
    void noneComesBeforeItStandsNorOnTheTickItStoodButTheFirstWaveComesTheTickAfter() {
        this.tick(WALK_ON);
        int beforeItsPhase = this.horde().size();
        this.halve();
        int asItStood = this.horde().size();

        this.tick(1);

        assertThat(beforeItsPhase).isZero();
        assertThat(asItStood).isZero();
        assertThat(this.horde()).hasSize(MEMBERS);
    }

    @Test
    void asTheStandEndsTheWaveThenDueComesOnceMoreOnTheTickAfterAndNoMoreFollow() {
        this.halve();
        this.tick(1);
        this.hit(HEALTH * 0.2f);
        this.tick(1);
        int asItWalks = this.horde().size();
        this.tick(1);
        int parted = this.horde().size();

        this.tick(2 * EVERY);

        assertThat(asItWalks).isEqualTo(MEMBERS);
        assertThat(parted).isEqualTo(2 * MEMBERS);
        assertThat(this.horde()).hasSize(2 * MEMBERS);
    }

    @Test
    void theWaveDueWaitsWhileItWindsUpATurnOfTimeAndComesOnceTheTurnHasLanded() {
        DefinedEnemyMob turner = this.caller(List.of(new Ability(AbilityTerm.TURN_BACK_TIME, new PeriodicTrigger(3 * EVERY),
                TurnBackTimeAction.regular(1)).withCast(CastTime.focused(WIND_UP)).inPhases(PhaseSpan.between(1, 1))), List.of());
        this.halve(turner);
        this.tick(3 * EVERY + 5);
        int whileItWindsUp = this.horde().size();

        this.tick(WIND_UP);

        assertThat(whileItWindsUp).isEqualTo(3 * MEMBERS);
        assertThat(this.horde()).hasSize(4 * MEMBERS);
    }

    @Test
    void aBodyOfTheWaveThatPartsOnALaneTurnedOverLeaksAtWhatWasItsEntrance() {
        LaneTurnRule glass = new LaneTurnRule(0f);
        DefinedEnemyMob turner = this.caller(List.of(new Ability(AbilityTerm.TURN_THE_GLASS, new PhaseBeganTrigger(2),
                new MechanicAction(glass))), List.of(glass));
        this.halve(turner);
        this.tick(1);
        List<DefinedEnemyMob> stood = this.horde();
        this.hit(turner, HEALTH * 0.2f);
        this.tick(2);
        List<DefinedEnemyMob> parted = this.horde().stream().filter(body -> body.pathIndex() == 1 && !stood.contains(body)).toList();

        this.tick(2 * (int) CROSSING_ON_SECOND_LANE);

        assertThat(parted).isNotEmpty().allSatisfy(body -> assertThat(body.fate()).isEqualTo(EnemyInspection.Fate.LEAKED));
    }

    private DefinedEnemyMob caller(List<Ability> abilities, List<EnemyMechanic> more) {
        this.world.enemies().remove(this.caller);
        List<EnemyMechanic> mechanics = new ArrayList<>(List.of(new StandRule(1, List.of(new Point(17, 2)), 0.25f),
                new HordeRule(List.of(List.of(new SquadAction("horde", Rank.GRUNT, MEMBERS, Optional.empty(), 0))), EVERY)));
        mechanics.addAll(more);
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("turner")
                .withHealthAndPrice(HEALTH, 0).withBaseSpeed(SPEED).withMechanics(mechanics).withAbilities(abilities)
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()).thenAtHealth(0.25f, BoardMood.calm())),
                Rank.BOSS);
        mob.jumpToDistance(CROSSING - 100);
        return mob;
    }

    private void halve(DefinedEnemyMob mob) {
        this.hit(mob, HEALTH * 0.6f);
        this.tick(1);
    }

    private void hit(DefinedEnemyMob mob, float points) {
        mob.takeHit(Damage.physical(Math.round(points * 100)), AttackProfile.none());
    }

    private void halve() {
        this.hit(HEALTH * 0.6f);
        this.tick(1);
    }

    private void hit(float points) {
        this.caller.takeHit(Damage.physical(Math.round(points * 100)), AttackProfile.none());
    }

    private List<DefinedEnemyMob> horde() {
        return Arrays.stream(this.world.enemies().getEnemies()).map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(mob -> mob.definition().id().equals("horde")).toList();
    }

    private int onLane(List<DefinedEnemyMob> bodies, int lane) {
        return (int) bodies.stream().filter(body -> body.pathIndex() == lane).count();
    }

    private void tick(int ticks) {
        EnemyFixtures.tickEnemies(this.world, this.time + 1, this.time + ticks);
        this.time += ticks;
    }

    private static GameWorld crossedLanes() {
        GameWorld world = WorldFixtures.newWorld();
        world.installLevel(LevelFixtures.lanes(CELL, new Path(List.of(new Vec2(0, 100), new Vec2(1000, 100))),
                new Path(List.of(new Vec2(CROSSING, 0), new Vec2(CROSSING, 1000)))));
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("horde").withBaseSpeed(1f));
        world.economy().startEconomy(0, 100);
        return world;
    }
}
