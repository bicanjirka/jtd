package td.spell;

import td.enemy.EnemyMob;
import td.path.Vec2;

import java.util.Optional;

/**
 * One piece of amber, for the board: whom it is stuck to, or where it lies.
 *
 * @param at     where it lies, or lay when its carrier took it up
 * @param isShed whether it slid off a carrier there, rather than being cast there
 * @param laid   the tick it came to lie there, if only to be taken up at once
 * @param from   the tick it was taken up, or came to lie there
 * @param goneAt the tick it has evaporated by, once its round is over
 */
public record AmberMark(Optional<EnemyMob> carrier, Vec2 at, boolean isShed, int laid, int from, Optional<Integer> goneAt)
        implements LevelSpellMark {

    static AmberMark cast(Vec2 at, int from) {
        return new AmberMark(Optional.empty(), at, false, from, from, Optional.empty());
    }

    static AmberMark shed(Vec2 at, int from) {
        return new AmberMark(Optional.empty(), at, true, from, from, Optional.empty());
    }

    /** This piece, stuck to {@code enemy} from tick {@code taken} on. */
    AmberMark takenBy(EnemyMob enemy, int taken) {
        return new AmberMark(Optional.of(enemy), this.at, this.isShed, this.laid, taken, this.goneAt);
    }

    /** This piece where it lies, gone by tick {@code tick}. */
    AmberMark goneBy(int tick) {
        return new AmberMark(this.carrier, this.at, this.isShed, this.laid, this.from, Optional.of(tick));
    }

    /** Whether it has evaporated by tick {@code tick}. */
    boolean isGone(int tick) {
        return this.goneAt.filter(gone -> gone <= tick).isPresent();
    }
}
