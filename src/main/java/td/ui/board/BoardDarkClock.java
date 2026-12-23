package td.ui.board;

import td.board.BoardGround;
import td.board.BoardMood;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments;
import td.enemy.PhaseTurn;
import td.ui.paint.MomentLength;
import td.ui.render.BoardDark;
import td.ui.render.GroundMood;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.Optional;

/**
 * Sweeps the mood a boss's fight asks for over the board, on the wall clock: it runs as long at every game speed, and
 * the light still comes back once a lost game's ticks have stopped (ADR 0042). A sweep begun runs to its end. A phase
 * that came without a pause is dark at once, and a game begun again is in its own mood at once. The mood a fallen
 * boss holds lifts with a tick, as its fall goes on, or after as long on the wall clock if the ticks have stopped.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BoardDarkClock {

    private static final double DARKEN_SECONDS = MomentLength.SLOW.seconds();
    private static final double LIGHTEN_SECONDS = 1.8;

    private Optional<BoardGround> over = Optional.empty();
    private BoardDark dark = BoardDark.none();
    private double beganSeconds;
    /** The tick of the last frame: a game begun again counts from its start. */
    private int lastGameTime;
    /** When the last frame was in which no fallen boss held its mood. */
    private double unheldSeconds;
    /** Where the last boss that set a mood stood. */
    private float x;
    private float y;

    /**
     * The dark over {@code ground} at {@code gameTime} and {@code nowSeconds}, while {@code enemies} are on it and its
     * lanes run {@code turned} over or not. The ground turns after them with the mood, not before the boss that turns
     * them breaks into its phase.
     */
    BoardDark next(EnemyMob[] enemies, BoardGround ground, boolean turned, int gameTime, double nowSeconds) {
        if (gameTime < this.lastGameTime) {
            this.over = Optional.empty();
        }
        this.lastGameTime = gameTime;
        if (!isHeld(enemies, gameTime)) {
            this.unheldSeconds = nowSeconds;
        }
        BoardMood mood = BoardMood.calm();
        boolean quietly = false;
        boolean groundTurned = turned;
        for (EnemyMob enemy : enemies) {
            if (enemy.accept(EnemyMobVisitor.AS_DEFINED).appearance().phase().turnShare() < PhaseTurn.BREAK_SHARE) {
                groundTurned = this.dark.mood().turned();
            }
            BoardMood darker = mood.darker(this.moodOf(enemy.accept(EnemyMobVisitor.AS_DEFINED), gameTime, nowSeconds));
            if (darker != mood) {
                mood = darker;
                quietly = enemy.accept(mob -> mob.appearance().phase().cameQuietly());
                this.x = (float) enemy.getX();
                this.y = (float) enemy.getY();
            }
        }
        GroundMood lies = this.dark.mood().changedTo(mood, groundTurned);
        if (quietly && this.dark.isSettled() && !this.dark.mood().equals(lies)) {
            this.dark = BoardDark.settled(lies);
        }
        return this.next(lies, ground, nowSeconds);
    }

    /** The mood {@code mob}'s fight puts the board in once it has entered, and the one it leaves once it has fallen. */
    private BoardMood moodOf(DefinedEnemyMob mob, int gameTime, double nowSeconds) {
        if (mob.isInactive()) {
            return BoardMood.calm();
        }
        double heldSeconds = mob.definition().fight().moodHeld() / (double) TickRate.TICKS_PER_SECOND;
        boolean isOver = isFallen(mob) && !(isHolding(mob, gameTime) && nowSeconds - this.unheldSeconds < heldSeconds);
        return isOver ? mob.definition().fight().left() : mob.appearance().phase().mood();
    }

    private static boolean isHeld(EnemyMob[] enemies, int gameTime) {
        for (EnemyMob enemy : enemies) {
            if (isHolding(enemy.accept(EnemyMobVisitor.AS_DEFINED), gameTime)) {
                return true;
            }
        }
        return false;
    }

    /** Whether it has fallen and by the ticks still holds the mood it fell in. */
    private static boolean isHolding(DefinedEnemyMob mob, int gameTime) {
        // Killed between two ticks, it has no tick of its death yet.
        return isFallen(mob) && mob.moments().ticksSince(MobMoments.Moment.DEATH, gameTime).orElse(0) < mob.definition().fight().moodHeld();
    }

    private static boolean isFallen(DefinedEnemyMob mob) {
        return mob.isDead() && mob.appearance().phase().turnShare() >= PhaseTurn.BREAK_SHARE;
    }

    /** The dark over {@code ground} at {@code nowSeconds}; a ground seen for the first time is in its mood at once. */
    BoardDark next(GroundMood mood, BoardGround ground, double nowSeconds) {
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
        boolean lightens = this.dark.mood().asked().darkness().compareTo(this.dark.from().asked().darkness()) < 0;
        float swept = (float) ((nowSeconds - this.beganSeconds) / (lightens ? LIGHTEN_SECONDS : DARKEN_SECONDS));
        return swept >= 1 ? BoardDark.settled(this.dark.mood())
                : new BoardDark(this.dark.from(), this.dark.mood(), swept, this.dark.x(), this.dark.y());
    }
}
