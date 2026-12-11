package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.effect.DazeTemplate;
import td.effect.EffectKind;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Breach;
import td.path.Path;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A lane that turns into a straight 400 long, at whose end a wall bars a shortcut, 12.5 cells of the test board: a run
 * at it is worth 12.5 times the rule's share a cell.
 */
class WallChargeRuleTest {

    private static final int SPEED = 10;
    private static final int HEALTH = 1000;
    private static final int WALL = 800;
    private static final int OPENED_LENGTH = WALL + 100 + (2300 - 1700);
    private static final float WORTH_A_CELL = 0.01f;

    private final GameWorld world = onWalledLane();
    private int time;

    @Test
    void unhurtOnTheStraightItBringsTheWallDownAndWalksTheShorterWay() {
        DefinedEnemyMob charger = this.chargerAt(500, List.of(WORTH_A_CELL));

        int leaked = this.tickUntilGone(charger);

        assertThat(this.world.level().laneAt(0).breaches()).extracting(Breach::by).containsExactly("charger");
        assertThat(leaked).isLessThanOrEqualTo((OPENED_LENGTH - 500) / SPEED);
    }

    @Test
    void hurtByWhatItsRunIsWorthItIsDazedAndTheWallStands() {
        DefinedEnemyMob charger = this.chargerAt(500, List.of(WORTH_A_CELL));
        this.tick(charger);

        charger.doDamage(Damage.physical(points(HEALTH * WORTH_A_CELL * 13)));
        this.tick(charger);

        assertThat(charger.hasEffect(EffectKind.DAZED)).isTrue();
        this.tickUntilGone(charger);
        assertThat(this.world.level().laneAt(0).breaches()).isEmpty();
    }

    @Test
    void aDazeOnTheStraightStaggersItAndItDoesNotChargeThatWallAgain() {
        DefinedEnemyMob charger = this.chargerAt(500, List.of(WORTH_A_CELL));
        this.tick(charger);

        charger.applyEffect(new DazeTemplate(10).toEffect(_ -> {
        }));
        this.tickUntilGone(charger);

        assertThat(this.world.level().laneAt(0).breaches()).isEmpty();
    }

    @Test
    void killedOnTheStraightItLeavesTheWallStanding() {
        DefinedEnemyMob charger = this.chargerAt(700, List.of(WORTH_A_CELL));
        this.tick(charger);

        charger.doDamage(Damage.physical(points(HEALTH * 2)));
        this.tickUntilGone(charger);

        assertThat(this.world.level().laneAt(0).breaches()).isEmpty();
    }

    @Test
    void aWallAlreadyDownIsNotCharged() {
        DefinedEnemyMob charger = this.chargerAt(500, List.of(WORTH_A_CELL));
        LaneBreaks.open(this.world, EnemyFixtures.plainMob(this.world, 1, 0), this.world.level().laneAt(0).standing().getFirst());

        this.tick(charger);

        assertThat(charger.mechanics().find(MobWallCharge.class).orElseThrow().run()).isEmpty();
        assertThat(charger.getSpeed()).isEqualTo(SPEED);
    }

    @Test
    void aRunIsWorthWhatThePhaseItReachedSays() {
        DefinedEnemyMob charger = this.chargerAt(500, List.of(WORTH_A_CELL, 1f));
        charger.doDamage(Damage.physical(points(HEALTH * 0.6f)));
        this.tick(charger);

        charger.doDamage(Damage.physical(points(HEALTH * WORTH_A_CELL * 20)));
        this.tickUntilGone(charger);

        assertThat(this.world.level().laneAt(0).breaches()).hasSize(1);
    }

    @Test
    void itRunsAsFastAsThePhaseItReachedSays() {
        DefinedEnemyMob charger = this.chargerAt(500, List.of(WORTH_A_CELL, 1f));
        charger.doDamage(Damage.physical(points(HEALTH * 0.6f)));

        this.tick(charger);
        this.tick(charger);

        assertThat(charger.getSpeed()).isEqualTo(SPEED * 2f);
    }

    private static GameWorld onWalledLane() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.setPath(new Path(List.of(new Vec2(0, 100), new Vec2(200, 100), new Vec2(200, 300), new Vec2(1000, 300),
                new Vec2(1000, 400), new Vec2(0, 400))));
        world.changeLane(0, world.level().laneAt(0).withShortcut(WALL, 1700));
        world.economy().startEconomy(0, 100);
        return world;
    }

    /** One that charges, in its second phase from half its health: a run then is worth {@code worth}'s second, and faster. */
    private DefinedEnemyMob chargerAt(double distance, List<Float> worth) {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("charger").withHealthAndPrice(HEALTH, 0).withBaseSpeed(SPEED)
                .withTraits(List.of(new PhasedTrait(PhaseSpan.between(0, 0), new ChargeSpeedTrait(0.6f)),
                        new PhasedTrait(PhaseSpan.from(1), new ChargeSpeedTrait(1f))))
                .withMechanics(List.of(new WallChargeRule(worth, 40)))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()).withoutPause());
        DefinedEnemyMob charger = EnemyFixtures.liveMob(this.world, definition);
        charger.jumpToDistance(distance);
        return charger;
    }

    private static int points(float points) {
        return Math.round(points * 100);
    }

    private void tick(DefinedEnemyMob mob) {
        this.time++;
        mob.doTick(this.time);
    }

    /** @return how many ticks it took to be gone, leaked or dead */
    private int tickUntilGone(DefinedEnemyMob mob) {
        int from = this.time;
        while (!mob.isDead() && this.time - from < 2300) {
            this.tick(mob);
        }
        return this.time - from;
    }
}
