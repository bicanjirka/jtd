package td.ui.tower;

import td.tower.Tower;
import td.ui.paint.Wind;
import td.ui.render.BoardDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.TowerEffectDraw;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;

/**
 * What every tower's effect builder shares in one frame: the draws added so far, each with its place in the board's
 * paint order, the foot of the tower being visited, the board's scale and the two clocks.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SharedEffectFrameBuilder {

    /** What is drawn, in the order it was added, each with its place in the board's paint order. */
    private final List<PlacedDraw> draws = new ArrayList<>();
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    /** The foot of the tower being visited, where what it does at itself stands. */
    private float towerFoot;

    SharedEffectFrameBuilder(int scale, int gameTime, double interpolationAlpha, double animationSeconds) {
        this.scale = scale;
        this.gameTime = gameTime;
        this.interpolationAlpha = interpolationAlpha;
        this.animationSeconds = animationSeconds;
    }

    int scale() {
        return this.scale;
    }

    int gameTime() {
        return this.gameTime;
    }

    double interpolationAlpha() {
        return this.interpolationAlpha;
    }

    double animationSeconds() {
        return this.animationSeconds;
    }

    /** What is added through {@link #add} from now on stands at {@code foot}, the screen row of a tower's ground. */
    void footAt(float foot) {
        this.towerFoot = foot;
    }

    /** Something the tower being visited does at itself, standing at its foot. */
    void add(TowerEffectDraw draw) {
        this.addAt(draw, this.towerFoot);
    }

    /** Something that stands, flies or lands at its own place: {@code foot} is the screen row of its ground. */
    void addAt(BoardDraw draw, float foot) {
        this.draws.add(PlacedDraw.of(draw, foot));
    }

    /** What was added, in the order it was. */
    List<PlacedDraw> draws() {
        return this.draws;
    }

    /** The tick clock in seconds, between the last two ticks. */
    float tickSeconds() {
        return (float) ((this.gameTime() + this.interpolationAlpha()) / TickRate.TICKS_PER_SECOND);
    }

    /** The one gust's lean over {@code tower} this frame, which its smoke, steam, embers, dust and birds drift with. */
    float windOver(Tower tower) {
        return Wind.at(tower.getX() / (float) this.scale, tower.getY() / (float) this.scale, this.animationSeconds);
    }

    /** {@code ticks} since a moment and the frame's share of the next tick, as a share of a moment {@code window} long. */
    float progressOf(int ticks, int window) {
        return (ticks + (float) this.interpolationAlpha()) / window;
    }
    /** Between {@code previous} and {@code now} by the frame's share of the next tick. */
    float lerp(double previous, double now) {
        return (float) (previous + (now - previous) * this.interpolationAlpha());
    }
}
