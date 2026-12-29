package td.spell;

import org.junit.jupiter.api.Test;
import td.cell.CellHighlight;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.GroundTrait;
import td.enemy.Rank;
import td.enemy.SpawnParameters;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.path.FinishLine;
import td.path.Path;
import td.path.Vec2;
import td.tower.spell.SpellAim;
import td.world.GameWorld;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class BreachSpellTest {

    /** The rounds that must be won before it opens, where the number plays no part. */
    private static final int OPEN_AFTER = 3;
    /** How long an effect put on before the breach lasts: past the time away, not past it and the time after. */
    private static final int EFFECT_TICKS = BreachSpell.AWAY_TICKS + 20;
    /** How long one enemy walks before a second sets out, so the breach under the first is far from the second. */
    private static final int BEHIND_TICKS = 200;
    /** A cell of the crossing lanes' board, in pixels. */
    private static final int CELL = 40;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private int tick;
    private final AtomicBoolean endless = new AtomicBoolean();
    private final RoundCast casts = new RoundCast(this.endless::get);
    private final BreachSpell breach = new BreachSpell(this.world.enemies(), this.world::getBoard, () -> this.tick,
            this.casts);

    private DefinedEnemyMob walked(DefinedEnemyMob mob) {
        this.walk(60);
        return mob;
    }

    private void walk(int ticks) {
        EnemyFixtures.tickEnemies(this.world, this.tick + 1, this.tick + ticks);
        this.tick += ticks;
    }

    private DefinedEnemyMob mob(String id, Rank rank) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition(id).withHealthAndPrice(1000, 0), rank);
    }

    private static SpellAim under(EnemyMob enemy) {
        return SpellAim.at(new Vec2(enemy.getX(), enemy.getY()));
    }

    private void open() {
        this.casts.roundSent(OPEN_AFTER, OPEN_AFTER);
    }

    @Test
    void aTakenEnemyIsNoTargetTakesNoHitAndWalksInAgainFromItsLaneStartAsItLeft() {
        DefinedEnemyMob enemy = this.walked(this.mob("walker", Rank.GRUNT));
        enemy.applyEffect(Effect.priority(EFFECT_TICKS, DamageSink.none()));
        enemy.takeHit(Damage.physical(100), AttackProfile.none());
        int health = enemy.getHealth();
        double leftAt = enemy.getX();
        this.open();

        boolean cast = this.breach.cast(under(enemy));
        boolean targetWhileAway = enemy.validTarget();
        enemy.takeHit(Damage.physical(100), AttackProfile.none());
        int healthWhileAway = enemy.getHealth();
        this.walk(BreachSpell.AWAY_TICKS + 1);

        assertThat(cast).isTrue();
        assertThat(targetWhileAway).isFalse();
        assertThat(healthWhileAway).isEqualTo(health);
        assertThat(enemy.validTarget()).isTrue();
        assertThat(enemy.getHealth()).isEqualTo(health);
        assertThat(enemy.activeEffectKinds()).as("an effect's time stands still away").contains(EffectKind.PRIORITY);
        assertThat(enemy.getX()).isLessThan(leftAt / 4);
    }

    @Test
    void eachTakenIsMarkedToComeBackAtTheStartOfItsOwnLaneWhereLanesCross() {
        Vec2 acrossStart = new Vec2(0, 500);
        Vec2 downStart = new Vec2(500, 0);
        this.world.installLevel(LevelFixtures.lanes(CELL, new Path(List.of(acrossStart, new Vec2(1000, 500))),
                new Path(List.of(downStart, new Vec2(500, 1000)))));
        DefinedEnemyMob across = this.onLane(0);
        DefinedEnemyMob down = this.onLane(1);
        while (across.getX() < 500 - CELL) {
            this.walk(1);
        }
        this.open();

        boolean cast = this.breach.cast(SpellAim.at(new Vec2(500 - CELL / 2f, 500 - CELL / 2f)));

        assertThat(cast).isTrue();
        assertThat(this.breach.marks().getFirst().taken()).extracting(BreachMark.Taken::enemy, taken -> taken.back().position())
                .containsExactlyInAnyOrder(tuple(across, acrossStart), tuple(down, downStart));
    }

    private DefinedEnemyMob onLane(int lane) {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("walker").withHealthAndPrice(1000, 0);
        DefinedEnemyMob mob = new DefinedEnemyMob(definition, this.world,
                SpawnParameters.atSlot(0, definition.baseSpeed(), 1000, 0, lane), Rank.GRUNT);
        this.world.enemies().add(mob);
        return mob;
    }

    @Test
    void aBossAnAirborneAndACarriedEnemyStayWhileAHiddenOneAndAChampionGo() {
        DefinedEnemyMob boss = this.mob("boss", Rank.BOSS);
        DefinedEnemyMob airborne = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("airborne")
                .withHealthAndPrice(1000, 0).withTraits(List.of(GroundTrait.airborne())));
        DefinedEnemyMob carried = this.mob("carried", Rank.GRUNT);
        DefinedEnemyMob hidden = this.mob("hidden", Rank.GRUNT);
        DefinedEnemyMob champion = this.mob("champion", Rank.CHAMPION);
        this.walk(30);
        carried.carryBack(0, 10, 1);
        this.walk(1);
        hidden.applyEffect(Effect.invisible(1000, DamageSink.none()));
        this.open();

        boolean cast = this.breach.cast(under(boss));

        assertThat(cast).isTrue();
        assertThat(List.of(boss, airborne, carried)).allMatch(EnemyMob::validTarget);
        assertThat(List.of(hidden, champion)).noneMatch(EnemyMob::validTarget);
    }

    @Test
    void aCircleOverNobodyItMayTakeIsRefusedAndItStaysReady() {
        DefinedEnemyMob boss = this.walked(this.mob("boss", Rank.BOSS));
        this.open();

        boolean overABoss = this.breach.cast(under(boss));
        boolean overNobody = this.breach.cast(SpellAim.at(new Vec2(boss.getX(), boss.getY() + 500)));

        assertThat(overABoss).isFalse();
        assertThat(overNobody).isFalse();
        assertThat(this.breach.offer().ready()).isTrue();
    }

    @Test
    void theHouseCasterOpensItOnlyOnceAnEnemyIsPastTheFinishLineAndUnderTheOneFurthestAlong() {
        DefinedEnemyMob ahead = this.mob("ahead", Rank.GRUNT);
        this.walk(BEHIND_TICKS);
        DefinedEnemyMob behind = this.mob("behind", Rank.GRUNT);
        this.open();
        boolean castBefore = false;
        while (!FinishLine.isPassedAt(ahead.pathShare())) {
            AutoCaster.castAtOwnAim(this.breach);
            castBefore |= !this.breach.marks().isEmpty();
            this.walk(1);
        }

        AutoCaster.castAtOwnAim(this.breach);

        assertThat(castBefore).isFalse();
        assertThat(this.breach.marks()).singleElement().satisfies(mark -> assertThat(mark.taken())
                .extracting(BreachMark.Taken::enemy).containsExactly(ahead));
        assertThat(behind.validTarget()).isTrue();
    }

    @Test
    void itIsLockedUntilEnoughRoundsAreWonThenCastOnceARoundAndAgainTheRoundAfter() {
        DefinedEnemyMob enemy = this.walked(this.mob("walker", Rank.GRUNT));
        this.casts.roundSent(OPEN_AFTER - 1, OPEN_AFTER);
        boolean locked = this.breach.cast(under(enemy));

        this.casts.roundSent(OPEN_AFTER, OPEN_AFTER);
        boolean first = this.breach.cast(under(enemy));
        this.walk(BreachSpell.AWAY_TICKS + 1);
        boolean second = this.breach.cast(under(enemy));
        this.casts.roundSent(OPEN_AFTER + 1, OPEN_AFTER);
        boolean nextRound = this.breach.cast(under(enemy));

        assertThat(locked).isFalse();
        assertThat(first).isTrue();
        assertThat(second).isFalse();
        assertThat(nextRound).isTrue();
    }

    @Test
    void whileItIsEndlessItCastsAgainAndAgainBeforeItOpensAndTheRoundsOwnCastIsKept() {
        DefinedEnemyMob enemy = this.walked(this.mob("walker", Rank.GRUNT));
        this.endless.set(true);
        boolean first = this.breach.cast(under(enemy));
        this.walk(BreachSpell.AWAY_TICKS + 1);
        boolean second = this.breach.cast(under(enemy));

        this.endless.set(false);
        boolean lockedAgain = this.casts.locked();
        this.casts.roundsDone(OPEN_AFTER, OPEN_AFTER);

        assertThat(first).isTrue();
        assertThat(second).isTrue();
        assertThat(lockedAgain).isTrue();
        assertThat(this.breach.ready()).isTrue();
    }

    @Test
    void itsSlotIsLockedWithTheRoundItOpensWithUntilEnoughRoundsAreWonAndOnceCastIsSpentNotLocked() {
        this.world.installLevel(this.world.level()
                .withSpells(LevelSpellSet.none().withAdvanced(LevelSpell.BREACH, OPEN_AFTER)));
        PlayerSpells spells = this.world.spells();
        DefinedEnemyMob enemy = this.walked(this.mob("walker", Rank.GRUNT));
        this.world.levelSpells().roundSent(OPEN_AFTER - 1);
        SpellBar.Slot beforeItsRound = this.breachSlot();
        this.world.levelSpells().roundWon();
        SpellBar.Slot onceWon = this.breachSlot();
        spells.restore(0, OPEN_AFTER);
        SpellBar.Slot putBack = this.breachSlot();
        this.world.levelSpells().roundSent(OPEN_AFTER);

        spells.request(new CastRequest(new SpellSource.OfLevel(LevelSpell.BREACH), 0,
                new AimInput.AtPoint(enemy.position())));
        spells.castDue(this.tick, true, CellHighlight.none());

        assertThat(beforeItsRound.state()).isEqualTo(SpellBar.State.LOCKED);
        assertThat(beforeItsRound.opensWith()).hasValue(OPEN_AFTER + 1);
        assertThat(List.of(onceWon, putBack)).extracting(SpellBar.Slot::state)
                .containsOnly(SpellBar.State.READY);
        assertThat(this.breachSlot().state()).isEqualTo(SpellBar.State.WAITING);
    }

    private SpellBar.Slot breachSlot() {
        this.world.spells().publishBar(CellHighlight.none());
        return this.world.spells().bar().slots().getFirst();
    }
}
