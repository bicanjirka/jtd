package td.tower.sniper;

import org.junit.jupiter.api.Test;
import td.util.TickRate;

import static org.assertj.core.api.Assertions.assertThat;

class AimFocusTest {

    private static final int STACK_TICKS = Math.round(AimFocus.STACK_SECONDS * TickRate.TICKS_PER_SECOND);

    private final AimFocus focus = new AimFocus();

    private void lockTimes(int shots) {
        for (int i = 0; i < shots; i++) {
            this.focus.lock(5, 1);
        }
    }

    private void advance(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.focus.advance();
        }
    }

    @Test
    void theFirstShotHasNoStacks() {
        int stacks = this.focus.lock(3, 1);

        assertThat(stacks).isZero();
    }

    @Test
    void everyShotAddsAStackUpToTheCap() {
        this.focus.lock(2, 1);

        int second = this.focus.lock(2, 1);
        int third = this.focus.lock(2, 1);
        int fourth = this.focus.lock(2, 1);

        assertThat(second).isEqualTo(1);
        assertThat(third).isEqualTo(2);
        assertThat(fourth).isEqualTo(2);
    }

    @Test
    void theStacksTheNextShotHasAreTheOnesBuiltSoFar() {
        this.focus.lock(3, 1);
        this.focus.lock(3, 1);

        int stacks = this.focus.stacks();

        assertThat(stacks).isEqualTo(2);
    }

    @Test
    void aStackFadesThreeSecondsAfterTheLastShotOneAtATime() {
        this.lockTimes(3);

        this.advance(STACK_TICKS - 1);
        int beforeTheFade = this.focus.stacks();
        this.advance(1);
        int afterOne = this.focus.stacks();
        this.advance(STACK_TICKS);
        int afterTwo = this.focus.stacks();

        assertThat(beforeTheFade).isEqualTo(3);
        assertThat(afterOne).isEqualTo(2);
        assertThat(afterTwo).isEqualTo(1);
    }

    @Test
    void aShotStartsTheFadeOver() {
        this.lockTimes(2);
        this.advance(STACK_TICKS - 1);

        this.lockTimes(1);
        this.advance(STACK_TICKS - 1);

        assertThat(this.focus.stacks()).isEqualTo(3);
    }

    @Test
    void theStacksFadeToNoneAndStayThere() {
        this.lockTimes(2);

        this.advance(5 * STACK_TICKS);

        assertThat(this.focus.stacks()).isZero();
    }

    @Test
    void aShotAddsAsManyStacksAsItsGainUpToTheCap() {
        this.focus.lock(3, 2);

        int second = this.focus.lock(3, 2);

        assertThat(second).isEqualTo(2);
        assertThat(this.focus.stacks()).isEqualTo(3);
    }
}
