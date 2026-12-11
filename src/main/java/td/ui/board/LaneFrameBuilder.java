package td.ui.board;

import td.enemy.EnemyMob;
import td.ui.enemy.RemainsFrameBuilder;
import td.ui.render.GroundPlanDraw;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PlacedDraw;
import td.util.ThreadConfined;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes the lanes of a frame: their markers as far as they are lit, the signals that run along them and what bosses
 * left by them, and what the ground bears of them: their walls and the level's sign. It sketches a level's lanes once, the first frame it meets that level, and again only for a new one.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class LaneFrameBuilder {

    private LaneSketch sketch = LaneSketch.of(LoadedLevel.none());

    /** What a frame shows of the lanes. */
    record Lanes(List<PathMarkerDraw> markers, List<PlacedDraw> placed, GroundPlanDraw plan) {
    }

    /** The lanes of {@code level} at {@code gameTime}, with {@code enemies} on them and {@code sent} rounds sent. */
    Lanes build(LoadedLevel level, EnemyMob[] enemies, int sent, int gameTime, double interpolationAlpha, double animationSeconds) {
        if (!this.sketch.isOf(level)) {
            this.sketch = LaneSketch.of(level);
        }
        int scale = level.board().scale();
        SignalLaneFrameBuilder signals = new SignalLaneFrameBuilder(this.sketch, enemies, gameTime, interpolationAlpha);
        return new Lanes(signals.lit(PathMarkerFrameBuilder.build(this.sketch, scale, animationSeconds)),
                placed(signals.signals(), RemainsFrameBuilder.build(level, enemies, sent, this.sketch.atLaneEnds())),
                new GroundPlanDraw(this.sketch.walls(), this.sketch.signs(sent),
                        WallFrameBuilder.build(this.sketch, enemies, gameTime, interpolationAlpha, animationSeconds)));
    }

    private static List<PlacedDraw> placed(List<PlacedDraw> signals, List<PlacedDraw> remains) {
        if (remains.isEmpty()) {
            return signals;
        }
        List<PlacedDraw> placed = new ArrayList<>(signals);
        placed.addAll(remains);
        return placed;
    }
}
