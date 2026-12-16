package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.MobMoments.Moment;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A survivor on the second lane, its kin on the first: a straight lane along y 100, crossed by the second at x 200 and
 * x 700.
 */
class KinCallBackRuleTest {

    private static final int BOND_TICKS = 5;
    private static final int SILENCE = 3 * BOND_TICKS;
    private static final double NEAR = 1e-6;
    private static final KinCallBackRule RULE = new KinCallBackRule("kin", "reborn");
    private static final Path FIRST = new Path(List.of(new Vec2(0, 100), new Vec2(900, 100)));
    private static final Path SECOND = new Path(List.of(new Vec2(200, 0), new Vec2(200, 500), new Vec2(700, 500),
            new Vec2(700, 0)));

    private final EnemyClock clock;
    private final GameWorld world;

    KinCallBackRuleTest() {
        this.world = WorldFixtures.newWorld();
        this.clock = EnemyClock.over(this.world);
    }

    @Test
    void theFallenRisesOnItsOwnLaneAtTheCrossingNearestWhereItFell() {
        this.lay(FIRST, SECOND);
        this.survivor(Phases.none());
        DefinedEnemyMob kin = this.kin();

        this.killAt(kin, 600);
        this.clock.tick(BOND_TICKS - 1);

        assertThat(this.rebornOffFrom(new Vec2(700, 100))).isLessThan(NEAR);
    }

    @Test
    void whereItsLaneCrossesNoOtherTheFallenRisesWhereItFell() {
        this.lay(FIRST);
        this.survivor(Phases.none());
        DefinedEnemyMob kin = this.kin();

        this.killAt(kin, 600);
        this.clock.tick(BOND_TICKS - 1);

        assertThat(this.rebornOffFrom(new Vec2(600, 100))).isLessThan(NEAR);
    }

    @Test
    void aSilenceOnTheSurvivorHoldsTheCountUntilItEnds() {
        this.lay(FIRST);
        DefinedEnemyMob survivor = this.survivor(Phases.none());
        DefinedEnemyMob kin = this.kin();
        this.killAt(kin, 600);

        survivor.applyEffect(Effect.silenced(SILENCE, DamageSink.none()));
        this.clock.tick(BOND_TICKS);
        boolean backWhileSilenced = this.rebornCount() > 0;
        this.clock.tick(SILENCE);

        assertThat(backWhileSilenced).isFalse();
        assertThat(this.rebornCount()).isEqualTo(1);
    }

    @Test
    void aKinCalledBackThatFallsAgainIsNotCalledBackASecondTime() {
        this.lay(FIRST);
        DefinedEnemyMob survivor = this.survivor(Phases.none(), new KinCallBackRule("kin", "kin"));
        this.killAt(this.kin(), 600);
        this.clock.tick(BOND_TICKS);
        DefinedEnemyMob risen = this.bodies("kin").filter(body -> !body.isDead()).findFirst().orElseThrow();

        this.killAt(risen, 600);
        this.clock.tick(3 * BOND_TICKS);

        assertThat(this.bodies("kin").filter(body -> !body.isDead())).isEmpty();
        assertThat(survivor.life().called().called()).isEqualTo(1);
    }

    @Test
    void ofTwoCrossingsAsNearTheOneBehindIsTaken() {
        assertThat(MobKinCallBack.nearest(List.of(200.0, 700.0), 450)).isEqualTo(200);
        assertThat(MobKinCallBack.nearest(List.of(200.0, 700.0), 460)).isEqualTo(700);
    }

    @Test
    void aFightWithAKinMarkTurnsAsTheKinFallsAndNotBeforeTheKinWasSeen() {
        this.lay(FIRST, SECOND);
        DefinedEnemyMob survivor = this.survivor(Phases.startingIn(BoardMood.calm())
                .thenAtMoment(Moment.KIN_FELL, BoardMood.dark(Darkness.BLACK)));
        this.clock.tick(2);
        int unseen = survivor.life().phase().reached();
        DefinedEnemyMob kin = this.kin();

        this.clock.tick(1);
        int beside = survivor.life().phase().reached();
        this.killAt(kin, 300);
        this.clock.tick(1);

        assertThat(unseen).isZero();
        assertThat(beside).isZero();
        assertThat(survivor.life().phase().reached()).isEqualTo(1);
    }

    private void lay(Path... lanes) {
        this.world.installLevel(LevelFixtures.lanes(10, lanes));
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("reborn"));
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("kin"));
    }

    private DefinedEnemyMob survivor(Phases phases) {
        return this.survivor(phases, RULE);
    }

    private DefinedEnemyMob survivor(Phases phases, KinCallBackRule rule) {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("survivor")
                .withAbilities(List.of(new Ability(AbilityTerm.BOND, new KinFallenTrigger("kin", BOND_TICKS), new MechanicAction(rule))))
                .withMechanics(List.of(rule))
                .withPhases(phases);
        int lane = this.world.level().pathCount() - 1;
        DefinedEnemyMob survivor = new DefinedEnemyMob(definition, this.world,
                SpawnParameters.atSlot(0, definition.baseSpeed(), definition.baseHealth(), definition.price(), lane), Rank.GRUNT);
        this.world.enemies().add(survivor);
        return survivor;
    }

    private DefinedEnemyMob kin() {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("kin"));
    }

    /** It is seen alive, then put {@code distance} along its lane and killed there. */
    private void killAt(DefinedEnemyMob kin, double distance) {
        this.clock.tick(1);
        kin.jumpToDistance(distance);
        kin.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.clock.tick(1);
    }

    private long rebornCount() {
        return this.bodies("reborn").count();
    }

    private Stream<DefinedEnemyMob> bodies(String id) {
        return Arrays.stream(this.world.enemies().getEnemies()).map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(body -> body.definition().id().equals(id));
    }

    /** How far from {@code place} the reborn stands, the tick it is called back. */
    private double rebornOffFrom(Vec2 place) {
        return this.bodies("reborn").findFirst()
                .map(body -> Math.hypot(body.getX() - place.x(), body.getY() - place.y())).orElseThrow();
    }
}
