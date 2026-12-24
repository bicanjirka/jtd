package td.tower.obelisk;

import org.junit.jupiter.api.Test;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.LaneBlock;
import td.enemy.Rank;
import td.enemy.SpawnParameters;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.LevelFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.stat.TowerFreeze;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.ability.AbilityCharge;
import td.tower.spell.AimMark;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** The Obelisk's Menhir: where a stone may fall, whom it shoves, what its crowd gains, how it ends and what charges it. */
class MenhirTest {

    private static final int SCALE = BoardFixtures.SCALE;
    private static final int SECOND = Math.round(TickRate.TICKS_PER_SECOND);
    private static final float SPEED = 8f;
    private static final int LANE_ROW = 5;
    private static final int STONE_CELL = 15;
    private static final double ENTRY = STONE_CELL * SCALE;
    private static final double SPREAD = MenhirMechanic.SPREAD_CELLS * SCALE;
    /** Long enough for a walker from the lane's start to reach its place behind the stone. */
    private static final int REACH_TICKS = (int) Math.ceil(ENTRY / SPEED) + 10;
    private static final int TOLL_CAP = 5;
    /** From the cast to a stone's end by its time. */
    private static final int LASTS = MenhirMechanic.FALL_TICKS + MenhirMechanic.TICKS;

    private final GameWorld world = laneWorld();
    private int tick = 1;

    /** A board with one lane straight along a row, from its left edge to its right. */
    private static GameWorld laneWorld() {
        GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 40, 20);
        double y = (LANE_ROW + 0.5) * SCALE;
        world.setPath(new Path(List.of(new Vec2(0, y), new Vec2(40 * SCALE, y))));
        return world;
    }

    private static Vec2 cell(double cellX, double cellY) {
        return new Vec2((cellX + 0.5) * SCALE, (cellY + 0.5) * SCALE);
    }

    /** An Obelisk at cell {@code x}, {@code y} owning the Menhir, its spec reshaped by {@code refine}. */
    private ComposedTower<ObeliskTower> obelisk(int x, int y, UnaryOperator<ObeliskSpec> refine) {
        return TowerFixtures.obeliskBringing(this.world, x, y, () -> new StoneMechanic(refine, new MenhirMechanic()));
    }

    /** An Obelisk far from the lane, whose field builds Toll and reaches nobody on it. */
    private ComposedTower<ObeliskTower> farObelisk() {
        return this.obelisk(5, 15, spec -> spec.withTollCap(TOLL_CAP));
    }

    private DefinedEnemyMob walker(Rank rank) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("walker").withBaseSpeed(SPEED), rank);
    }

    private static SpellCaster caster(ComposedTower<ObeliskTower> tower) {
        return tower.spellCaster().orElseThrow();
    }

    private static boolean drop(ComposedTower<ObeliskTower> tower, int cellX) {
        tower.fillAbilityBars();
        return caster(tower).cast(SpellAim.at(cell(cellX, LANE_ROW)));
    }

    /** Where a stone pressed at {@code at} would stand, if anywhere. */
    private static Optional<Vec2> stoneFor(ComposedTower<ObeliskTower> tower, Vec2 at) {
        return caster(tower).preview(SpellAim.at(at)).marks().stream().filter(AimMark.Stone.class::isInstance)
                .map(mark -> ((AimMark.Stone) mark).at()).findFirst();
    }

    private static float bar(ComposedTower<ObeliskTower> tower) {
        return tower.abilities().getFirst().bar().fill().inUnits();
    }

    /** Ticks the enemies, then the tower, as the engine orders them, for {@code ticks}. */
    private void play(ComposedTower<ObeliskTower> tower, int ticks) {
        this.play(List.of(tower), ticks);
    }

    /** Ticks the enemies, then each tower in the order given, for {@code ticks}. */
    private void play(List<ComposedTower<ObeliskTower>> towers, int ticks) {
        for (int end = this.tick + ticks; this.tick < end; this.tick++) {
            for (EnemyMob enemy : this.world.enemies().getEnemies()) {
                enemy.doTick(this.tick);
            }
            for (ComposedTower<ObeliskTower> tower : towers) {
                tower.beginTick(this.tick);
                tower.doTick(this.tick);
            }
        }
    }

    /** A walker on lane {@code lane} of the world's level. */
    private DefinedEnemyMob walkerOn(int lane) {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("walker").withBaseSpeed(SPEED);
        DefinedEnemyMob mob = new DefinedEnemyMob(definition, this.world,
                SpawnParameters.atSlot(0, definition.baseSpeed(), definition.baseHealth(), definition.price(), lane),
                Rank.GRUNT);
        this.world.enemies().add(mob);
        return mob;
    }

    private static double along(DefinedEnemyMob mob) {
        return mob.position().x();
    }

    @Test
    void aStoneStandsOnTheLanesPointNearestThePressAndAPressOutOfReachIsRefusedAndSpendsNothing() {
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        tower.fillAbilityBars();
        float full = bar(tower);

        Optional<Vec2> beside = stoneFor(tower, new Vec2(STONE_CELL * SCALE + 3, (LANE_ROW + 1.5) * SCALE));
        boolean offTheLane = caster(tower).cast(SpellAim.at(cell(STONE_CELL, LANE_ROW + 4)));
        float barAfterTheRefusal = bar(tower);
        boolean onTheLane = drop(tower, STONE_CELL);

        assertThat(beside).contains(new Vec2(STONE_CELL * SCALE + 3, (LANE_ROW + 0.5) * SCALE));
        assertThat(offTheLane).isFalse();
        assertThat(barAfterTheRefusal).isEqualTo(full);
        assertThat(onTheLane).isTrue();
        assertThat(bar(tower)).isZero();
    }

    @Test
    void aStonePressedTooNearTheLanesStartOrAnotherStoneMovesAlongTheLaneToTheNearestGroundItMayTake() {
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        tower.fillAbilityBars();
        double searchStep = SCALE / 16.0;
        double radius = LaneBlock.RADIUS_CELLS * SCALE;

        Vec2 atTheStart = stoneFor(tower, cell(1, LANE_ROW)).orElseThrow();
        drop(tower, STONE_CELL);
        tower.fillAbilityBars();
        Vec2 pastTheFirst = stoneFor(tower, new Vec2(cell(STONE_CELL, LANE_ROW).x() + 5, cell(0, LANE_ROW).y())).orElseThrow();

        assertThat(atTheStart.x()).isBetween(SPREAD + radius, SPREAD + radius + searchStep);
        assertThat(pastTheFirst.x() - cell(STONE_CELL, LANE_ROW).x()).isBetween(2 * radius, 2 * radius + searchStep);
    }

    @Test
    void aStoneOnACrossingHoldsBothLanesAndOneNearEitherLanesStartKeepsItsCrowdsGround() {
        double across = (20 + 0.5) * SCALE;
        this.world.installLevel(LevelFixtures.lanes(SCALE,
                new Path(List.of(new Vec2(0, (LANE_ROW + 0.5) * SCALE), new Vec2(40 * SCALE, (LANE_ROW + 0.5) * SCALE))),
                new Path(List.of(new Vec2(across, 0), new Vec2(across, 20 * SCALE)))));
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        DefinedEnemyMob along = this.walkerOn(0);
        DefinedEnemyMob down = this.walkerOn(1);
        tower.fillAbilityBars();

        Vec2 nearTheStart = stoneFor(tower, cell(20, 1)).orElseThrow();
        boolean onTheCrossing = drop(tower, 20);
        this.play(tower, (int) Math.ceil(20 * SCALE / SPEED) + SECOND);

        assertThat(nearTheStart.y()).isGreaterThanOrEqualTo(SPREAD + LaneBlock.RADIUS_CELLS * SCALE);
        assertThat(onTheCrossing).isTrue();
        assertThat(along.position().x()).isBetween(20.0 * SCALE - SPREAD, 20.0 * SCALE);
        assertThat(down.position().y()).isBetween(LANE_ROW * SCALE - SPREAD, (double) LANE_ROW * SCALE);
    }

    @Test
    void thoseTheStoneFallsOnAreDazedAndABossAmongThemIsNot() {
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        DefinedEnemyMob under = this.walker(Rank.GRUNT);
        DefinedEnemyMob boss = this.walker(Rank.BOSS);
        this.play(tower, (int) Math.round((STONE_CELL + 0.5) * SCALE / SPEED) - MenhirMechanic.FALL_TICKS);

        drop(tower, STONE_CELL);
        this.play(tower, MenhirMechanic.FALL_TICKS);

        assertThat(along(under)).isLessThan(ENTRY);
        assertThat(under.hasEffect(EffectKind.DAZED)).isTrue();
        assertThat(boss.hasEffect(EffectKind.DAZED)).isFalse();
    }

    @Test
    void untilItLandsItStopsNobodyAndAnotherObelisksStoneStandsClearOfIt() {
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        ComposedTower<ObeliskTower> other = this.obelisk(30, 15, spec -> spec);
        DefinedEnemyMob passing = this.walker(Rank.GRUNT);
        this.play(tower, (int) Math.round((STONE_CELL + 0.5) * SCALE / SPEED));
        double before = along(passing);
        drop(tower, STONE_CELL);

        other.fillAbilityBars();
        Vec2 beside = stoneFor(other, cell(STONE_CELL, LANE_ROW)).orElseThrow();
        this.play(tower, MenhirMechanic.FALL_TICKS - 1);

        assertThat(Math.abs(beside.x() - cell(STONE_CELL, LANE_ROW).x())).isGreaterThanOrEqualTo(2 * LaneBlock.RADIUS_CELLS * SCALE);
        assertThat(along(passing)).isGreaterThan(before);
        assertThat(passing.hasEffect(EffectKind.DAZED)).isFalse();
    }

    @Test
    void theWaveOverAStoneStillFallingNeverLands() {
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        drop(tower, STONE_CELL);

        tower.endWave();
        this.play(tower, MenhirMechanic.FALL_TICKS + 1);

        assertThat(this.world.enemies().laneBlocks().isEmpty()).isTrue();
        assertThat(drop(tower, STONE_CELL)).isTrue();
    }

    @Test
    void enemiesWaitingAtTheStoneGainTollAndNoneOfTheFieldsDamage() {
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        DefinedEnemyMob waiting = this.walker(Rank.GRUNT);
        int health = waiting.getHealth();
        drop(tower, STONE_CELL);

        this.play(tower, REACH_TICKS + 3 * SECOND);

        assertThat(along(waiting)).isBetween(ENTRY - SPREAD, ENTRY);
        assertThat(waiting.effectStacks(EffectKind.TOLL)).isPositive();
        assertThat(waiting.getHealth()).isEqualTo(health);
    }

    /** How many ticks a stone stood with one enemy of {@code rank} waiting at it, dropped as the enemy set out. */
    private static int stoodWith(Rank rank) {
        MenhirTest run = new MenhirTest();
        ComposedTower<ObeliskTower> tower = run.farObelisk();
        run.walker(rank);
        drop(tower, STONE_CELL);
        run.play(tower, MenhirMechanic.FALL_TICKS);
        int fell = run.tick - 1;
        while (!run.world.enemies().laneBlocks().isEmpty() && run.tick < fell + 2 * LASTS) {
            run.play(tower, 1);
        }
        return run.tick - fell;
    }

    @Test
    void aBossWaitingBreaksTheStoneBeforeItsTimeAndAnOrdinaryEnemyWaitingNeverDoes() {
        int withBoss = stoodWith(Rank.BOSS);
        int withGrunt = stoodWith(Rank.GRUNT);

        assertThat(withBoss).isLessThan(MenhirMechanic.TICKS);
        assertThat(withGrunt).isCloseTo(MenhirMechanic.TICKS, within(1));
    }

    @Test
    void asItEndsEveryoneNearGainsTheBurstPastFullTollAndItsRuneStrikesThem() {
        ComposedTower<ObeliskTower> tower = this.obelisk(5, 15,
                spec -> spec.withRune(StoneLook.STILLNESS, RuneStrike.dazing(SECOND)));
        DefinedEnemyMob waiting = this.walker(Rank.GRUNT);
        int full = EffectKind.TOLL.maxStacks();
        waiting.applyEffect(Effect.toll(full));
        drop(tower, STONE_CELL);
        int endsAt = this.tick - 1 + LASTS;
        this.play(tower, endsAt - this.tick);
        int stacks = waiting.effectStacks(EffectKind.TOLL);
        int tally = waiting.tally(EffectKind.TOLL);
        boolean dazedBefore = waiting.hasEffect(EffectKind.DAZED);

        this.play(tower, 1);

        assertThat(stacks + MenhirMechanic.BURST_STACKS).isGreaterThan(full);
        assertThat(waiting.effectStacks(EffectKind.TOLL)).isEqualTo(full);
        assertThat(waiting.tally(EffectKind.TOLL)).isEqualTo(tally + MenhirMechanic.BURST_STACKS);
        assertThat(dazedBefore).isFalse();
        assertThat(waiting.hasEffect(EffectKind.DAZED)).isTrue();
    }

    @Test
    void aStonesTimeRunsOnWhileItsObeliskIsFrozen() {
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        this.walker(Rank.GRUNT);
        drop(tower, STONE_CELL);

        this.world.towerFreezes().freeze(tower.origin(),
                TowerFreeze.onPicked(0, 0, this.tick, this.tick + 2 * LASTS));
        this.play(tower, LASTS + 1);

        assertThat(this.world.enemies().laneBlocks().isEmpty()).isTrue();
    }

    @Test
    void theBurstChargesNoBarThoughAnotherObeliskWhoseFieldHoldsTheCrowdLooksFirst() {
        ComposedTower<ObeliskTower> looksFirst = this.obelisk(STONE_CELL - 2, LANE_ROW - 1,
                spec -> spec.withRune(StoneLook.STILLNESS, RuneStrike.dazing(SECOND)));
        ComposedTower<ObeliskTower> tower = this.obelisk(STONE_CELL - 2, LANE_ROW + 1, spec -> spec);
        DefinedEnemyMob waiting = this.walker(Rank.GRUNT);
        drop(tower, STONE_CELL);
        int endsAt = this.tick - 1 + LASTS;
        this.play(List.of(looksFirst, tower), endsAt - this.tick);
        float before = bar(tower);
        float otherBefore = bar(looksFirst);
        int tally = waiting.tally(EffectKind.TOLL);

        this.play(List.of(looksFirst, tower), 3);

        double fromTower = Math.hypot(waiting.position().x() - tower.getX(), waiting.position().y() - tower.getY());
        assertThat(fromTower).isLessThan(tower.getRangeReal());
        assertThat(waiting.tally(EffectKind.TOLL)).isEqualTo(tally + MenhirMechanic.BURST_STACKS);
        assertThat(bar(tower)).isEqualTo(before);
        assertThat(bar(looksFirst)).isEqualTo(otherBefore);
    }

    @Test
    void itsObeliskSoldTheStoneIsGoneAtOnceWithNoBurst() {
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        this.world.towers().add(tower);
        DefinedEnemyMob waiting = this.walker(Rank.GRUNT);
        drop(tower, STONE_CELL);
        this.play(tower, REACH_TICKS);
        int tally = waiting.tally(EffectKind.TOLL);

        this.world.towers().sell(tower);
        EnemyFixtures.tickEnemies(this.world, this.tick, this.tick + (int) Math.ceil(2 * SPREAD / SPEED));

        assertThat(along(waiting)).isGreaterThan(ENTRY + SCALE);
        assertThat(waiting.tally(EffectKind.TOLL)).isEqualTo(tally);
    }

    @Test
    void theWaveOverTheStoneIsGone() {
        ComposedTower<ObeliskTower> tower = this.farObelisk();
        DefinedEnemyMob waiting = this.walker(Rank.GRUNT);
        drop(tower, STONE_CELL);
        this.play(tower, REACH_TICKS);

        tower.endWave();
        this.play(tower, (int) Math.ceil(2 * SPREAD / SPEED));

        assertThat(along(waiting)).isGreaterThan(ENTRY + SCALE);
    }

    @Test
    void tollGainedInItsFieldFillsItsBarByTheTollsAUnitTakes() {
        ComposedTower<ObeliskTower> tower = this.obelisk(5, 15, spec -> spec);
        FakeEnemyMob inside = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.world.enemies().setEnemies(new EnemyMob[] {inside});
        tower.doTick(this.tick++);
        float before = bar(tower);
        for (int given = 0; given < TOLL_CAP; given++) {
            inside.applyEffect(Effect.toll(1));
            tower.doTick(this.tick++);
            inside.tickEffects();
        }
        tower.doTick(this.tick++);

        assertThat(bar(tower) - before).isCloseTo(TOLL_CAP / (float) MenhirMechanic.TOLLS_PER_UNIT, within(1e-3f));
    }

    @Test
    void theTollItsOwnCrowdGainsInItsFieldEarnsNothing() {
        ComposedTower<ObeliskTower> tower = this.obelisk(STONE_CELL - 2, LANE_ROW + 1, spec -> spec.withTollCap(TOLL_CAP));
        DefinedEnemyMob waiting = this.walker(Rank.GRUNT);
        drop(tower, STONE_CELL);
        this.play(tower, REACH_TICKS + SECOND);
        float before = bar(tower);
        int tally = waiting.tally(EffectKind.TOLL);

        this.play(tower, 2 * SECOND + SECOND / 2);

        double fromTower = Math.hypot(waiting.position().x() - tower.getX(), waiting.position().y() - tower.getY());
        assertThat(fromTower).isLessThan(tower.getRangeReal());
        assertThat(waiting.tally(EffectKind.TOLL)).isGreaterThan(tally);
        assertThat(bar(tower)).isEqualTo(before);
    }

    /** One node that reshapes the spec and brings the Menhir. */
    private record StoneMechanic(UnaryOperator<ObeliskSpec> refine, MenhirMechanic menhir) implements ObeliskMechanic {

        @Override
        public ObeliskSpec refineSpec(ObeliskSpec spec) {
            return this.refine.apply(spec);
        }

        @Override
        public Optional<AbilityCharge> ability() {
            return this.menhir.ability();
        }

        @Override
        public TermText describe() {
            return TermText.of("reshapes the spec and drops stones");
        }
    }
}
