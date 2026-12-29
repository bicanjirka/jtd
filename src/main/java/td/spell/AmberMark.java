package td.spell;

import td.enemy.EnemyMob;
import td.path.Vec2;

import java.util.Optional;

/**
 * One piece of amber, for the board: whom it is stuck to, or where it lies.
 *
 * @param at     where it lies, or lay when its carrier took it up
 * @param isShed whether it slid off a carrier who died there, rather than being cast there
 * @param laid   the tick it came to lie there, if only to be taken up at once
 * @param from   the tick it was taken up, or came to lie there
 * @param until  the tick it evaporates on if nobody takes it, for one that lies
 */
public record AmberMark(Optional<EnemyMob> carrier, Vec2 at, boolean isShed, int laid, int from, int until) implements LevelSpellMark {

    static AmberMark cast(Vec2 at, int from, int until) {
        return new AmberMark(Optional.empty(), at, false, from, from, until);
    }

    static AmberMark shed(Vec2 at, int from, int until) {
        return new AmberMark(Optional.empty(), at, true, from, from, until);
    }

    /** This piece, stuck to {@code enemy} from tick {@code taken} on. */
    AmberMark takenBy(EnemyMob enemy, int taken) {
        return new AmberMark(Optional.of(enemy), this.at, this.isShed, this.laid, taken, this.until);
    }

    /** This piece where it lies, gone by tick {@code tick}. */
    AmberMark goneBy(int tick) {
        return new AmberMark(this.carrier, this.at, this.isShed, this.laid, this.from, Math.min(this.until, tick));
    }
}
