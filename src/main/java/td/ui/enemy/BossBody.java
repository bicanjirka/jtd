package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.ui.render.BossDraw;

import java.util.List;

/** What one boss has round its body that no other has; {@link BossFrameBuilder} lists each boss's. */
interface BossBody {

    /** A boss with nothing of its own round it. */
    BossBody BARE = new BossBody() {
    };

    /** Which of its bodies it wears, by the number its being draws from: the phase it shows, unless it says otherwise. */
    default int wears(DefinedEnemyMob mob) {
        return mob.appearance().phase().shown();
    }

    /** Whether it shows the shield on {@code mob} itself, in place of the egg any enemy's is. */
    default boolean showsShield(DefinedEnemyMob mob) {
        return false;
    }

    /** What of it lies under the boss, whose foot is at {@code footY}. */
    default List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        return List.of();
    }

    /**
     * What of it stands before the boss, whose foot is at {@code footY}; all that shows of one that is off the board. What
     * flies off it as it breaks into a phase, unless it says otherwise.
     */
    default List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        return fight.shed(at.x(), footY);
    }

    /**
     * What it leaves where it was killed, over and above the light any boss falls in.
     *
     * @param seconds the wall clock, for idle life alone: how far its fall is goes by the fight's ticks
     */
    default List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        return List.of();
    }

    /**
     * How many ticks after it was killed its own collapse still moves or breaks, before what is left only lies and
     * fades. Never asked of one whose fall the game stands still for: that has read once the standstill is over.
     */
    default int collapseTicks() {
        return BossFrameBuilder.FALL_WAVES_TICKS;
    }
}
