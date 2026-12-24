package td;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxy;
import ch.qos.logback.core.AppenderBase;
import org.slf4j.LoggerFactory;
import td.enemy.EnemyObservation;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps the first warning or error each thread's play logged: the game logs what it survives, and the hunt wants it. */
final class HuntLog extends AppenderBase<ILoggingEvent> {

    private static final HuntLog KEPT = new HuntLog();
    private final ConcurrentHashMap<Thread, ILoggingEvent> first = new ConcurrentHashMap<>();

    static void listen() {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        root.detachAndStopAllAppenders();
        root.setLevel(Level.WARN);
        ((Logger) LoggerFactory.getLogger("EnemyObservation")).detachAndStopAllAppenders();
        KEPT.setContext(root.getLoggerContext());
        KEPT.start();
        root.addAppender(KEPT);
    }

    @Override
    protected void append(ILoggingEvent event) {
        this.first.putIfAbsent(Thread.currentThread(), event);
    }

    /** What this thread logged since this was last asked. */
    static Optional<HuntFailure> take() {
        ILoggingEvent event = KEPT.first.remove(Thread.currentThread());
        if (event == null) {
            return Optional.empty();
        }
        return Optional.of(event.getThrowableProxy() instanceof ThrowableProxy proxy
                ? new HuntFailure("logged", proxy.getThrowable())
                : new HuntFailure("logged " + event.getLoggerName(), event.getFormattedMessage()));
    }
}
