package td.enemy;

import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Time turned back for the whole board: where every enemy stands after it, its health, and who stands again. */
class TurnBackTimeTest {

    private static final int WINDOW = 20;
    private static final int TURN = 3 * WINDOW;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    /** Listed after the enemies of the test, so each has walked as far as the keeper on the tick it turns time. */
    private DefinedEnemyMob keeper() {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("keeper").withAbilities(List.of(
                new Ability(AbilityTerm.TURN_BACK_TIME, new PeriodicTrigger(TURN), new TurnBackTimeAction(WINDOW)))), Rank.BOSS);
    }

    private DefinedEnemyMob walker() {
        return EnemyFixtures.plainMob(this.world, 100, 7);
    }

    private double lane() {
        return EnemyFixtures.plainMob(WorldFixtures.newWorldOnStraightPath(), 1, 0).distanceToExit();
    }

    private List<DefinedEnemyMob> risen(DefinedEnemyMob... before) {
        List<DefinedEnemyMob> known = List.of(before);
        return Arrays.stream(this.world.enemies().getEnemies()).map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(mob -> !known.contains(mob)).toList();
    }

    @Test
    void everyEnemyButTheCasterStandsWhereItStoodAsTheWindowBegan() {
        DefinedEnemyMob walker = this.walker();
        DefinedEnemyMob keeper = this.keeper();
        double startWalker = walker.distanceToExit();
        double startKeeper = keeper.distanceToExit();

        EnemyFixtures.tickEnemies(this.world, 1, TURN);

        assertThat(walker.distanceToExit()).isCloseTo(startWalker - walker.getSpeed() * (TURN - WINDOW), within());
        assertThat(keeper.distanceToExit()).isCloseTo(startKeeper - keeper.getSpeed() * TURN, within());
    }

    @Test
    void oneThatEnteredWithinTheWindowGoesBackToWhereItEnteredAndNoFurther() {
        EnemyDefinition late = EnemyFixtures.simpleDefinition("late");
        DefinedEnemyMob walker = new DefinedEnemyMob(late, this.world,
                SpawnParameters.afterTicks(TURN - WINDOW / 2.0, late.baseHealth(), late.price(), 1f, 1f, new Vec2(0, 0), 0),
                Rank.GRUNT);
        this.world.enemies().add(walker);
        this.keeper();
        double start = walker.distanceToExit();

        EnemyFixtures.tickEnemies(this.world, 1, TURN);

        assertThat(walker.distanceToExit()).isCloseTo(start, within());
    }

    @Test
    void anotherBossIsNeitherMovedNorHealed() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss"), Rank.BOSS);
        this.keeper();
        double start = boss.distanceToExit();
        int full = boss.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 1);
        boss.doDamage(Damage.physical(full / 2));

        EnemyFixtures.tickEnemies(this.world, TURN, TURN);

        assertThat(boss.distanceToExit()).isCloseTo(start - boss.getSpeed() * TURN, within());
        assertThat(boss.getHealth()).isEqualTo(full - full / 2);
    }

    @Test
    void oneKilledWithinTheWindowStandsAgainWhereItStoodWithTheHealthItHadAndPaysNothing() {
        DefinedEnemyMob walker = this.walker();
        DefinedEnemyMob keeper = this.keeper();
        double start = walker.distanceToExit();
        int full = walker.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 2 * WINDOW);
        walker.doDamage(Damage.physical(full / 4));
        EnemyFixtures.tickEnemies(this.world, TURN - 2 * WINDOW + 1, TURN - WINDOW / 2);
        walker.doDamage(Damage.physical(full));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        List<DefinedEnemyMob> risen = this.risen(walker, keeper);
        assertThat(risen).singleElement().satisfies(body -> {
            assertThat(body.definition()).isEqualTo(walker.definition());
            assertThat(body.getHealth()).isEqualTo(full - full / 4);
            assertThat(body.distanceToExit()).isCloseTo(start - walker.getSpeed() * (TURN - WINDOW), within());
            assertThat(body.credits()).isZero();
            assertThat(body.score()).isZero();
            assertThat(body.callerMob()).contains(keeper);
        });
    }

    @Test
    void noneKilledBeforeTheWindowNorLeakedStandsAgainAndNoneTwice() {
        DefinedEnemyMob early = this.walker();
        DefinedEnemyMob leaker = this.walker();
        DefinedEnemyMob late = this.walker();
        DefinedEnemyMob keeper = this.keeper();
        DefinedEnemyMob otherKeeper = this.keeper();
        leaker.jumpToDistance(this.lane() - leaker.getSpeed() * (TURN - WINDOW / 2));
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 2 * WINDOW);
        early.doDamage(Damage.physical(early.getHealth()));
        EnemyFixtures.tickEnemies(this.world, TURN - 2 * WINDOW + 1, TURN - WINDOW / 2);
        late.doDamage(Damage.physical(late.getHealth()));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(leaker.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(this.risen(early, leaker, late, keeper, otherKeeper)).singleElement()
                .satisfies(body -> assertThat(body.definition()).isEqualTo(late.definition()));
    }

    @Test
    void onlyTheFirstTurnOfAFightStandsTheGameStill() {
        this.walker();
        this.keeper();
        EnemyFixtures.tickEnemies(this.world, 1, TURN);
        int first = this.world.phaseTurn().begun();
        this.world.phaseTurn().end();

        EnemyFixtures.tickEnemies(this.world, TURN + 1, 2 * TURN);

        assertThat(first).isEqualTo(1);
        assertThat(this.world.phaseTurn().begun()).isEqualTo(1);
    }

    private static Offset<Double> within() {
        return Offset.offset(1e-3);
    }
}
