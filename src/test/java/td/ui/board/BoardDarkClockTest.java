package td.ui.board;

import org.junit.jupiter.api.Test;
import td.board.BoardGround;
import td.board.BoardMood;
import td.board.Darkness;
import td.ui.render.BoardDark;

import static org.assertj.core.api.Assertions.assertThat;

class BoardDarkClockTest {

    private static final BoardGround GROUND = BoardGround.floor(0x102030);
    private static final BoardMood BLACK = BoardMood.dark(Darkness.BLACK);

    private final BoardDarkClock clock = new BoardDarkClock();

    @Test
    void aFightThatEndsWhileTheDarkSweepsInStillLeavesTheLevelsLight() {
        this.clock.next(BoardMood.calm(), GROUND, 0);
        this.clock.next(BLACK, GROUND, 1);

        for (int seconds = 2; seconds < 20; seconds++) {
            this.clock.next(BoardMood.calm(), GROUND, seconds);
        }

        assertThat(this.clock.next(BoardMood.calm(), GROUND, 20)).isEqualTo(BoardDark.none());
    }

    @Test
    void anotherLevelsGroundIsInItsMoodAtOnce() {
        this.clock.next(BLACK, GROUND, 0);

        BoardDark next = this.clock.next(BoardMood.calm(), BoardGround.floor(0x405060), 0.01);

        assertThat(next).isEqualTo(BoardDark.none());
    }
}
