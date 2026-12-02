package td.tower.burst;

import org.junit.jupiter.api.Test;
import td.tower.upgrade.UpgradeNode;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class StoneKindTest {

    private static final UpgradeNode SHARD = UpgradeNode.of("test.shard", "Shard", 1);
    private static final UpgradeNode HEAVY = UpgradeNode.of("test.heavy", "Heavy", 1);
    private static final UpgradeNode REACH = UpgradeNode.of("test.reach", "Reach", 1);
    private static final Map<String, StoneKind> STONES = Map.of(SHARD.id(), StoneKind.FLINT,
            HEAVY.id(), StoneKind.HARD);

    @Test
    void theStoneKindIsTheLastStoneNodeBought() {
        StoneKind none = StoneKind.lastBought(List.of(REACH), STONES);
        StoneKind shardThenHeavy = StoneKind.lastBought(List.of(SHARD, HEAVY, REACH), STONES);
        StoneKind heavyThenShard = StoneKind.lastBought(List.of(HEAVY, REACH, SHARD), STONES);

        assertThat(none).isEqualTo(StoneKind.PLAIN);
        assertThat(shardThenHeavy).isEqualTo(StoneKind.HARD);
        assertThat(heavyThenShard).isEqualTo(StoneKind.FLINT);
    }
}
