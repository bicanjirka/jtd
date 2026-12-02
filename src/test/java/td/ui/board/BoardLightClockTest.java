package td.ui.board;

import org.junit.jupiter.api.Test;
import td.ui.render.BoardLightDraw;
import td.ui.tower.NukeFlash;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class BoardLightClockTest {

    private static final double FRAME_SECONDS = 1.0 / 60;
    /** Game ticks a frame at each speed, from one tick every few frames to many ticks a frame. */
    private static final double[] TICKS_PER_FRAME = {1.0 / 3, 1, 3.3, 16.7};
    /** A Nuke every so many ticks, from one alone to one every tick. */
    private static final int[] NUKE_EVERY_TICKS = {1, 7, 40, 200};

    @Test
    void aSecondNukeWithinTheSecondSharesTheFirstBrightening() {
        BoardLightClock clock = new BoardLightClock();
        NukeFlash first = new NukeFlash(100f, 100f, 10);
        NukeFlash second = new NukeFlash(400f, 300f, 20);
        clock.next(List.of(first), 0.0);
        clock.next(List.of(first), 0.1);

        Optional<BoardLightDraw> shared = clock.next(List.of(first, second), 0.2);

        assertThat(shared).hasValueSatisfying(light -> {
            assertThat(light.x()).isEqualTo(first.x());
            assertThat(light.y()).isEqualTo(first.y());
            assertThat(light.strength()).isEqualTo(BoardLightClock.strength(0.2));
        });
    }

    @Test
    void brightnessNeverJumpsBetweenTwoFramesWhateverTheSpeed() {
        for (double ticksPerFrame : TICKS_PER_FRAME) {
            for (int nukeEvery : NUKE_EVERY_TICKS) {
                List<Float> strengths = played(ticksPerFrame, nukeEvery);

                float largestStep = 0f;
                for (int i = 1; i < strengths.size(); i++) {
                    largestStep = Math.max(largestStep, Math.abs(strengths.get(i) - strengths.get(i - 1)));
                }
                assertThat(largestStep).as("%s ticks a frame, a Nuke every %d ticks", ticksPerFrame, nukeEvery)
                        .isLessThanOrEqualTo(0.2f);
            }
        }
    }

    @Test
    void theBoardNeverBrightensByMoreThanAQuarterFarFromTheBlast() {
        for (double ticksPerFrame : TICKS_PER_FRAME) {
            for (int nukeEvery : NUKE_EVERY_TICKS) {
                for (float strength : played(ticksPerFrame, nukeEvery)) {
                    for (float cellsAway = BoardLightClock.FALLOFF_CELLS * 2 / 3; cellsAway < 60f; cellsAway += 0.25f) {
                        assertThat(BoardLightClock.brightening(cellsAway, strength)).isLessThanOrEqualTo(0.25f);
                    }
                }
            }
        }
    }

    /**
     * The light's strength on every frame of four seconds at 60 frames a second, while the game runs {@code ticksPerFrame}
     * ticks a frame and a Nuke goes off every {@code nukeEvery} ticks, each showing for a few seconds of game time.
     */
    private static List<Float> played(double ticksPerFrame, int nukeEvery) {
        BoardLightClock clock = new BoardLightClock();
        int showsTicks = 60;
        List<Float> strengths = new ArrayList<>();
        for (int frame = 0; frame < 240; frame++) {
            int now = (int) (frame * ticksPerFrame);
            List<NukeFlash> showing = new ArrayList<>();
            for (int tick = Math.max(0, now - showsTicks + 1); tick <= now; tick++) {
                if (tick % nukeEvery == 0) {
                    showing.add(new NukeFlash(tick, tick, tick));
                }
            }
            strengths.add(clock.next(showing, frame * FRAME_SECONDS).map(BoardLightDraw::strength).orElse(0f));
        }
        return strengths;
    }
}
