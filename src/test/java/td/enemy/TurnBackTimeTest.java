package td.enemy;

import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Time turned back for the whole board: where every enemy stands after it, its health, and who stands again. */
class TurnBackTimeTest {

    private static final int WINDOW = 20;
    private static final int TURN = 3 * WINDOW;
    private static final int REMEMBERED_SECONDS = 15;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    /** Listed after the enemies of the test, so each has walked as far as the turner on the tick it turns time. */
    private DefinedEnemyMob turner() {
        return this.turner(WINDOW, TURN);
    }

    private DefinedEnemyMob turner(int window, int turn) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("turner").withAbilities(List.of(
                new Ability(AbilityTerm.TURN_BACK_TIME, new PeriodicTrigger(turn), TurnBackTimeAction.regular(window)))), Rank.BOSS);
    }

    private DefinedEnemyMob marcher() {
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
    void whatAnotherEnemyCallsOnTheTickTimeTurnsIsBornTheTickAfter() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("sign").withBaseSpeed(0f));
        this.turner();
        DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller").withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new PeriodicTrigger(TURN), new SpawnEnemiesAction("sign", 1, false)))));
        EnemyFixtures.tickEnemies(this.world, 1, TURN);
        int asTimeTurned = this.world.enemies().calledBy(caller.id()).called();

        EnemyFixtures.tickEnemies(this.world, TURN + 1, TURN + 1);

        assertThat(asTimeTurned).isZero();
        assertThat(this.world.enemies().calledBy(caller.id()).called()).isEqualTo(1);
    }

    @Test
    void everyEnemyButTheCasterStandsWhereItStoodAsTheWindowBegan() {
        DefinedEnemyMob marcher = this.marcher();
        DefinedEnemyMob turner = this.turner();
        double startMarcher = marcher.distanceToExit();
        double startTurner = turner.distanceToExit();

        EnemyFixtures.tickEnemies(this.world, 1, TURN);

        assertThat(marcher.distanceToExit()).isCloseTo(startMarcher - marcher.getSpeed() * (TURN - WINDOW), within());
        assertThat(turner.distanceToExit()).isCloseTo(startTurner - turner.getSpeed() * TURN, within());
    }

    @Test
    void theCasterGetsBackTheHealthItHadButNotItsPlace() {
        DefinedEnemyMob turner = this.turner();
        double start = turner.distanceToExit();
        int full = turner.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - WINDOW / 2);
        turner.doDamage(Damage.physical(full / 2));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(turner.getHealth()).isEqualTo(full);
        assertThat(turner.distanceToExit()).isCloseTo(start - turner.getSpeed() * TURN, within());
    }

    @Test
    void aWoundedSurvivorGetsBackTheHealthItHadAsTheWindowBegan() {
        DefinedEnemyMob marcher = this.marcher();
        this.turner();
        int full = marcher.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 2 * WINDOW);
        marcher.doDamage(Damage.physical(full / 4));
        EnemyFixtures.tickEnemies(this.world, TURN - 2 * WINDOW + 1, TURN - WINDOW / 2);
        marcher.doDamage(Damage.physical(full / 2));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(marcher.getHealth()).isEqualTo(full - full / 4);
    }

    @Test
    void anEliteWithAnAffixRisesAsOne() {
        EnemyDefinition affixed = EnemyFixtures.simpleDefinition("armored").withHealthAndPrice(100, 7)
                .withAffixes(List.of(StatAffix.ARMORED.at(new AffixPower(50))), new AffixContext(Rank.ELITE, 1f));
        DefinedEnemyMob elite = EnemyFixtures.liveMob(this.world, affixed, Rank.ELITE);
        DefinedEnemyMob turner = this.turner();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - WINDOW / 2);
        elite.doDamage(Damage.physical(Integer.MAX_VALUE / 2));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(this.risen(elite, turner)).singleElement().satisfies(body -> {
            assertThat(body.getRank()).isEqualTo(Rank.ELITE);
            assertThat(body.definition().affixes()).containsExactly(StatAffix.ARMORED.at(new AffixPower(50)));
        });
    }

    @Test
    void oneThatEnteredWithinTheWindowGoesBackToWhereItEnteredAndNoFurther() {
        EnemyDefinition late = EnemyFixtures.simpleDefinition("late");
        DefinedEnemyMob marcher = new DefinedEnemyMob(late, this.world,
                SpawnParameters.afterTicks(TURN - WINDOW / 2.0, late.baseHealth(), late.price(), 1f, 1f, new Vec2(0, 0), 0),
                Rank.GRUNT);
        this.world.enemies().add(marcher);
        this.turner();
        double start = marcher.distanceToExit();

        EnemyFixtures.tickEnemies(this.world, 1, TURN);

        assertThat(marcher.distanceToExit()).isCloseTo(start, within());
    }

    @Test
    void anotherBossIsNeitherMovedNorHealed() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss"), Rank.BOSS);
        this.turner();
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
        DefinedEnemyMob marcher = this.marcher();
        DefinedEnemyMob turner = this.turner();
        double start = marcher.distanceToExit();
        int full = marcher.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 2 * WINDOW);
        marcher.doDamage(Damage.physical(full / 4));
        EnemyFixtures.tickEnemies(this.world, TURN - 2 * WINDOW + 1, TURN - WINDOW / 2);
        marcher.doDamage(Damage.physical(full));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        List<DefinedEnemyMob> risen = this.risen(marcher, turner);
        assertThat(risen).singleElement().satisfies(body -> {
            assertThat(body.definition()).isEqualTo(marcher.definition());
            assertThat(body.getHealth()).isEqualTo(full - full / 4);
            assertThat(body.distanceToExit()).isCloseTo(start - marcher.getSpeed() * (TURN - WINDOW), within());
            assertThat(body.credits()).isZero();
            assertThat(body.score()).isZero();
            assertThat(body.callerMob()).contains(turner);
        });
    }

    @Test
    void noneKilledBeforeTheWindowNorLeakedStandsAgainAndNoneTwice() {
        DefinedEnemyMob early = this.marcher();
        DefinedEnemyMob leaker = this.marcher();
        DefinedEnemyMob late = this.marcher();
        DefinedEnemyMob turner = this.turner();
        DefinedEnemyMob otherTurner = this.turner();
        leaker.jumpToDistance(this.lane() - leaker.getSpeed() * (TURN - WINDOW / 2));
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 2 * WINDOW);
        early.doDamage(Damage.physical(early.getHealth()));
        EnemyFixtures.tickEnemies(this.world, TURN - 2 * WINDOW + 1, TURN - WINDOW / 2);
        late.doDamage(Damage.physical(late.getHealth()));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(leaker.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(this.risen(early, leaker, late, turner, otherTurner)).singleElement()
                .satisfies(body -> assertThat(body.definition()).isEqualTo(late.definition()));
    }

    @Test
    void aTurnOfFifteenSecondsRaisesOneKilledJustInsideItWithTheHealthItHadAsItBeganAndNoneKilledBefore() {
        int window = Math.round(REMEMBERED_SECONDS * TickRate.TICKS_PER_SECOND);
        int turn = window + 2 * WINDOW;
        DefinedEnemyMob inside = this.marcher();
        DefinedEnemyMob before = this.marcher();
        DefinedEnemyMob turner = this.turner(window, turn);
        int full = inside.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, turn - window - WINDOW / 2);
        inside.doDamage(Damage.physical(full / 4));
        EnemyFixtures.tickEnemies(this.world, turn - window - WINDOW / 2 + 1, turn - window - WINDOW / 4);
        before.doDamage(Damage.physical(before.getHealth()));
        EnemyFixtures.tickEnemies(this.world, turn - window - WINDOW / 4 + 1, turn - window + WINDOW);
        inside.doDamage(Damage.physical(full));

        EnemyFixtures.tickEnemies(this.world, turn - window + WINDOW + 1, turn);

        assertThat(this.risen(inside, before, turner)).singleElement().satisfies(body -> {
            assertThat(body.definition()).isEqualTo(inside.definition());
            assertThat(body.getHealth()).isEqualTo(full - full / 4);
        });
    }

    @Test
    void inDaylightATurnOfTimeReachesNobodyElse() {
        DefinedEnemyMob marcher = this.marcher();
        DefinedEnemyMob turner = this.turner();
        this.world.daylight().add(turner.getX(), turner.getY(), 1000f);
        double startMarcher = marcher.distanceToExit();
        TurnBackTimeAction turn = TurnBackTimeAction.regular(WINDOW);
        List<DefinedEnemyMob> foreseen = turn.othersTakenBack(turner);

        EnemyFixtures.tickEnemies(this.world, 1, TURN);

        assertThat(foreseen).isEmpty();
        assertThat(marcher.distanceToExit()).isCloseTo(startMarcher - marcher.getSpeed() * TURN, within());
    }

    @Test
    void aFarTurnReachesTheWholeBoardAndRaisesTheFallenThoughItsCasterStandsInDaylight() {
        DefinedEnemyMob marcher = this.marcher();
        DefinedEnemyMob fallen = this.marcher();
        DefinedEnemyMob turner = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("turner").withAbilities(List.of(
                new Ability(AbilityTerm.TURN_BACK_THE_HOUR, new PeriodicTrigger(TURN),
                        TurnBackTimeAction.ofTheHour(WINDOW, PhaseTurn.Occasion.TIME_TURNED)))), Rank.BOSS);
        this.world.daylight().add(turner.getX(), turner.getY(), 1000f);
        double startMarcher = marcher.distanceToExit();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - WINDOW / 2);
        fallen.doDamage(Damage.physical(fallen.getHealth()));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(marcher.distanceToExit()).isCloseTo(startMarcher - marcher.getSpeed() * (TURN - WINDOW), within());
        assertThat(this.risen(marcher, fallen, turner)).singleElement()
                .satisfies(body -> assertThat(body.definition()).isEqualTo(fallen.definition()));
    }

    private static Offset<Double> within() {
        return Offset.offset(1e-3);
    }
}
