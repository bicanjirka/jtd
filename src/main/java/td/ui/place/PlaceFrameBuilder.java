package td.ui.place;

import td.ui.paint.Easing;
import td.ui.paint.RiftFall;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceScene;
import td.ui.render.PlaceStage;
import td.util.TickRate;
import td.wave.WaveClock;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Describes how a finished level's place lives in a frame: wholly between two waves and not at all while one is out, so
 * that nothing on the ground moves in a fight but what the fight does.
 */
public final class PlaceFrameBuilder {

    /** In ticks: how long its life takes to thin out after a send, to begin again after a clear, and then to be whole. */
    private static final int THINS = 24;
    private static final int RESTS = 16;
    private static final int WAKES = 40;
    /** How many times as fast a scene runs out once the next round is sent into it: it is over before anybody walks far. */
    private static final int RUSHED = 20;

    private PlaceFrameBuilder() {
    }

    /**
     * {@code stages}' place {@code gameTime} ticks and {@code alpha} of one into the level, with {@code sent} rounds sent;
     * {@code taken} is for how many seconds the game has stood still while the rift takes its boss, if it does.
     */
    public static Optional<PlaceDraw> build(PlaceStages stages, WaveClock waves, int sent, OptionalDouble taken, int gameTime, double alpha,
            double animationSeconds) {
        int past = past(waves, sent, taken);
        Optional<PlaceStage> stage = stages.at(past);
        if (stage.isEmpty()) {
            return Optional.empty();
        }
        double now = gameTime - 1 + alpha;
        double sinceSent = now - waves.startTick();
        double sinceOver = now - waves.endTick();
        boolean firstCalm = waves.endTick() == 0;
        double wakes = firstCalm ? 1 : Easing.inOut((sinceOver - RESTS) / WAKES);
        double life = waves.out() ? wakes * (1 - Easing.inOut(sinceSent / THINS)) : wakes;
        Optional<PlaceScene> scene = scene(stages, waves, past, sinceOver, sinceSent);
        double open = taken.isPresent() ? RiftFall.torn(taken.getAsDouble()) : 1;
        double spread = taken.isPresent() ? RiftFall.spread(taken.getAsDouble()) : 1;
        if (scene.isPresent()) {
            life = Math.min(life, TurnTimes.life(scene.get().seconds()));
            spread = TurnTimes.spread(scene.get().seconds());
        }
        boolean begun = firstCalm && !waves.out() || scene.isEmpty() && TurnTimes.isTurned(stage.get());
        PlaceDraw place = new PlaceDraw(stage.get(), animationSeconds, begun, life, stage.get().opened() ? open : 0, spread, List.of(), scene, 0, 0, 0);
        OptionalDouble calm = waves.out() ? OptionalDouble.empty() : OptionalDouble.of(sinceOver / TickRate.TICKS_PER_SECOND);
        return Optional.of(place.withStirs(PlaceStirs.of(place, stages, past, taken, calm)));
    }

    /**
     * The scene the stage of {@code past} rounds came in, {@code sinceOver} ticks after the round before it and, with the next
     * round out, {@code sinceSent} after that; none where that round was not played to its end.
     */
    private static Optional<PlaceScene> scene(PlaceStages stages, WaveClock waves, int past, double sinceOver, double sinceSent) {
        if (past == 0 || waves.cleared() != past || !TurnTimes.isTurned(stages.at(past).get())) {
            return Optional.empty();
        }
        double ran = waves.out() ? sinceOver + RUSHED * Math.max(0, sinceSent) : sinceOver;
        return Optional.of(new PlaceScene(stages.at(past - 1).get(), Math.max(0, ran) / TickRate.TICKS_PER_SECOND));
    }

    /**
     * How many rounds are past for the place, of {@code sent} that {@code waves} sent: the stage it shows and what stands
     * on it are theirs. What a round changes of the ground comes once it is over, and what its boss's fall changes, with
     * that: {@code taken} as for {@link #build}.
     */
    public static int past(WaveClock waves, int sent, OptionalDouble taken) {
        boolean over = !waves.out() && (taken.isEmpty() || RiftFall.isGroundDue(taken.getAsDouble()));
        return over ? sent : sent - 1;
    }
}
