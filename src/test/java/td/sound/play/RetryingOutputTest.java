package td.sound.play;

import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import td.fixtures.CapturedLog;
import td.sound.mix.SoundDesk;
import td.sound.mix.SoundOutput;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class RetryingOutputTest {

    private static final byte[] BLOCK = new byte[SoundDesk.BLOCK_BYTES];
    private static final long BLOCK_MILLIS = 10;

    private final CapturedLog log = new CapturedLog(RetryingOutput.class);
    private final FakeOutput silence = new FakeOutput();
    private final List<FakeOutput> lines = new ArrayList<>();
    /** What was begun to watch over the output; no thread runs it. */
    private final List<Runnable> watches = new ArrayList<>();
    private long nanos = TimeUnit.DAYS.toNanos(1);
    private boolean anyDevice = true;
    private Runnable duringOpen = () -> { };
    private Consumer<FakeOutput> whenOpen = _ -> { };
    private final RetryingOutput output = new RetryingOutput(this::open, this.silence, () -> this.nanos, this.watches::add);

    @AfterEach
    void giveTheLogBack() {
        this.log.close();
    }

    @Test
    void theFirstBlockOpensTheLineAndGoesToIt() {
        this.play(1);

        assertThat(this.lines).hasSize(1);
        assertThat(this.lines.getFirst().blocks).isEqualTo(1);
        assertThat(this.silence.blocks).isZero();
    }

    @Test
    void withoutADeviceTheBlocksGoIntoSilenceAndALineIsTriedForUntilThereIsOne() {
        this.anyDevice = false;

        this.playFor(12_000);
        int silent = this.silence.blocks;
        int told = this.told();
        this.anyDevice = true;
        this.playFor(5_000);

        assertThat(silent).isEqualTo(1_200);
        assertThat(told).isEqualTo(1);
        assertThat(this.lines).hasSize(1);
        assertThat(this.lines.getFirst().blocks).isPositive();
    }

    @Test
    void aLineThatTakesLessThanABlockIsClosedAndAnotherOpensLater() {
        this.play(1);
        this.lines.getFirst().closed = true;

        this.play(1);
        int soon = this.lines.size();
        this.playFor(5_000);

        assertThat(soon).isEqualTo(1);
        assertThat(this.lines).hasSize(2);
        assertThat(this.lines.getLast().blocks).isPositive();
    }

    @Test
    void aLineThatThrowsIsClosedAndAnotherOpensLater() {
        this.play(1);
        this.lines.getFirst().duringWrite = () -> {
            throw new IllegalStateException("the driver is gone");
        };

        this.playFor(5_020);

        assertThat(this.lines).hasSize(2);
        assertThat(this.lines.getFirst().closed).isTrue();
    }

    @Test
    void aLineThatThrowsAsItIsClosedIsGivenUpAllTheSame() {
        this.play(1);
        this.lines.getFirst().duringClose = () -> {
            throw new IllegalStateException("the driver is gone");
        };
        this.nanos += TimeUnit.HOURS.toNanos(1);

        this.play(2);

        assertThat(this.lines).hasSize(2);
        assertThat(this.lines.getLast().blocks).isEqualTo(2);
    }

    @Test
    void anOpenerThatThrowsIsAskedAgainLater() {
        this.duringOpen = () -> {
            throw new IllegalStateException("the driver is gone");
        };
        this.play(1);
        this.duringOpen = () -> { };

        this.play(1);
        int soon = this.lines.size();
        this.playFor(5_000);

        assertThat(soon).isZero();
        assertThat(this.lines).hasSize(1);
        assertThat(this.lines.getFirst().blocks).isPositive();
    }

    @Test
    void aLineThatCannotSayWhereItIsIsClosedAndAnotherOpensLater() {
        this.play(1);
        this.lines.getFirst().position = () -> {
            throw new IllegalStateException("the driver is gone");
        };

        OptionalLong played = this.output.framesPlayed();
        this.play(1);
        int soon = this.lines.size();
        this.playFor(5_000);

        assertThat(played).isEmpty();
        assertThat(this.lines.getFirst().closed).isTrue();
        assertThat(soon).isEqualTo(1);
        assertThat(this.lines).hasSize(2);
    }

    @Test
    void theBlockALineDidNotTakeGoesIntoSilenceSoThatItsTimeIsKept() {
        this.play(1);
        this.lines.getFirst().closed = true;

        this.play(1);

        assertThat(this.silence.blocks).isEqualTo(1);
    }

    @Test
    void theWatchBeginsWithTheFirstTryForALineAndOnlyOnce() {
        List<Integer> begunAtEachTry = new ArrayList<>();
        this.anyDevice = false;
        this.duringOpen = () -> begunAtEachTry.add(this.watches.size());

        this.playFor(12_000);

        assertThat(begunAtEachTry).containsExactly(1, 1, 1);
    }

    @Test
    void aWriteThatHangsIsEndedByTheWatch() {
        this.play(1);
        FakeOutput hanging = this.lines.getFirst();
        List<Boolean> closedAfter = new ArrayList<>();
        hanging.duringWrite = () -> {
            for (int i = 0; i < 2; i++) {
                this.pass(400);
                this.output.watch();
                closedAfter.add(hanging.closed);
            }
        };

        this.play(1);

        assertThat(closedAfter).containsExactly(false, true);
        assertThat(this.silence.blocks).isEqualTo(1);
    }

    @Test
    void aWriteThatHangsIsToldOnceBeforeTheCloseWhichMayHangToo() {
        this.play(1);
        FakeOutput hanging = this.lines.getFirst();
        List<Integer> toldBeforeClose = new ArrayList<>();
        hanging.duringClose = () -> toldBeforeClose.add(this.told());
        List<Integer> told = new ArrayList<>();

        hanging.duringWrite = () -> this.hang(told);
        this.play(1);

        assertThat(toldBeforeClose).startsWith(1);
        assertThat(told).containsExactly(0, 1, 1);
        assertThat(hanging.closed).isTrue();
    }

    @Test
    void theWatchGoesOnAfterALineThatThrowsAsItClosesIt() {
        this.play(1);
        FakeOutput hanging = this.lines.getFirst();
        hanging.duringClose = () -> {
            throw new IllegalStateException("the driver is gone");
        };
        List<Throwable> leftTheWatch = new ArrayList<>();
        hanging.duringWrite = () -> {
            this.pass(600);
            leftTheWatch.add(catchThrowable(this.output::watch));
        };

        this.play(1);

        assertThat(leftTheWatch).hasSize(1).containsOnlyNulls();
    }

    @Test
    void aLineThatTakesItsBlocksIsLeftAlone() {
        for (int i = 0; i < 200; i++) {
            this.play(1);
            this.output.watch();
        }

        assertThat(this.lines).hasSize(1);
        assertThat(this.lines.getFirst().blocks).isEqualTo(200);
        assertThat(this.told()).isZero();
    }

    @Test
    void anOpeningThatFailsSlowlyIsNotTriedAgainAtOnce() {
        List<Long> tries = new ArrayList<>();
        this.anyDevice = false;
        this.duringOpen = () -> {
            tries.add(this.nanos);
            this.pass(3_000);
        };

        this.play(10);

        assertThat(tries).hasSize(1);
    }

    @Test
    void aWriteThatFailsSlowlyIsNotFollowedByATryAtOnce() {
        this.play(1);
        this.lines.getFirst().duringWrite = () -> {
            this.pass(3_000);
            this.lines.getFirst().closed = true;
        };

        this.play(10);
        int soon = this.lines.size();
        this.playFor(5_000);

        assertThat(soon).isEqualTo(1);
        assertThat(this.lines).hasSize(2);
    }

    @Test
    void aLineThatFailsSlowlyAsItSaysWhereItIsIsNotFollowedByATryAtOnce() {
        this.play(1);
        this.lines.getFirst().position = () -> {
            this.pass(3_000);
            throw new IllegalStateException("no position");
        };

        this.output.framesPlayed();
        this.play(10);
        int soon = this.lines.size();
        this.playFor(5_000);

        assertThat(soon).isEqualTo(1);
        assertThat(this.lines).hasSize(2);
    }

    @Test
    void linesThatOpenTakeNoBlockAndThrowAsTheyAreClosedAreToldOfOnce() {
        this.whenOpen = line -> {
            line.closed = true;
            line.duringClose = () -> {
                throw new IllegalStateException("the driver is gone");
            };
        };

        this.playFor(12_000);

        assertThat(this.lines).hasSize(3);
        assertThat(this.told()).isEqualTo(2);
    }

    @Test
    void aLineThatWasSlowToOpenIsNotTakenForOneThatHangs() {
        this.duringOpen = () -> {
            this.pass(450);
            this.output.watch();
            this.pass(450);
        };

        this.play(1);
        this.output.watch();

        assertThat(this.lines.getFirst().closed).isFalse();
    }

    @Test
    void afterASleepTheLineIsOpenedAnewAtOnce() {
        this.play(1);
        this.nanos += TimeUnit.HOURS.toNanos(1);

        this.play(2);

        assertThat(this.lines).hasSize(2);
        assertThat(this.lines.getFirst().closed).isTrue();
        assertThat(this.lines.getLast().blocks).isEqualTo(2);
    }

    @Test
    void aSleepThatTheWatchSeesFirstIsNoHangAndTheLineIsOpenedAnewAtOnce() {
        this.play(1);
        this.output.watch();
        this.nanos += TimeUnit.HOURS.toNanos(1);

        this.output.watch();
        boolean closedByTheWatch = this.lines.getFirst().closed;
        int toldByTheWatch = this.told();
        this.play(2);

        assertThat(closedByTheWatch).isFalse();
        assertThat(toldByTheWatch).isZero();
        assertThat(this.lines).hasSize(2);
        assertThat(this.lines.getFirst().closed).isTrue();
        assertThat(this.lines.getLast().blocks).isEqualTo(2);
    }

    @Test
    void aBlockThatWaitsThroughASleepIsTakenAndTheNextGoesToANewLine() {
        this.play(1);
        this.output.watch();
        this.lines.getFirst().duringWrite = () -> {
            this.nanos += TimeUnit.HOURS.toNanos(1);
            this.output.watch();
        };

        this.play(2);

        assertThat(this.silence.blocks).isZero();
        assertThat(this.lines).hasSize(2);
        assertThat(this.lines.getLast().blocks).isEqualTo(1);
    }

    @Test
    void afterAStandstillTheWatchTellsOfAHangAgainAndEndsIt() {
        this.play(1);
        this.output.watch();
        this.nanos += TimeUnit.HOURS.toNanos(1);
        this.output.watch();
        this.play(2);
        FakeOutput hanging = this.lines.getLast();
        List<Integer> told = new ArrayList<>();
        hanging.duringWrite = () -> this.hang(told);
        int before = this.told();

        this.play(1);

        assertThat(told).containsExactly(before, before + 1, before + 1);
        assertThat(hanging.closed).isTrue();
    }

    @Test
    void anOpeningThatHangsIsToldAtEachTry() {
        this.anyDevice = false;
        List<Integer> first = new ArrayList<>();
        List<Integer> second = new ArrayList<>();

        this.duringOpen = () -> this.hang(first);
        this.play(1);
        int between = this.told();
        this.duringOpen = () -> this.hang(second);
        this.playFor(5_000);

        assertThat(first).containsExactly(0, 1, 1);
        assertThat(second).containsExactly(between, between + 1, between + 1);
    }

    @Test
    void aCloseThatHangsIsTold() {
        this.play(1);
        List<Integer> told = new ArrayList<>();
        this.lines.getFirst().duringClose = () -> this.hang(told);
        this.nanos += TimeUnit.HOURS.toNanos(1);

        this.play(1);

        int before = told.getFirst();
        assertThat(told).containsExactly(before, before + 1, before + 1);
    }

    /** Three watches while a call does not return, the first too early to say so; {@code told} gets the warnings after each. */
    private void hang(List<Integer> told) {
        for (int i = 0; i < 3; i++) {
            this.pass(500);
            this.output.watch();
            told.add(this.told());
        }
    }

    private int told() {
        return this.log.atLevel(Level.WARN).size();
    }

    private void pass(long millis) {
        this.nanos += TimeUnit.MILLISECONDS.toNanos(millis);
    }

    private void playFor(long millis) {
        this.play((int) (millis / BLOCK_MILLIS));
    }

    private void play(int blocks) {
        for (int i = 0; i < blocks; i++) {
            assertThat(this.output.write(BLOCK)).isTrue();
            this.pass(BLOCK_MILLIS);
        }
    }

    private SoundOutput open() throws IOException {
        this.duringOpen.run();
        if (!this.anyDevice) {
            throw new IOException("no device");
        }
        FakeOutput line = new FakeOutput();
        this.whenOpen.accept(line);
        this.lines.add(line);
        return line;
    }

    /** Takes every block until it is closed. */
    private static final class FakeOutput implements SoundOutput {

        private Runnable duringWrite = () -> { };
        private Runnable duringClose = () -> { };
        private Supplier<OptionalLong> position = OptionalLong::empty;
        private int blocks;
        private boolean closed;

        @Override
        public boolean write(byte[] block) {
            this.duringWrite.run();
            if (this.closed) {
                return false;
            }
            this.blocks++;
            return true;
        }

        @Override
        public OptionalLong framesPlayed() {
            return this.position.get();
        }

        @Override
        public void close() {
            this.duringClose.run();
            this.closed = true;
        }
    }
}
