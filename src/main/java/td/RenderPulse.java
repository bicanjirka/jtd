package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.board.BoardShow;
import td.enemy.EnemyInspection;
import td.enemy.PhaseTurn;
import td.result.LevelResult;
import td.sound.listen.PulseSight;
import td.sound.listen.RoundSight;
import td.sound.listen.SoundSceneBuilder;
import td.sound.scene.Ending;
import td.sound.scene.SoundScene;
import td.util.ThreadConfined;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * One render pulse, whole: what the world has to note before it is shown, then the frame of type {@code F}, then what
 * can be heard of the same moment. Whoever plays an engine makes one for it and for the thread it plays on. It changes
 * nothing the game decides by.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class RenderPulse<F> {

    private static final Logger LOG = LoggerFactory.getLogger(RenderPulse.class);

    private final GameEngine engine;
    private final FrameSource<F> frames;
    private final Function<F, BoardShow> show;
    private final ToDoubleFunction<PhaseTurn.Occasion> standstillSeconds;
    private final SoundSceneBuilder scenes;
    private OptionalInt failedGame = OptionalInt.empty();

    /**
     * @param show              what a frame shows of the board, so that what is heard of it is what is seen
     * @param standstillSeconds how long the game stands still for an occasion
     */
    RenderPulse(GameEngine engine, FrameSource<F> frames, Function<F, BoardShow> show,
                ToDoubleFunction<PhaseTurn.Occasion> standstillSeconds) {
        this.engine = engine;
        this.frames = frames;
        this.show = show;
        this.standstillSeconds = standstillSeconds;
        this.scenes = new SoundSceneBuilder(engine.getGameWorld());
    }

    /** What builds a frame from the tick time, the interpolation alpha, the wall clock and the selected enemy. */
    @FunctionalInterface
    interface FrameSource<F> {
        F build(int time, double alpha, double animationSeconds, Optional<EnemyInspection> inspection);
    }

    /** What a pulse made: what is seen and what is heard of one moment. */
    record Described<F>(F frame, SoundScene scene) {
    }

    /**
     * Describes the moment. A tower sold since the last pulse is stamped on the wall clock first, so one sold while
     * paused sinks at once.
     *
     * @param game             which game is in play, a count that rises with each one
     * @param time             the tick last run
     * @param alpha            how far past that tick the moment is, as a fraction of a step
     * @param animationSeconds the wall clock
     * @param speed            how many times faster than normal the game runs; 0 while it is paused
     */
    Described<F> run(int game, int time, double alpha, double animationSeconds, double speed) {
        this.engine.getGameWorld().towers().noteDepartures(animationSeconds);
        this.engine.getGameWorld().spells().publishBar(this.engine.cellHighlight());
        F frame = this.frames.build(time, alpha, animationSeconds, this.engine.inspectSelectedEnemy());
        return new Described<>(frame, this.sceneOf(frame, game, time, speed));
    }

    /** Whether a boss's fall is still being heard out at {@code time}. */
    boolean isFallHeard(int time) {
        return this.scenes.isFallHeard(time);
    }

    /**
     * What is heard of the moment {@code frame} shows; it reads only, so whoever times it may ask again. Silent for the
     * rest of a game whose scene failed: it would fail at every pulse, and the frame must not go with it.
     * Another game is another board, so it is tried again.
     */
    SoundScene sceneOf(F frame, int game, int time, double speed) {
        if (this.failedGame.isPresent() && this.failedGame.getAsInt() == game) {
            return SoundScene.silent(game);
        }
        try {
            double standstill = this.engine.getGameWorld().phaseTurn().lastsFor(this.standstillSeconds);
            return this.scenes.build(PulseSight.at(game, time, this.round()).withSpeed(speed).withStandstill(standstill), this.show.apply(frame));
        } catch (RuntimeException e) {
            this.failedGame = OptionalInt.of(game);
            LOG.error("The sound scene failed, so nothing is heard for the rest of this game", e);
            return SoundScene.silent(game);
        }
    }

    private RoundSight round() {
        Ending ending = switch (this.engine.outcome()) {
            case PLAYING -> Ending.NONE;
            case WON -> Ending.WON;
            case LOST -> Ending.LOST;
        };
        Optional<LevelResult> result = this.engine.result();
        OptionalInt decidedAt = result.isPresent() ? OptionalInt.of(result.get().decidedAt()) : OptionalInt.empty();
        return new RoundSight(ending, decidedAt, this.engine.round().bonusesPaid().size());
    }
}
