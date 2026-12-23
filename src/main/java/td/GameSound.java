package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.sound.mix.SoundDesk;
import td.sound.mix.SoundLevels;
import td.sound.mix.SoundLog;
import td.sound.mix.SoundOutput;
import td.sound.mix.SoundRequest;
import td.sound.play.NullOutput;
import td.sound.play.RetryingOutput;
import td.sound.play.SampleLoader;
import td.sound.play.SoundFiles;
import td.sound.play.SoundThread;
import td.sound.scene.SoundScene;
import td.util.ThreadConfined;
import td.util.Threads;

import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.function.Supplier;

/**
 * The sound of the running game, for the window: it plays the newest sound scene from the first level on until the program
 * exits, and takes in what the player sets and what no scene can tell.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GameSound {

    private static final Logger LOG = LoggerFactory.getLogger(GameSound.class);

    /** The system property by which a tool keeps the machine silent, whatever the player has set. */
    private static final String LINE = "jtd.sound";
    private static final String ON = "on";
    private static final String OFF = "off";

    private final PlayerSettings settings;
    private final Queue<SoundRequest> requests = new ConcurrentLinkedQueue<>();
    /** Empty where a tool wants none. */
    private final Optional<RetryingOutput> line = OFF.equals(System.getProperty(LINE)) ? Optional.empty()
            : Optional.of(RetryingOutput.onThisMachine());
    private final SoundThread thread;
    private volatile SoundLevels levels;
    private boolean started;

    /**
     * Nothing runs before {@link #start}.
     *
     * @param scenes the newest scene, for any thread
     * @throws td.util.GameStartupException where a sound has no file
     */
    GameSound(Supplier<SoundScene> scenes, PlayerSettings settings) {
        this.settings = settings;
        this.levels = levels(settings.kept(PlayerSettings.SOUND).filter(ON::equals).isPresent());
        SoundLog log = new SoundLog();
        this.thread = new SoundThread(new SoundDesk(new SampleLoader(SoundFiles.inGame(), newLoader()), log), log,
                this.line.<SoundOutput>map(output -> output).orElseGet(NullOutput::new), scenes, () -> this.levels, this.requests);
    }

    /** What decodes the sounds. */
    static ScheduledExecutorService newLoader() {
        return newWorker(Threads.SOUND_LOADER);
    }

    /** What watches the line: a driver that hangs may hold it for good, so it does nothing else. */
    static ScheduledExecutorService newWatch() {
        return newWorker(Threads.SOUND_WATCH);
    }

    /** One thread, begun with its first task, which gives way to every other. */
    private static ScheduledExecutorService newWorker(String name) {
        return new ScheduledThreadPoolExecutor(1, task -> {
            Thread thread = new Thread(task, name);
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            return thread;
        }) {
            /** What a task throws, an {@code Error} too, stays in its future, where nobody looks: each task here is one. */
            @Override
            protected void afterExecute(Runnable task, Throwable thrown) {
                Future<?> done = (Future<?>) task;
                if (done.state() == Future.State.FAILED) {
                    LOG.error("A task of the thread {} failed and is not tried again", name, done.exceptionNow());
                }
            }
        };
    }

    /** Plays from now on until the program exits; a second call does nothing. */
    void start() {
        Threads.assertEventDispatchThread("GameSound.start()");
        if (this.started) {
            return;
        }
        this.started = true;
        this.line.ifPresent(output -> output.watchOn(newWatch()));
        this.thread.start();
        Runtime.getRuntime().addShutdownHook(new Thread(this.thread::stop, "sound-stop"));
    }

    /** Turns the sound off or on again, and keeps the choice. Everything runs on underneath, unheard. */
    void toggle() {
        boolean on = this.levels.silent();
        this.levels = levels(on);
        this.settings.keep(PlayerSettings.SOUND, on ? ON : OFF);
    }

    /** A payment was refused. Any thread: it is the one thing heard that leaves nothing in the game to be read. */
    void paymentRefused() {
        this.requests.add(new SoundRequest.Refused());
    }

    private static SoundLevels levels(boolean on) {
        SoundLevels loudest = SoundLevels.loudest();
        return new SoundLevels(!on, loudest.music(), loudest.effects());
    }
}
