package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.util.GameStartupException;
import td.util.Threads;
import td.world.GameHost;
import td.world.GameWorld;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * Plays the first moments of each level out of sight while the player looks at the menu. The first level of a run would
 * else load its classes, fill its tables and run its code cold while the menu goes out: most of the time it takes.
 * <p>
 * It has a thread, engines and boards of its own, and all of it is thrown away: nothing of the game in play is touched, and a
 * level picked before its turn only begins as slowly as it would have.
 */
final class LevelRehearsal {

    private static final Logger LOG = LoggerFactory.getLogger(LevelRehearsal.class);
    /** Long enough for the first enemies to be on the board. */
    private static final int TICKS = 60;
    private static final int TICKS_A_FRAME = 5;

    private final List<Piece> pieces;
    private final Function<GameWorld, IntConsumer> boards;
    private volatile boolean over;

    /**
     * A level to rehearse.
     *
     * @param load has an engine put it in play
     */
    record Piece(String level, Consumer<GameEngine> load) {
    }

    /** @param boards makes a board of a world that paints it out of sight, as of the tick it is given */
    LevelRehearsal(List<Piece> pieces, Function<GameWorld, IntConsumer> boards) {
        this.pieces = List.copyOf(pieces);
        this.boards = boards;
    }

    /** Begins, on a thread that ends with it. */
    void begin() {
        Thread.ofPlatform().daemon().name(Threads.LEVEL_REHEARSAL).start(() -> this.pieces.forEach(this::rehearse));
    }

    /** A level is picked: the machine is wanted for that one. */
    void end() {
        this.over = true;
    }

    /** One that fails ends only its own rehearsal: the next levels gain as much from theirs. */
    private void rehearse(Piece piece) {
        if (this.over) {
            return;
        }
        try {
            this.play(piece);
        } catch (GameStartupException e) {
            // The player is told once they pick it.
            LOG.debug("Not rehearsed: {}", e.getMessage());
        } catch (RuntimeException e) {
            LOG.warn("The rehearsal of {} failed, so its first moments run cold", piece.level(), e);
        }
    }

    private void play(Piece piece) {
        GameEngine engine = new GameEngine(GameHost.noOp());
        piece.load().accept(engine);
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
