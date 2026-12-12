package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.path.Lane;
import td.path.Path;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Three straight lanes side by side, each from x 0 to x 1000; the caller stands still at the start of the first. */
class PackCallRuleTest {

    private static final int CELL = 40;
    private static final int LENGTH = 1000;
    private static final int PERIOD = 40;
    private static final int HEALTH = 1000;
    private static final int KIND_HEALTH = 300;
    private static final int KIND_BOUNTY = 7;

    private final GameWorld world = threeLanes();
    private int time;

    @Test
    void itCallsTheNextPackEachTimeWhereTheNextLaneBeginsAndTheFirstAgainAfterTheLast() {
        DefinedEnemyMob caller = this.caller();
        this.intoItsLastPhase(caller);

        this.tickAll(3 * PERIOD);

        assertThat(this.called()).extracting(mob -> mob.definition().id(), DefinedEnemyMob::pathIndex)
                .containsExactly(tuple("lone", 1), tuple("pair", 2), tuple("pair", 2), tuple("lone", 0));
    }

    @Test
    void itCallsNoneBeforeItsPhaseNorOnceItIsDead() {
        DefinedEnemyMob caller = this.caller();
        this.tickAll(2 * PERIOD);
        int beforeItsPhase = this.called().size();
        this.intoItsLastPhase(caller);
        this.tickAll(PERIOD);
        int inIt = this.called().size();

        caller.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.tickAll(3 * PERIOD);

        assertThat(beforeItsPhase).isZero();
        assertThat(this.called()).hasSize(inIt);
    }

    @Test
    void aPackStepsOnWhereItsLaneBeginsAsTheLaneRunsNow() {
        DefinedEnemyMob caller = this.caller();
        this.intoItsLastPhase(caller);
        this.world.changeEveryLane(Lane::turned);

        this.tickAll(PERIOD);
        DefinedEnemyMob first = this.called().getFirst();
        this.tickAll(SquadAction.ofTheirKind("lone", Rank.GRUNT, 1).warnedTicks() + 1);

        assertThat(first.getX()).isGreaterThan(LENGTH - CELL);
        assertThat(first.distanceToExit()).isGreaterThan(LENGTH - CELL);
    }

    @Test
    void whatItCallsHasTheHealthOfItsKindAndPaysNothing() {
        DefinedEnemyMob caller = this.caller();
        this.intoItsLastPhase(caller);
        this.tickAll(PERIOD + SquadAction.ofTheirKind("lone", Rank.GRUNT, 1).warnedTicks() + 1);
        DefinedEnemyMob lone = this.called().getFirst();
        int before = this.world.economy().getCredits();

        lone.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.tickAll(1);

        assertThat(lone.getMaxHealthPoints()).isEqualTo(KIND_HEALTH);
        assertThat(lone.wasKilled()).isTrue();
        assertThat(this.world.economy().getCredits()).isEqualTo(before);
    }

    private static GameWorld threeLanes() {
        GameWorld world = WorldFixtures.newWorld();
        world.installLevel(LevelFixtures.lanes(CELL, lane(100), lane(300), lane(500)));
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("lone").withHealthAndPrice(KIND_HEALTH, KIND_BOUNTY));
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("pair").withHealthAndPrice(KIND_HEALTH, KIND_BOUNTY));
        world.economy().startEconomy(0, 100);
        return world;
    }

    private static Path lane(int y) {
        return new Path(List.of(new Vec2(0, y), new Vec2(LENGTH, y)));
    }

    /** One that calls a lone body, then a pair, every period of its second phase, which begins at half its health. */
    private DefinedEnemyMob caller() {
        PackCallRule rule = new PackCallRule(List.of(
                List.of(SquadAction.ofTheirKind("lone", Rank.GRUNT, 1)),
                List.of(SquadAction.ofTheirKind("pair", Rank.GRUNT, 2))));
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller").withHealthAndPrice(HEALTH, 0).withBaseSpeed(0f)
                .withMechanics(List.of(rule))
                .withAbilities(List.of(new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(PERIOD), new MechanicAction(rule))
                        .inPhases(PhaseSpan.from(1))))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())));
    }

    private void intoItsLastPhase(DefinedEnemyMob caller) {
        caller.doDamage(Damage.physical(Math.round(HEALTH * 0.6f * 100)));
        this.tickAll(1);
    }

    /** Those the caller called, as they came. */
    private List<DefinedEnemyMob> called() {
        return Arrays.stream(this.world.enemies().getEnemies()).map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(body -> !body.definition().id().equals("caller")).toList();
    }

    private void tickAll(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.time++;
            EnemyFixtures.tickEnemies(this.world, this.time, this.time);
        }
    }
}
