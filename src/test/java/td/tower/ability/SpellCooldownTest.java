package td.tower.ability;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeTerm;
import td.term.TermText;

import static org.assertj.core.api.Assertions.assertThat;

class SpellCooldownTest {

    private static final int LENGTH = 10;

    private final SpellCooldown cooldown = new SpellCooldown(new Cooldown(
            new FakeTerm("fake.spell", "Spell", TermText.of("a fake spell")), LENGTH, TermText.of("work shortens it")));

    /** Runs it on every tick of {@code from} to {@code to}, both counted. */
    private void run(int from, int to) {
        for (int tick = from; tick <= to; tick++) {
            this.cooldown.run(0, tick);
        }
    }

    @Test
    void itIsOverItsLengthInTicksAfterTheOneItStartsOnAndRemembersThatTick() {
        this.run(1, LENGTH);
        boolean early = this.cooldown.isReady();

        this.run(LENGTH + 1, LENGTH + 5);

        assertThat(early).isFalse();
        assertThat(this.cooldown.isReady()).isTrue();
        assertThat(this.cooldown.readySince()).isEqualTo(LENGTH + 1);
    }

    @Test
    void workEndsItEarlyAndNeverTakesItPastItsEnd() {
        this.run(1, 1);

        this.cooldown.shorten(LENGTH - 1, 2);
        int left = this.cooldown.state().remainingTicks();
        this.cooldown.shorten(LENGTH, 3);
        this.cooldown.shorten(1, 4);

        assertThat(left).isEqualTo(1);
        assertThat(this.cooldown.state().remainingTicks()).isZero();
        assertThat(this.cooldown.readySince()).isEqualTo(3);
    }

    @Test
    void beforeItsFirstRunNothingShortensItAndItStandsAtTheLengthItWouldStartWith() {
        this.cooldown.shorten(3, 1);
        this.cooldown.stand(4);
        int withACut = this.cooldown.state().remainingTicks();
        this.cooldown.stand(0);

        assertThat(withACut).isEqualTo(LENGTH - 4);
        assertThat(this.cooldown.state().remainingTicks()).isEqualTo(LENGTH);
    }

    @Test
    void theCutIsTakenOnceAsItStartsAndNoLaterOneCounts() {
        this.cooldown.run(4, 1);
        this.cooldown.run(8, 2);
        this.cooldown.stand(8);

        assertThat(this.cooldown.state().totalTicks()).isEqualTo(LENGTH - 4);
        assertThat(this.cooldown.state().remainingTicks()).isEqualTo(LENGTH - 5);
    }

    @Test
    void afterACastItRunsItsWholeLengthAgain() {
        this.run(1, LENGTH + 1);

        this.cooldown.castTook();
        boolean readyAtOnce = this.cooldown.isReady();
        this.run(20, 20 + LENGTH - 1);
        boolean early = this.cooldown.isReady();
        this.run(20 + LENGTH, 20 + LENGTH);

        assertThat(readyAtOnce).isFalse();
        assertThat(early).isFalse();
        assertThat(this.cooldown.readySince()).isEqualTo(20 + LENGTH);
    }
}
