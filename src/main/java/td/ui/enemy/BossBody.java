package td.ui.enemy;

import td.ui.render.BossDraw;

import java.util.List;

/** What one boss has round its body that no other has; {@link BossFrameBuilder} lists each boss's. */
interface BossBody {

    /** A boss with nothing of its own round it. */
    BossBody BARE = new BossBody() {
    };

    /** What of it lies under the boss, whose foot is at {@code footY}. */
    default List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        return List.of();
    }

    /** What of it stands before the boss, whose foot is at {@code footY}. */
    default List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        return List.of();
    }
}
