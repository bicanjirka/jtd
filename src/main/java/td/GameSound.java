package td;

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

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Supplier;

/**
 * The sound of the running game, for the window: it plays the newest sound scene from the first level on until the program
 * exits, and takes in what the player sets and what no scene can tell.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GameSound {

    /** The system property by which a tool keeps the machine silent, whatever the player has set. */
    private static final String LINE = "jtd.sound";
    private static final String ON = "on";
    private static final String OFF = "off";

    private final PlayerSettings settings;
    /** Emptied by the sound thread; once that has ended, what is asked for stays here unheard until the program exits. */
    private final Queue<SoundRequest> requests = new ConcurrentLinkedQueue<>();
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
        SoundOutput output = OFF.equals(System.getProperty(LINE)) ? new NullOutput() : RetryingOutput.onThisMachine();
        this.thread = new SoundThread(new SoundDesk(SampleLoader.onItsOwnThread(SoundFiles.inGame()), log), log, output, scenes,
                () -> this.levels, this.requests);
    }

    /** Plays from now on until the program exits; a second call does nothing. */
    void start() {
        Threads.assertEventDispatchThread("GameSound.start()");
        if (this.started) {
            return;
        }
        this.started = true;
        this.thread.start();
        Runtime.getRuntime().addShutdownHook(new Thread(this.thread::stop, Threads.SOUND_STOP));
    }

    /** Turns the sound off or on again, and keeps the choice. Everything runs on underneath, unheard. */
    void toggle() {
        Threads.assertEventDispatchThread("GameSound.toggle()");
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
