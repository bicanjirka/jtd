package td.balance;

import org.junit.jupiter.api.Test;
import td.enemy.BossPower;
import td.enemy.RankedEnemy;
import td.fixtures.EnemyFixtures;
import td.level.LevelDefinition;
import td.path.Point;
import td.tower.TowerFactory.Type;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** When a defence counts as winning on the boss benchmark, on a lane and against a boss of the test's own. */
class BossArenaTest {

    private static final String BOSS = "chief";
    private static final int STANDARD = BossPower.standard().percent();
    private static final int RICH = 100_000;
    private static final Point BESIDE_THE_LANE = new Point(5, 4);

    @Test
    void aDefenceThatKillsTheBossOnEverySeedWins() {
        BossArena arena = arena(RICH);

        BossArena.Trial trial = arena.judge(one(Type.SNIPER, List.of()), STANDARD);

        assertThat(trial.won()).isEqualTo(trial.seeds());
        assertThat(trial.wins()).isTrue();
    }

    @Test
    void anEmptyBoardLosesEverySeedToTheBoss() {
        BossArena.Trial trial = arena(RICH).judge(BossDefence.none(), STANDARD);

        assertThat(trial.won()).isZero();
        assertThat(trial.wins()).isFalse();
    }

    @Test
    void aDefenceThePurseDoesNotCoverIsNeverJudged() {
        BossArena arena = arena(1);
        BossDefence dear = one(Type.SNIPER, List.of());

        assertThat(arena.left(dear)).isEmpty();
        assertThatThrownBy(() -> arena.judge(dear, STANDARD)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aNodeOfTheLastTierIsBoughtBecauseEveryTowerStandsWithItsXp() {
        UpgradeTree tree = BenchLane.treeOf(Type.SNIPER);
        UpgradeNode last = tree.nodes().stream().filter(node -> node.tier() == tree.lastGivingTier()).findFirst().orElseThrow();
        List<String> nodes = tree.pathTo(last).stream().map(UpgradeNode::id).toList();

        BossArena.Trial trial = arena(RICH).judge(one(Type.SNIPER, nodes), STANDARD);

        assertThat(trial.won()).isEqualTo(trial.seeds());
    }

    private static BossDefence one(Type type, List<String> nodes) {
        return new BossDefence(List.of(new BossDefence.Post(type, BESIDE_THE_LANE, new BossDefence.Loadout(nodes, 0))));
    }

    /** A straight lane past {@link #BESIDE_THE_LANE}, and a boss one shot fells. */
    private static BossArena arena(int credits) {
        LevelDefinition lane = LevelDefinition.of("Straight", 12, 9,
                List.of(PathDefinition.of(List.of(new Point(-1, 5), new Point(12, 5)))), List.of(RoundDefinition.of(BOSS)));
        RankedEnemy boss = RankedEnemy.unique(EnemyFixtures.simpleDefinition(BOSS).withHealthAndPrice(1, 0), 0);
        return new BossArena(lane, BOSS, credits, List.of(boss), 1);
    }
}
