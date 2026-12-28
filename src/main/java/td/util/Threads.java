package td.util;

/**
 * Thread-ownership assertions that fail loudly where a rule is broken. Threads are identified by
 * name, since this package must not import AWT or Swing. Always on: a check disabled in the
 * player's build never fires where it matters.
 */
public final class Threads {

    public static final String GAME_LOOP = "game-loop";
    public static final String GROUND_CUT = "ground-cut";
    public static final String LEVEL_REHEARSAL = "level-rehearsal";
    public static final String SOUND = "sound";
    public static final String SOUND_LOADER = "sound-loader";
    public static final String SOUND_WATCH = "sound-watch";
    public static final String SOUND_STOP = "sound-stop";

    private static final String EDT_PREFIX = "AWT-EventQueue";

    private Threads() {
    }

    public static boolean onEventDispatchThread() {
        return Thread.currentThread().getName().startsWith(EDT_PREFIX);
    }

    /**
     * @param what the guarded operation, as named in the error
     * @throws IllegalStateException off the EDT
     */
    public static void assertEventDispatchThread(String what) {
        if (!onEventDispatchThread()) {
            throw new IllegalStateException(
                    what + " must run on the Event Dispatch Thread, but ran on " + current());
        }
    }

    /**
     * For operations that block on the game-loop thread and would freeze the UI.
     *
     * @param what the guarded operation, as named in the error
     * @throws IllegalStateException on the EDT
     */
    public static void assertNotEventDispatchThread(String what) {
        if (onEventDispatchThread()) {
            throw new IllegalStateException(
                    what + " blocks on the " + GAME_LOOP + " thread and must not run on the EDT");
        }
    }

    /**
     * For state one thread owns whatever its name, as a painter's kept pictures are the board's on the EDT and a
     * headless tool's on its own thread.
     *
     * @param owner the thread the state is confined to
     * @param what the guarded operation, as named in the error
     * @throws IllegalStateException on any other thread
     */
    public static void assertOn(Thread owner, String what) {
        if (Thread.currentThread() != owner) {
            throw new IllegalStateException(what + " is confined to " + owner.getName() + ", but ran on " + current());
        }
    }

    private static String current() {
        return Thread.currentThread().getName();
    }
}
