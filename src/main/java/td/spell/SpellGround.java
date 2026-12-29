package td.spell;

import td.board.BoardGeometry;
import td.board.Landmark;
import td.path.Lane;
import td.path.Vec2;

import java.util.List;

/** The ground a level's own spells are cast on, as it is now. */
public interface SpellGround {

    BoardGeometry board();

    /** The lanes in play, as a fight left them. */
    List<Lane> lanes();

    /** What stands and lies on the board beside its roads. */
    List<Landmark> landmarks();

    /** The middle of the cells of {@code landmark}, in board pixels. */
    default Vec2 middleOf(Landmark landmark) {
        int scale = this.board().scale();
        return new Vec2((landmark.x() + landmark.wide() / 2.0) * scale, (landmark.y() + landmark.tall() / 2.0) * scale);
    }
}
