package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Breach;
import td.path.Path;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A lane out and back, two walls between the ways: the first skips all the second does, and more. */
class NearestWallBreakRuleTest {

    private static final NearestWallBreakRule RULE = new NearestWallBreakRule();

    private final GameWorld world = onWalledLane();

    @Test
    void killedItBringsDownTheWallNearestWhereItFell() {
        DefinedEnemyMob breaker = this.breakerAt(650);

        this.kill(breaker);

        assertThat(this.world.level().laneAt(0).breaches()).extracting(Breach::wall).containsExactly(1);
    }

    @Test
    void theWallFallsOnTheTickAfterTheDeathNotOnIt() {
        DefinedEnemyMob breaker = this.breakerAt(650);
        breaker.doTick(1);
        breaker.doDamage(Damage.physical(Integer.MAX_VALUE / 2));

        breaker.doTick(2);
        List<Breach> onTheDeathTick = this.world.level().laneAt(0).breaches();
        breaker.doTick(3);

        assertThat(onTheDeathTick).isEmpty();
        assertThat(this.world.level().laneAt(0).breaches()).extracting(Breach::wall).containsExactly(1);
    }

    @Test
    void killedWhereNoWallItsFallWouldShortenStandsItBringsNoneDown() {
        LaneBreaks.open(this.world, EnemyFixtures.plainMob(this.world, 1, 0), this.world.level().laneAt(0).shortcuts().getFirst());
        DefinedEnemyMob breaker = this.breakerAt(650);

        this.kill(breaker);

        assertThat(this.world.level().laneAt(0).breaches()).extracting(Breach::wall).containsExactly(0);
    }

    private static GameWorld onWalledLane() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.setPath(new Path(List.of(new Vec2(0, 100), new Vec2(1000, 100), new Vec2(1000, 200), new Vec2(0, 200))));
        world.changeLane(0, world.level().laneAt(0).withShortcut(300, 1800).withShortcut(700, 1400));
        world.economy().startEconomy(0, 100);
        return world;
    }

    private DefinedEnemyMob breakerAt(double distance) {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("breaker")
                .withAbilities(List.of(new Ability(AbilityTerm.TOPPLE, new OnDeathTrigger(), new MechanicAction(RULE))))
                .withMechanics(List.of(RULE));
        DefinedEnemyMob breaker = EnemyFixtures.liveMob(this.world, definition);
        breaker.jumpToDistance(distance);
        return breaker;
    }

    private void kill(DefinedEnemyMob mob) {
        mob.doTick(1);
        mob.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        mob.doTick(2);
        mob.doTick(3);
    }
}
