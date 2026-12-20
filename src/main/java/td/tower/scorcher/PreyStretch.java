package td.tower.scorcher;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;

/**
 * How far a breath has stretched after the enemy it holds, out of its reach: part of a fight, which replaces it whole.
 * It knows nothing of the enemy but what it is handed each tick.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class PreyStretch {

    private int ticks;
    private float reachTimes = 1f;
    private float widthTimes = 1f;
    /** What it was before it last snapped back. */
    private float endedReachTimes = 1f;
    private float endedWidthTimes = 1f;

    /**
     * One tick of a stream at {@code prey}: while it stands out of {@code reach}, visible and within the longest stretch
     * {@code hold} gives, the stretch grows toward its whole and it is held; otherwise the stretch snaps back. Whether
     * it is held.
     */
    boolean follow(PreyHold hold, Optional<EnemyMob> prey, Reach reach, List<EnemyMob> inRange, EnemyRegistry enemies) {
        Viewpoint view = reach.view();
        boolean held = hold.holds() && prey.filter(enemy -> !inRange.contains(enemy))
                .filter(enemy -> InRangeTargetQuery.visible(view.x(), view.y(), view.range() * hold.reachTimes())
                        .matching(enemies).contains(enemy))
                .isPresent();
        this.ticks = held ? this.ticks + 1 : 0;
        this.reachTimes = hold.reachAt(this.ticks);
        this.widthTimes = hold.widthAt(this.ticks);
        return held;
    }

    /** Back to the breath's own reach and width. */
    void snapBack() {
        this.endedReachTimes = this.reachTimes;
        this.endedWidthTimes = this.widthTimes;
        this.ticks = 0;
        this.reachTimes = 1f;
        this.widthTimes = 1f;
    }

    /** Its reach now, in times the tower's own. */
    float reachTimes() {
        return this.reachTimes;
    }

    /** Its width now, in times the cone's own. */
    float widthTimes() {
        return this.widthTimes;
    }

    /** The reach a stream shows: its own now while it is {@code streaming}, else the one it ended with. */
    float shownReachTimes(boolean streaming) {
        return streaming ? this.reachTimes : this.endedReachTimes;
    }

    /** The width a stream shows: its own now while it is {@code streaming}, else the one it ended with. */
    float shownWidthTimes(boolean streaming) {
        return streaming ? this.widthTimes : this.endedWidthTimes;
    }
}
