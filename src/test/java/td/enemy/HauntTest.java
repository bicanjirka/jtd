package td.enemy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import td.board.BoardGeometry;
import td.board.BoardMood;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Cleanse;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.InvisibleTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.PathColor;
import td.path.Vec2;
import td.world.GameWorld;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

/** One that walks the lanes of its level in stretches, and what becomes of those it was not hurt on. */
class HauntTest {

    private static final int CELL = 10;
    private static final int CELLS = 4;
    private static final float SPEED = 4f;
    private static final int STRETCH_TICKS = Math.round(CELL * CELLS / SPEED);
    private static final int GONE = 3;
    /** From the start of one stretch to the start of the next; it walks on the tick it is back. */
    private static final int CROSSING_TICKS = STRETCH_TICKS + GONE - 1;
    /** Five stretches of its own lane, and one of the other. */
    private static final int STRETCHES = 6;
    private static final int HEALTH = 1000;
    private static final int MOST = 100;
    private static final float ENOUGH = 0.02f;
    private static final float SHADE_SHARE = 0.01f;
    private static final float HEAL_PER_LEAK = 0.05f;

    private GameWorld world;
    private int time;

    @BeforeEach
    void twoLanes() {
        this.world = WorldFixtures.newWorld();
        LoadedLevel none = LoadedLevel.none();
        this.world.installLevel(new LoadedLevel(none.cells(), BoardGeometry.of(CELL, 100, 100), List.of(
                new PathRuntime(new Path(List.of(new Vec2(0, 100), new Vec2(200, 100))), List.of(), PathColor.DEFAULT),
                new PathRuntime(new Path(List.of(new Vec2(0, 500), new Vec2(80, 500))), List.of(), PathColor.DEFAULT)),
                EnemyCatalog.builtIn()));
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("riser").withBaseSpeed(SPEED)
                .withLivesOnLeak(0));
        this.world.economy().startEconomy(0, 100);
    }

    @Test
    void aStretchItWasHurtTooLittleOnHealsItByItsShareAndStaysMisty() {
        DefinedEnemyMob boss = this.boss(MOST);
        hurt(boss, HEALTH / 2f);
        this.walkAStretch();
        int before = boss.getHealth();

        hurt(boss, ENOUGH * HEALTH - 1);
        this.walkAStretch();

        assertThat(boss.appearance().haunt().mark(0)).isEqualTo(MobHaunt.Mark.CLEAR);
        assertThat(boss.appearance().haunt().mark(1)).isEqualTo(MobHaunt.Mark.MISTY);
        assertThat(DamageUnits.inPoints(boss.getHealth() - before))
                .isCloseTo((float) HEALTH / STRETCHES - ENOUGH * HEALTH + 1, offset(0.1f));
    }

    @Test
    void aStretchItWasHurtEnoughOnNeitherHealsItNorStaysMisty() {
        DefinedEnemyMob boss = this.boss(MOST);

        hurt(boss, ENOUGH * HEALTH);
        this.walkAStretch();

        assertThat(boss.getHealth()).isEqualTo(DamageUnits.ofPoints(HEALTH * (1 - ENOUGH)));
        assertThat(boss.appearance().haunt().mark(0)).isEqualTo(MobHaunt.Mark.CLEAR);
    }

    @Test
    void itLeaksNowhereButAtItsOwnLanesEnd() {
        DefinedEnemyMob boss = this.boss(MOST);

        this.tick(STRETCHES * CROSSING_TICKS - 2 * GONE);
        boolean goneBefore = boss.isDead();
        this.tick(2 * GONE);

        assertThat(goneBefore).isFalse();
        assertThat(boss.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(boss.getX()).isCloseTo(200, offset((double) SPEED));
        assertThat(boss.getY()).isEqualTo(100);
    }

    @Test
    void oneRisesOnEveryCellOfItsMistAndOneWhereItStandsEachOnTheLaneItRoseOn() {
        DefinedEnemyMob boss = this.boss(MOST);
        this.walkToTheRising(boss);
        List<HauntedStretch> misty = boss.appearance().haunt().stretches().subList(0, STRETCHES - 1);

        List<DefinedEnemyMob> risen = boss.appearance().calledBodies();

        assertThat(risen).hasSize((STRETCHES - 1) * CELLS + 1);
        assertThat(risen).allMatch(body -> body.getMaxHealthPoints() == Math.round(SHADE_SHARE * HEALTH) && body.credits() == 0);
        for (HauntedStretch stretch : misty) {
            assertThat(risen).filteredOn(body -> body.pathIndex() == stretch.lane() && body.distanceToExit()
                    > lengthOf(stretch) - stretch.ground().to() && body.distanceToExit() < lengthOf(stretch) - stretch.ground().from())
                    .hasSizeGreaterThanOrEqualTo(CELLS);
        }
        assertThat(boss.validTarget()).isFalse();
    }

    @Test
    void noMoreRiseThanMayAndTheOldestMistFirst() {
        DefinedEnemyMob boss = this.boss(CELLS + 1);
        this.walkToTheRising(boss);
        HauntedStretch first = boss.appearance().haunt().stretches().getFirst();

        List<DefinedEnemyMob> risen = boss.appearance().calledBodies();

        assertThat(risen).hasSize(CELLS + 2);
        assertThat(risen.subList(0, CELLS)).allMatch(body -> body.pathIndex() == first.lane()
                && lengthOf(first) - body.distanceToExit() < first.ground().to());
    }

    @Test
    void itIsBackWhereItLeftOnceTheyAreGoneHealedForEachThatLeakedWhichTookNoLife() {
        DefinedEnemyMob boss = this.boss(MOST);
        this.walkToTheRising(boss);
        double leftAt = boss.getX();
        int lives = this.world.economy().state().lives();
        List<DefinedEnemyMob> risen = boss.appearance().calledBodies();
        DefinedEnemyMob furthest = risen.stream().min(Comparator.comparingDouble(DefinedEnemyMob::distanceToExit)).orElseThrow();
        risen.stream().filter(body -> body != furthest).forEach(body -> hurt(body, HEALTH));
        int before = boss.getHealth();

        this.tick((int) Math.ceil(furthest.distanceToExit() / SPEED) + 1);

        assertThat(furthest.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(this.world.economy().state().lives()).isEqualTo(lives);
        assertThat(boss.validTarget()).isTrue();
        assertThat(boss.getX()).isCloseTo(leftAt, offset(2.0 * SPEED));
        assertThat(boss.getHealth() - before).isEqualTo(DamageUnits.ofPoints(HEALTH * HEAL_PER_LEAK));
        assertThat(boss.appearance().phase().reached()).isEqualTo(2);
    }

    @Test
    void itCannotBeSeenOverTheFirstHalfOfAStretchItReappearsOnUnlessRevealed() {
        DefinedEnemyMob boss = this.boss(MOST);
        boolean hiddenAtFirst = boss.isHidden();
        this.walkAStretch();

        assertThat(hiddenAtFirst).isFalse();
        assertThat(boss.isHidden()).isTrue();
        boss.applyEffect(Effect.revealed(2 * STRETCH_TICKS, DamageSink.none()));
        assertThat(boss.isHidden()).isFalse();
        boss.lift(Cleanse.everyDebuff());
        this.tick(STRETCH_TICKS / 2);
        assertThat(boss.isHidden()).isFalse();
    }

    /** It crosses all but its last stretch unhurt, and is hurt down to its next phase there. */
    private void walkToTheRising(DefinedEnemyMob boss) {
        for (int i = 0; i < STRETCHES - 1; i++) {
            this.walkAStretch();
        }
        hurt(boss, HEALTH * 0.75f);
        this.tick(1);
    }

    private void walkAStretch() {
        this.tick(CROSSING_TICKS);
    }

    private void tick(int ticks) {
        EnemyFixtures.tickEnemies(this.world, this.time + 1, this.time + ticks);
        this.time += ticks;
    }

    private static double lengthOf(HauntedStretch stretch) {
        return stretch.ground().lane().totalLength();
    }

    private static void hurt(DefinedEnemyMob mob, float points) {
        mob.doDamage(Damage.physical(DamageUnits.ofPoints(points)));
    }

    /** One a little way into the first of its stretches that brings forth no more than {@code most}. */
    private DefinedEnemyMob boss(int most) {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(HEALTH, 1)
                .withBaseSpeed(SPEED).withWay(Way.haunting(CELLS, GONE))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.333f, BoardMood.calm()).thenOnceCalledGone(BoardMood.calm()))
                .withAbilities(List.of(
                        new Ability(AbilityTerm.MIST, CrossingTrigger.leaves(), new MistAction(ENOUGH)),
                        new Ability(AbilityTerm.HAUNTING, new PhaseBeganTrigger(1),
                                HauntAction.of("riser", Rank.GRUNT, most).withEach(SHADE_SHARE, HEAL_PER_LEAK)),
                        new Ability(AbilityTerm.VEIL, CrossingTrigger.comesBack(),
                                new ApplyEffectAction(InvisibleTemplate.untilLifted(), new SelfTarget())),
                        new Ability(AbilityTerm.VEIL, CrossingTrigger.halfWay(),
                                new CleanseAction(new SelfTarget(), Cleanse.invisibility())))));
        this.tick(GONE);
        return boss;
    }
}
