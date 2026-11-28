package td;

import td.util.Threads;

import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Starts and stops the game loop around every level change, so a level is installed or rebuilt only while no tick
 * runs (ADR 0022). Every change is asked for on the EDT; the loop stops off it, and the change then runs back on it.
 */
final class LevelLifecycle {

    private final GameLoop loop;
    /** Runs a task on the EDT, later: what follows a stopped loop. */
    private final Executor eventDispatch;
    /**
     * Runs {@link GameLoop#stop()}, which must not block the EDT. Single-threaded so two level changes cannot
     * interleave their teardowns.
     */
    private final ExecutorService lifecycleExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "game-lifecycle");
        t.setDaemon(true);
        return t;
    });
    /** Bumped on the EDT per level change, so a superseded install drops itself. */
    private final AtomicInteger levelGeneration = new AtomicInteger();
    // Input and the loop can fire before a level exists and after one is torn down.
    private volatile boolean levelLoaded = false;

    LevelLifecycle(GameLoop loop, Executor eventDispatch) {
        this.loop = loop;
        this.eventDispatch = eventDispatch;
    }

    /** Whether a level is in play: false from the moment a change is asked for until the loop starts again. */
    boolean isLevelLoaded() {
        return this.levelLoaded;
    }

    /**
     * Stops the loop off the EDT, then runs {@code installOnEdt} on the EDT. Because that is asynchronous,
     * {@link #levelGeneration} is bumped here so an install for a superseded request drops itself.
     */
    void stopLoopThen(Runnable installOnEdt) {
        Threads.assertEventDispatchThread("Level lifecycle change");
        int generation = this.levelGeneration.incrementAndGet();
        this.levelLoaded = false;
        this.lifecycleExecutor.execute(() -> {
            this.loop.stop();
            this.eventDispatch.execute(() -> {
                if (this.levelGeneration.get() == generation) {
                    installOnEdt.run();
                }
            });
        });
    }

    /** Puts the installed level in play and starts the loop on it. EDT, while the loop is stopped. */
    void start() {
        this.levelLoaded = true;
        this.loop.start();
    }

    /**
     * Tears the level down for {@code rebuild} to put a game back, with no tick running meanwhile; runs
     * {@code whileStopped} before the loop starts again and hands {@code afterStart} what of the game is missing.
     */
    void rebuildThen(Supplier<Optional<String>> rebuild, Runnable whileStopped,
            Consumer<Optional<String>> afterStart) {
        this.stopLoopThen(() -> {
            Optional<String> problem = rebuild.get();
            this.levelLoaded = true;
            whileStopped.run();
            this.loop.start();
            afterStart.accept(problem);
        });
    }
}
