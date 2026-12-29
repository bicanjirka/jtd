package td.spell;

import td.path.Vec2;

import java.util.List;

/**
 * The archers on one building, for the board.
 *
 * @param at    the middle of the building's cells
 * @param aims  where their last arrows were shot at; none before the first
 * @param shot  the tick those were shot on
 * @param from  the tick they came
 * @param until the tick they leave on
 */
public record ArcherMark(Vec2 at, List<Vec2> aims, int shot, int from, int until) implements LevelSpellMark {

    public ArcherMark {
        aims = List.copyOf(aims);
    }

    /** Archers who came on tick {@code from} and leave on tick {@code until}, and have not shot. */
    static ArcherMark posted(Vec2 at, int from, int until) {
        return new ArcherMark(at, List.of(), from, from, until);
    }

    /** These having shot at {@code targets} on tick {@code tick}. */
    ArcherMark shotAt(List<Vec2> targets, int tick) {
        return new ArcherMark(this.at, targets, tick, this.from, this.until);
    }

    /** These leaving on tick {@code tick}, if they would not sooner. */
    ArcherMark leavingBy(int tick) {
        return new ArcherMark(this.at, this.aims, this.shot, this.from, Math.min(this.until, tick));
    }
}
