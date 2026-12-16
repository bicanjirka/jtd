package td.balance;

import org.junit.jupiter.api.Test;
import td.path.Point;
import td.tower.TowerFactory.Type;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A stored defence is the one that was measured, or none. */
class BossDefenceTest {

    private static final BossDefence.Loadout BARE = new BossDefence.Loadout(List.of(), 10);
    private static final BossDefence.Loadout WHOLE = new BossDefence.Loadout(List.of("first", "second"), 50);
    private static final Map<Type, List<BossDefence.Loadout>> LOADOUTS = Map.of(Type.SNIPER, List.of(BARE, WHOLE));

    @Test
    void aTowersLineReadsBackAsTheTowerWithWhatItsNodesCost() {
        for (BossDefence.Loadout loadout : List.of(BARE, WHOLE)) {
            BossDefence.Post post = new BossDefence.Post(Type.SNIPER, new Point(3, 14), loadout);

            assertThat(BossDefence.Post.parse(post.line(), LOADOUTS)).isEqualTo(post);
        }
    }

    @Test
    void aLineWithNodesNoLoadoutHasIsRefused() {
        assertThatThrownBy(() -> BossDefence.Post.parse("SNIPER 3 14 first renamed", LOADOUTS))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("renamed");
    }
}
