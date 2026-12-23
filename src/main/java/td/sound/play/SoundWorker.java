package td.sound.play;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Future;
import java.util.concurrent.ScheduledThreadPoolExecutor;

/**
 * Runs its tasks one after the other on one thread of its own, begun with the first, which never keeps the program alive.
 * It logs a task that fails.
 */
final class SoundWorker extends ScheduledThreadPoolExecutor {

    private static final Logger LOG = LoggerFactory.getLogger(SoundWorker.class);

    private final String name;

    /** @param priority of the thread, which would otherwise be that of whoever gives it its first task */
    SoundWorker(String name, int priority) {
        super(1, task -> {
            Thread thread = new Thread(task, name);
            thread.setDaemon(true);
            thread.setPriority(priority);
            return thread;
        });
        this.name = name;
    }

    /** What a task throws, an {@code Error} too, stays in its future, where nobody looks: each task here is one. */
    @Override
    protected void afterExecute(Runnable task, Throwable thrown) {
        Future<?> done = (Future<?>) task;
        if (done.state() == Future.State.FAILED) {
            LOG.error("A task of the thread {} failed and is not tried again", this.name, done.exceptionNow());
        }
    }
}
