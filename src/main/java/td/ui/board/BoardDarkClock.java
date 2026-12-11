package td.ui.board;

import td.board.BoardGround;
import td.board.BoardMood;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.PhaseTurn;
import td.ui.paint.MomentLength;
import td.ui.render.BoardDark;
import td.util.ThreadConfined;

import java.util.Optional;

/**
 * Sweeps the mood a boss's fight asks for over the board, on the wall clock: it runs as long at every game speed, and
 * the light still comes back once a lost game's ticks have stopped (ADR 0042). A sweep begun runs to its end. A phase
 * that came without a pause is dark at once.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BoardDarkClock {

    private static final double DARKEN_SECONDS = MomentLength.SLOW.seconds();
    private static final double LIGHTEN_SECONDS = 1.8;

    private Optional<BoardGround> over = Optional.empty();
    private BoardDark dark = BoardDark.none();
    private double beganSeconds;
    /** Where the last boss that set a mood stood. */
    private float x;
    private float y;

    /** The dark over {@code ground} at {@code nowSeconds}, while {@code enemies} are on it. */
    BoardDark next(EnemyMob[] enemies, BoardGround ground, double nowSeconds) {
        BoardMood mood = BoardMood.calm();
        boolean quietly = false;
        for (EnemyMob enemy : enemies) {
            BoardMood darker = mood.darker(enemy.accept(BoardDarkClock::moodOf));
            if (darker != mood) {
                mood = darker;
                quietly = enemy.accept(mob -> mob.appearance().phase().cameQuietly());
                this.x = (float) enemy.getX();
                this.y = (float) enemy.getY();
            }
        }
        if (quietly && this.dark.isSettled()) {
            this.dark = BoardDark.settled(mood);
        }
        return this.next(mood, ground, nowSeconds);
    }

    /** The mood {@code mob}'s fight puts the board in once it has entered, and the one it leaves once it has fallen. */
    private static BoardMood moodOf(DefinedEnemyMob mob) {
        if (mob.isInactive()) {
            return BoardMood.calm();
        }
        boolean fallen = mob.isDead() && mob.appearance().phase().turnShare() >= PhaseTurn.BREAK_SHARE;
        return fallen ? mob.definition().fight().left() : mob.appearance().phase().mood();
    }

    /** The dark over {@code ground} at {@code nowSeconds}; a ground seen for the first time is in its mood at once. */
    BoardDark next(BoardMood mood, BoardGround ground, double nowSeconds) {
        if (this.over.isEmpty() || !this.over.get().equals(ground)) {
            this.over = Optional.of(ground);
            this.dark = BoardDark.settled(mood);
        } else if (!this.dark.isSettled()) {
            this.dark = this.further(nowSeconds);
        } else if (!this.dark.mood().equals(mood)) {
            this.beganSeconds = nowSeconds;
            this.dark = new BoardDark(this.dark.mood(), mood, 0f, this.x, this.y);
        }
        return this.dark;
    }

    private BoardDark further(double nowSeconds) {
        boolean lightens = this.dark.mood().darkness().compareTo(this.dark.from().darkness()) < 0;
        float swept = (float) ((nowSeconds - this.beganSeconds) / (lightens ? LIGHTEN_SECONDS : DARKEN_SECONDS));
        return swept >= 1 ? BoardDark.settled(this.dark.mood())
                : new BoardDark(this.dark.from(), this.dark.mood(), swept, this.dark.x(), this.dark.y());
    }
}
