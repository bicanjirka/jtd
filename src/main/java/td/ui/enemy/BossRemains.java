package td.ui.enemy;

import td.path.Shortcut;
import td.path.Vec2;
import td.ui.render.BossDraw;

import java.util.List;
import java.util.Optional;

/**
 * What a boss leaves on the board that outlasts it in the roster, drawn from what the level keeps of it once the next
 * wave has cleared its body away; until then its own {@link BossBody#fallen} draws it.
 */
interface BossRemains {

    /** What it left as {@code left} says, on a board of {@code cell} pixels a cell. */
    List<BossDraw> remains(Left left, float cell);

    /**
     * What the level keeps of one that fell.
     *
     * @param at            where it fell, in board pixels
     * @param facingRadians which way it faced
     * @param broke         the wall it brought down, if it did
     */
    record Left(Vec2 at, double facingRadians, Optional<Shortcut> broke) {
    }
}
