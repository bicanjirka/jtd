package td.sound.play;

import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import td.fixtures.CapturedLog;
import td.sound.mix.SampleSource;
import td.sound.mix.SoundBank;
import td.sound.mix.SoundDesk;
import td.sound.mix.SoundLevels;
import td.sound.mix.SoundLog;
import td.sound.mix.SoundOutput;
import td.sound.scene.SoundScene;

import java.util.Collection;
import java.util.OptionalLong;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;

/** Every latch here is waited for without a bound of its own: a thread that does not do its part runs into the timeout. */
@Timeout(30)
class SoundThreadTest {

    private static final SampleSource NO_SAMPLES = new FakeSamples(() -> true);

    private final FakeOutput output = new FakeOutput();

    @Test
    void stopEndsTheThreadAndClosesTheOutput() throws InterruptedException {
        SoundThread thread = this.threadWith(NO_SAMPLES);
        thread.start();
        this.output.written.await();

        thread.stop();

        this.output.closed.await();
    }

    @Test
    void anOutputThatThrowsEndsTheThreadAndNobodyElse() throws InterruptedException {
        this.output.takes = () -> {
            throw new IllegalStateException("broken");
        };

        this.assertEndsByItselfWithOneError(this.threadWith(NO_SAMPLES));
    }

    @Test
    void anOutputThatTakesNoMoreEndsTheThreadAndNobodyElse() throws InterruptedException {
        this.output.takes = () -> false;

        this.assertEndsByItselfWithOneError(this.threadWith(NO_SAMPLES));
    }

    @Test
    void aDeskThatThrowsEndsTheThreadAndNobodyElse() throws InterruptedException {
        SampleSource broken = new FakeSamples(() -> {
            throw new IllegalStateException("broken");
        });

        this.assertEndsByItselfWithOneError(this.threadWith(broken));
    }

    @Test
    void stopDoesNotWaitForAnOutputThatHangs() throws InterruptedException {
        CountDownLatch never = new CountDownLatch(1);
        this.output.takes = () -> {
            this.output.written.countDown();
            awaitUninterrupted(never);
            return true;
        };
        SoundThread thread = this.threadWith(NO_SAMPLES);
        thread.start();
        this.output.written.await();

        thread.stop();

        assertThat(this.output.closed.getCount()).isEqualTo(1);
        never.countDown();
        this.output.closed.await();
    }

    private void assertEndsByItselfWithOneError(SoundThread thread) throws InterruptedException {
        try (CapturedLog log = new CapturedLog(SoundThread.class)) {
            thread.start();

            this.output.closed.await();
            thread.stop();

            assertThat(log.atLevel(Level.ERROR)).hasSize(1);
        }
    }

    private SoundThread threadWith(SampleSource samples) {
        SoundLog log = new SoundLog();
        return new SoundThread(new SoundDesk(samples, log), log, this.output, () -> SoundScene.silent(0), SoundLevels::loudest,
                new ConcurrentLinkedQueue<>());
    }

    private static void awaitUninterrupted(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Has nothing loaded, and fails where {@code asked} does. */
    private record FakeSamples(BooleanSupplier asked) implements SampleSource {

        @Override
        public SoundBank bank() {
            this.asked.getAsBoolean();
            return SoundBank.empty();
        }

        @Override
        public void want(String name) {
            // Nothing is ever loaded.
        }

        @Override
        public void forget(Collection<String> names) {
            // Nothing is ever loaded.
        }

        @Override
        public void reload() {
            // Nothing is ever loaded.
        }
    }

    /** Takes a block as {@code takes} says, at once: it keeps no pace. */
    private static final class FakeOutput implements SoundOutput {

        private final CountDownLatch written = new CountDownLatch(1);
        private final CountDownLatch closed = new CountDownLatch(1);
        private volatile BooleanSupplier takes = () -> true;

        @Override
        public boolean write(byte[] block) {
            boolean taken = this.takes.getAsBoolean();
            this.written.countDown();
            return taken;
        }

        @Override
        public OptionalLong framesPlayed() {
            return OptionalLong.empty();
        }

        @Override
        public void close() {
            this.closed.countDown();
        }
    }
}
