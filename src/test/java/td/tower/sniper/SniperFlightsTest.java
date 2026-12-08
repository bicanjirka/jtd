package td.tower.sniper;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.term.TermText;
import td.tower.ComposedTower;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

/** How a hop a mechanic asks for flies on the board: when it lands, for what, and on whom. */
class SniperFlightsTest {

    private static final float HOP_REACH_CELLS = 3f;

    /** Hops once on every crit, as far as {@link #HOP_REACH_CELLS}. */
    private static final class HopOnCrit implements SniperMechanic {

        @Override
        public void react(ShotResult result, ShotActions actions) {
            if (result.critical()) {
                actions.ricochet(result.target(), HOP_REACH_CELLS, 1);
            }
        }

        @Override
        public TermText describe() {
            return TermText.of("hops on a crit");
        }
    }

    /** Ticks the tower once at {@code from}; the next tick. */
    private static int ticks(ComposedTower<SniperTower> tower, int from) {
        tower.beginTick(from);
        tower.doTick(from);
        return from + 1;
    }

    @Test
    void aCritHopsOnceWhenItArrivesToAnEnemyBesideItForTheShotsDamageAndTheHopMayCrit() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        ComposedTower<SniperTower> tower = TowerFixtures.sniperBringing(world, 3, 3, HopOnCrit::new);
        float edge = tower.getRangeReal() * 0.85f;
        FakeEnemyMob aimed = FakeEnemyMob.at(tower.getX() + edge, tower.getY()).withProgression(900);
        aimed.landEveryHitCritical();
        float cell = world.getBoard().scale();
        FakeEnemyMob other = FakeEnemyMob.at(aimed.getX() - Math.round((HOP_REACH_CELLS - 1) * cell), aimed.getY());
        FakeEnemyMob outOfRange = FakeEnemyMob.at(aimed.getX() + Math.round((HOP_REACH_CELLS + 2) * cell), aimed.getY());
        world.enemies().setEnemies(new EnemyMob[]{aimed, other, outOfRange});
        int tick = 1;
        while (aimed.hits().isEmpty()) {
            tick = ticks(tower, tick);
        }
        boolean hopArrivedWithTheShot = !other.hits().isEmpty();

        while (other.hits().isEmpty()) {
            tick = ticks(tower, tick);
        }

        assertThat(hopArrivedWithTheShot).isFalse();
        assertThat(other.onlyHitAmount()).isEqualTo(aimed.onlyHitAmount());
        assertThat(other.attackers().getFirst().critChance()).isEqualTo(aimed.attackers().getFirst().critChance());
        assertThat(outOfRange.hits()).isEmpty();
    }

    @Test
    void aHopPicksItsEnemyBesideTheTargetAtRandomNotTheNearest() {
        GameWorld lastPick = WorldFixtures.newWorldOnBoard(() -> 0.99, BoardFixtures.SCALE, 20, 20);
        ComposedTower<SniperTower> tower = TowerFixtures.sniperBringing(lastPick, 3, 3, HopOnCrit::new);
        float edge = tower.getRangeReal() * 0.85f;
        FakeEnemyMob aimed = FakeEnemyMob.at(tower.getX() + edge, tower.getY()).withProgression(900);
        aimed.landEveryHitCritical();
        float cell = lastPick.getBoard().scale();
        FakeEnemyMob nearest = FakeEnemyMob.at(aimed.getX() - 10, aimed.getY());
        FakeEnemyMob far = FakeEnemyMob.at(aimed.getX() - Math.round((HOP_REACH_CELLS - 1) * cell), aimed.getY());
        lastPick.enemies().setEnemies(new EnemyMob[]{aimed, nearest, far});

        int tick = 1;
        while (far.hits().isEmpty() && nearest.hits().isEmpty()) {
            tick = ticks(tower, tick);
        }

        assertThat(far.hits()).hasSize(1);
        assertThat(nearest.hits()).isEmpty();
    }
}
