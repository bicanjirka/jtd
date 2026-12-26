package td;

import td.board.GroundMotif;
import td.board.LivingGround;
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
import td.sound.scene.Cue;
import td.sound.scene.MenuSoundings;
import td.sound.scene.SoundScene;
import td.util.ThreadConfined;
import td.util.Threads;

import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * The sound of the running game, for the window: it plays the newest sound scene, of the menu or of the level, until the program
 * exits, and takes in what the player sets and what no scene can tell. What it takes and tells are plain values, since
 * what shows them knows no sound.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GameSound {

    /** The system property by which a tool keeps the machine silent, whatever the player has set. */
    private static final String LINE = "jtd.sound";
    private static final String OFF = "off";

    private final PlayerSettings settings;
    /** Emptied by the sound thread; once that has ended, what is asked for stays here unheard until the program exits. */
    private final Queue<SoundRequest> requests = new ConcurrentLinkedQueue<>();
    private final SoundLog log = new SoundLog();
    private final SoundThread thread;
    private SoundChoice choice;
    private volatile SoundLevels levels;
    /** The newest scene of what is heard now: silence, until something is. */
    private volatile Supplier<SoundScene> heard = held(SoundScene.silent(0));
    /** Whether a level was chosen that is not there yet. */
    private boolean leavingMenu;
    private boolean started;
    private Consumer<Boolean> onMuted = _ -> {
    };

    /**
     * Nothing runs before {@link #start}.
     *
     * @throws td.util.GameStartupException where a sound has no file
     */
    GameSound(PlayerSettings settings) {
        this.settings = settings;
        this.choice = SoundChoice.keptIn(settings);
        this.levels = levelsOf(this.choice);
        SoundOutput output = OFF.equals(System.getProperty(LINE)) ? new NullOutput() : RetryingOutput.onThisMachine();
        this.thread = new SoundThread(new SoundDesk(SampleLoader.onItsOwnThread(SoundFiles.inGame()), this.log), this.log, output,
                () -> this.heard.get(), () -> this.levels, this.requests);
    }

    /** The menu shows {@code places}: they are heard from now on, and no level is. It may still move once it was left. */
    void hearMenu(List<LivingGround> places) {
        if (!this.leavingMenu) {
            this.heard = held(MenuSoundings.sceneOf(places));
        }
    }

    /** A level on the ground of {@code place} was chosen: the menu's music goes over to that level's while it is loaded. */
    void leaveMenuFor(GroundMotif place) {
        this.leavingMenu = true;
        this.heard = held(MenuSoundings.leavingFor(place));
    }

    /**
     * The level is heard from now on.
     *
     * @param scenes its newest scene, for any thread
     */
    void hearLevel(Supplier<SoundScene> scenes) {
        this.leavingMenu = false;
        this.heard = scenes;
    }

    /** One scene for as long as it holds: only a new object is a newer scene. */
    private static Supplier<SoundScene> held(SoundScene scene) {
        return () -> scene;
    }

    /**
     * Plays from now on until the program exits; a second call does nothing. The line takes most of a second to open, and
     * so does the theme to load, so this comes before what takes long as the program starts.
     */
    void start() {
        Threads.assertEventDispatchThread("GameSound.start()");
        if (this.started) {
            return;
        }
        this.started = true;
        this.thread.start();
        Runtime.getRuntime().addShutdownHook(new Thread(this.thread::stop, Threads.SOUND_STOP));
    }

    /** Called with whether the player has the sound off: at once, and whenever that changes. */
    void onMuted(Consumer<Boolean> listener) {
        this.onMuted = listener;
        listener.accept(this.choice.muted());
    }

    int musicVolume() {
        return this.choice.music();
    }

    int effectsVolume() {
        return this.choice.effects();
    }

    /** Turns the sound off or on again, and keeps the choice. Everything runs on underneath, unheard. */
    void toggleMuted() {
        this.change(now -> now.withMuted(!now.muted()));
        this.keepChoice();
        this.onMuted.accept(this.choice.muted());
    }

    /** Heard at once, but kept only by {@link #keepChoice}, since a drag passes many values. */
    void setMusicVolume(int volume) {
        this.change(now -> now.withMusic(volume));
    }

    /** Of all but the music; heard and kept as the music's is. */
    void setEffectsVolume(int volume) {
        this.change(now -> now.withEffects(volume));
    }

    /** Keeps what the player has chosen by now for the next run. */
    void keepChoice() {
        this.choice.keepIn(this.settings);
    }

    /** Another window came in front: silence, until {@link #windowEntered}. */
    void windowLeft() {
        this.change(now -> now.withAway(true));
    }

    void windowEntered() {
        this.change(now -> now.withAway(false));
    }

    private void change(UnaryOperator<SoundChoice> change) {
        Threads.assertEventDispatchThread("A change of what the player has set of the sound");
        this.choice = change.apply(this.choice);
        this.levels = levelsOf(this.choice);
    }

    private static SoundLevels levelsOf(SoundChoice choice) {
        return new SoundLevels(choice.isSilent(), choice.music(), choice.effects());
    }

    /** A payment was refused. Any thread: it is the one thing heard that leaves nothing in the game to be read. */
    void paymentRefused() {
        this.requests.add(new SoundRequest.Refused());
    }

    /** The name of every sound {@link #play} knows. */
    static List<String> names() {
        return Arrays.stream(Cue.values()).map(Cue::id).toList();
    }

    /** Asks for the sound called {@code name} once, by the rules every sound obeys; what came of it is {@link #heard}. */
    void play(String name) {
        Arrays.stream(Cue.values()).filter(cue -> cue.id().equals(name)).findFirst()
                .ifPresent(cue -> this.requests.add(new SoundRequest.Play(cue)));
    }

    /** Has every sound loaded so far read from its files again. */
    void reload() {
        this.requests.add(new SoundRequest.Reload());
    }

    /** Whether anyone reads {@link #heard} from now on: it stands still while nobody does. */
    void setWatched(boolean anyone) {
        this.log.setWatched(anyone);
    }

    /**
     * The last {@code most} sounds, the newest first, each as {@code as} makes it of its name and of whether it played or
     * why not: whoever shows them has a value of its own for that.
     */
    <T> List<T> heard(int most, BiFunction<String, String, T> as) {
        return this.log.entries().reversed().stream().limit(most)
                .map(entry -> as.apply(entry.name(), entry.outcome().words())).toList();
    }

    /** How many blocks of sound came too late so far, each a gap one could hear. */
    int lateBlocks() {
        return this.log.lateBlocks();
    }
}
