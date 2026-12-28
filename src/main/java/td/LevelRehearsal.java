package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.util.GameStartupException;
import td.util.Threads;
import td.world.GameHost;
import td.world.GameWorld;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * Plays the first moments of each level out of sight while the player looks at the menu. The first level of a run would
 * else load its classes, fill its tables and run its code cold while the menu goes out: most of the time it takes.
 * <p>
 * It has a thread, engines and boards of its own, and all of it is thrown away: nothing of the game in play is touched, and a
 * level picked before its turn only begins as slowly as it would have.
 */
final class LevelRehearsal<L> {

    private static final Logger LOG = LoggerFactory.getLogger(LevelRehearsal.class);
    /** Long enough for the first enemies to be on the board. */
    private static final int TICKS = 60;
    private static final int TICKS_A_FRAME = 5;

    private final List<L> levels;
    private final BiConsumer<GameEngine, L> load;
    private final Function<GameWorld, IntConsumer> boards;
    private volatile boolean over;

    /**
     * @param load   has an engine put a level in play
     * @param boards makes a board of a world that paints it out of sight, as of the tick it is given
     */
    LevelRehearsal(List<L> levels, BiConsumer<GameEngine, L> load, Function<GameWorld, IntConsumer> boards) {
        this.levels = List.copyOf(levels);
        this.load = load;
        this.boards = boards;
    }

    /** Begins, on a thread that ends with it. */
    void begin() {
        Thread.ofPlatform().daemon().name(Threads.LEVEL_REHEARSAL).start(() -> this.levels.forEach(this::rehearse));
    }

    /** A level is picked: the machine is wanted for that one. */
    void end() {
        this.over = true;
    }

    private void rehearse(L level) {
        if (this.over) {
            return;
        }
        GameEngine engine = new GameEngine(GameHost.noOp());
        try {
            this.load.accept(engine, level);
        } catch (GameStartupException e) {
            // The player is told once they pick it.
            LOG.debug("Not rehearsed: {}", e.getMessage());
            return;
        }
        IntConsumer board = this.boards.apply(engine.getGameWorld());
        board.accept(0);
        engine.nextWave();
        for (int tick = 1; tick <= TICKS && !this.over; tick++) {
            engine.doTick(tick);
            if (tick % TICKS_A_FRAME == 0) {
                board.accept(tick);
            }
        }
    }
}
