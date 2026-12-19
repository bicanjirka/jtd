package td;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The state a tool that measures puts its process in before it starts: at full speed, quiet, and the only one on this
 * PC that measures. Two tools at once would each take the other's time, and the balance tools take every core.
 */
public final class MeasuringRun {

    /** What tools of every checkout on this PC share. */
    static final Path SHARED = Path.of(System.getProperty("user.home"), ".jtd");
    private static final Path TURN_FILE = SHARED.resolve("measuring.txt");
    /** Far past what the file holds, so a tool that waits can still read whom it waits for. */
    private static final long LOCKED_BYTE = Long.MAX_VALUE - 1;
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private MeasuringRun() {
    }

    /**
     * Waits for the turn of {@code tool}, which it then has until its process ends, and says how fast the machine runs.
     * The game logs nothing under {@code least}; the tool prints each line it is to {@code say}.
     */
    public static MachineSpeedProbe.Reading begin(Class<?> tool, Level least, Consumer<String> say) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(least);
        if (!PowerThrottling.refuse()) {
            say.accept("Windows would not take its power throttling off this run; it may read slow.");
        }
        takeTurn(tool.getSimpleName(), say);
        return readSpeed("before", say);
    }

    /** Times the machine and says the reading. */
    static MachineSpeedProbe.Reading readSpeed(String when, Consumer<String> say) {
        MachineSpeedProbe.Reading reading = MachineSpeedProbe.measure();
        say.accept("Machine speed " + when + ": " + reading.describe());
        return reading;
    }

    /** The lock is never given back by hand: the system frees it when the process ends, however that comes. */
    private static void takeTurn(String tool, Consumer<String> say) {
        try {
            Files.createDirectories(SHARED);
            FileChannel turn = FileChannel.open(TURN_FILE, StandardOpenOption.CREATE, StandardOpenOption.READ,
                    StandardOpenOption.WRITE);
            FileLock lock = turn.tryLock(LOCKED_BYTE, 1, false);
            if (lock == null) {
                say.accept("Waiting for another measuring run to end: " + Files.readString(TURN_FILE).strip());
                long started = System.nanoTime();
                turn.lock(LOCKED_BYTE, 1, false);
                say.accept(String.format(Locale.ROOT, "Waited %.0f s for it", (System.nanoTime() - started) / NANOS_PER_SECOND));
            }
            turn.truncate(0);
            turn.write(ByteBuffer.wrap((tool + ", process " + ProcessHandle.current().pid() + ", started in "
                    + Path.of("").toAbsolutePath()).getBytes(StandardCharsets.UTF_8)), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
