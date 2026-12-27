package td.ui.place;

import td.ui.paint.Easing;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceStage;
import td.util.TickRate;
import td.wave.WaveClock;

import java.util.List;
import java.util.Optional;

/**
 * Describes how a finished level's place lives in a frame: wholly between two waves and not at all while one is out, so
 * that nothing on the ground moves in a fight but what the fight does.
 */
public final class PlaceFrameBuilder {

    /** In ticks: how long its life takes to thin out after a send, to begin again after a clear, and then to be whole. */
    private static final int THINS = 24;
    private static final int RESTS = 16;
    private static final int WAKES = 40;

    private PlaceFrameBuilder() {
    }

    /** {@code stages}' place {@code gameTime} ticks and {@code alpha} of one into the level, with {@code sent} rounds sent. */
    public static Optional<PlaceDraw> build(PlaceStages stages, WaveClock waves, int sent, int gameTime, double alpha, double animationSeconds) {
        // What a round changes of the ground comes once it is over.
        int past = waves.out() ? sent - 1 : sent;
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
        boolean opens = opensNow(stages, past) && !firstCalm;
        double torn = opens ? RiftTimes.torn(seconds(sinceOver)) : stage.get().opened() ? 1 : 0;
        PlaceDraw place = new PlaceDraw(stage.get(), animationSeconds, firstCalm && !waves.out(), life, torn, List.of());
        double tears = opens ? RiftTimes.tears(seconds(sinceOver)) : RiftTimes.TEARS;
        return Optional.of(place.withStirs(PlaceStirs.of(place, stages.width(), tears, !waves.out())));
    }

    /** Whether the round that was over last is the one that opened the ground. */
    private static boolean opensNow(PlaceStages stages, int past) {
        Optional<PlaceStage> now = stages.at(past);
        Optional<PlaceStage> before = stages.at(past - 1);
        return now.isPresent() && before.isPresent() && now.get().opened() && !before.get().opened();
    }

    private static double seconds(double ticks) {
        return ticks / TickRate.TICKS_PER_SECOND;
    }
}
