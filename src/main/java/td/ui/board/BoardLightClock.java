package td.ui.board;

import td.ui.paint.Easing;
import td.ui.render.BoardLightDraw;
import td.ui.tower.NukeFlash;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;

/**
 * The board's light when a Nuke goes off, on the wall clock: at most one brightening begins a second, and a Nuke inside
 * that second shares the one running, so however fast the game runs the board never strobes. A brightening rises and
 * falls over several frames, and lights the board most at the blast, gently far off.
 * <p>
 * The one value the frame build keeps from frame to frame (ADR 0036): no tick stamp can carry a rule set on the wall
 * clock.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BoardLightClock {

    static final double RISE_SECONDS = 0.2;
    static final double FALL_ENDS_SECONDS = 0.6;
    static final double ONCE_EVERY_SECONDS = 1.0;
    /** How far from the blast, in cells, the light's falloff ends; past it the board brightens evenly and least. */
    static final float FALLOFF_CELLS = 4.5f;
    /** The light's share over the board, at full strength, from the blast out to where its falloff ends. */
    private static final float[] FALLOFF_AT = {0f, 0.6f, 2f, 3.2f, FALLOFF_CELLS};
    private static final float[] FALLOFF_SHARE = {0.9f, 0.62f, 0.32f, 0.2f, 0.14f};

    private Optional<Brightening> running = Optional.empty();
    /** The Nukes this clock saw last frame, by the tick each went off: a Nuke is new only on the frame it first shows. */
    private int[] seen = new int[0];

    /** One brightening: begun at {@code startedSeconds} on the wall clock, by a Nuke at {@code x, y}. */
    private record Brightening(double startedSeconds, float x, float y) {
    }

    /** The board's light at {@code nowSeconds}, given the Nukes going off this frame; empty while the board is dark. */
    Optional<BoardLightDraw> next(List<NukeFlash> flashes, double nowSeconds) {
        int[] showing = new int[flashes.size()];
        for (int i = 0; i < showing.length; i++) {
            NukeFlash flash = flashes.get(i);
            showing[i] = flash.startedAtTick();
            if (!this.wasSeen(flash.startedAtTick()) && this.mayBegin(nowSeconds)) {
                this.running = Optional.of(new Brightening(nowSeconds, flash.x(), flash.y()));
            }
        }
        this.seen = showing;
        if (this.running.isEmpty()) {
            return Optional.empty();
        }
        Brightening light = this.running.get();
        float strength = strength(nowSeconds - light.startedSeconds());
        return strength > 0f ? Optional.of(new BoardLightDraw(light.x(), light.y(), strength)) : Optional.empty();
    }

    private boolean wasSeen(int startedAtTick) {
        for (int tick : this.seen) {
            if (tick == startedAtTick) {
                return true;
            }
        }
        return false;
    }

    private boolean mayBegin(double nowSeconds) {
        return this.running.isEmpty() || nowSeconds - this.running.get().startedSeconds() >= ONCE_EVERY_SECONDS;
    }

    /** How strong a brightening is {@code seconds} after it began: 0 to 1 and back to 0. */
    static float strength(double seconds) {
        if (seconds <= 0 || seconds >= FALL_ENDS_SECONDS) {
            return 0f;
        }
        if (seconds < RISE_SECONDS) {
            return (float) Easing.out(seconds / RISE_SECONDS);
        }
        return (float) (1 - Easing.inOut(RISE_SECONDS, FALL_ENDS_SECONDS, seconds));
    }

    /** How much of the light's colour lies over the board {@code cellsAway} from the blast, at {@code strength}. */
    static float brightening(float cellsAway, float strength) {
        return strength * falloff(cellsAway);
    }

    /** The light's share at full strength {@code cellsAway} from the blast: what the light's kept picture holds. */
    static float falloff(float cellsAway) {
        for (int i = 1; i < FALLOFF_AT.length; i++) {
            if (cellsAway < FALLOFF_AT[i]) {
                float t = (cellsAway - FALLOFF_AT[i - 1]) / (FALLOFF_AT[i] - FALLOFF_AT[i - 1]);
                return FALLOFF_SHARE[i - 1] + (FALLOFF_SHARE[i] - FALLOFF_SHARE[i - 1]) * Math.max(0f, t);
            }
        }
        return farShare();
    }

    /** The light's share past its falloff, at full strength: the even brightening of the whole board. */
    static float farShare() {
        return FALLOFF_SHARE[FALLOFF_SHARE.length - 1];
    }

    /** The stops of the light's falloff, as shares of its reach, for a gradient that paints it. */
    static float[] falloffStops() {
        float[] stops = new float[FALLOFF_AT.length];
        for (int i = 0; i < stops.length; i++) {
            stops[i] = FALLOFF_AT[i] / FALLOFF_CELLS;
        }
        return stops;
    }

    /** The light's share at each of {@link #falloffStops}. */
    static float[] falloffShares() {
        return FALLOFF_SHARE.clone();
    }
}
